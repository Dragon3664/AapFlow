package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CallDirection
import com.example.model.CallRecord
import com.example.model.CallStatus
import com.example.model.CallType
import com.example.model.ChatMember
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.EventRsvpStatus
import com.example.model.MemberRole
import com.example.model.MessageType
import com.example.model.PublicRoom
import com.example.model.PublicRoomMessage
import com.example.model.StatusStory
import com.example.model.UserProfile
import com.example.model.ZapAccount
import com.example.model.toChatMessage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ZapFlowRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário deve estar autenticado com Google.")

    private fun currentDisplayName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }?.take(60) ?: "Você"

    suspend fun ensureUserBootstrapped(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val displayName = currentDisplayName()
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "statusBio" to "Disponível no ZapFlow ⚡",
                    "avatarEmoji" to "⚡",
                    "maxFileLimitMb" to 2048L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profilePayload).await()

                // Create default primary ZapAccount
                val primaryAccRef = userRef.collection("zap_accounts").document("acc_principal")
                primaryAccRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "handle" to "@${displayName.lowercase().replace(" ", "").take(20).ifBlank { "zapflow" }}",
                        "virtualPhone" to "+55 (11) 9${(1000..9999).random()}-${(1000..9999).random()}",
                        "statusBio" to "Conta Principal ZapFlow ⚡",
                        "avatarEmoji" to "⚡",
                        "avatarColorHex" to "#00A86B",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Create default "Mensagens Salvas (Você)" personal workspace chat
                val savedChatRef = userRef.collection("chats").document("saved_$uid".take(64))
                val savedPayload = mapOf(
                    "userId" to uid,
                    "accountId" to "acc_principal",
                    "title" to "Mensagens Salvas (Você)",
                    "chatType" to ChatType.SAVED.name,
                    "avatarEmoji" to "📌",
                    "avatarColorHex" to "#00A86B",
                    "description" to "Seu espaço pessoal para figurinhas com áudio, arquivos de até 2 GB+, enquetes e notas.",
                    "memberCount" to 1L,
                    "maxMembers" to 2L,
                    "slowModeSeconds" to 0L,
                    "ephemeralSeconds" to 0L,
                    "pinned" to true,
                    "archived" to false,
                    "locked" to false,
                    "unreadCount" to 0L,
                    "lastMessagePreview" to "Toque para enviar figurinhas com áudio ou arquivos!",
                    "lastMessageType" to "TEXT",
                    "topics" to listOf("Geral", "Arquivos", "Notas"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                savedChatRef.set(savedPayload).await()
            } else {
                // Ensure existing users from earlier builds also get a primary ZapAccount
                val accSnap = userRef.collection("zap_accounts").limit(1).get().await()
                if (accSnap.isEmpty) {
                    val displayName = currentDisplayName()
                    userRef.collection("zap_accounts").document("acc_principal").set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to displayName,
                            "handle" to "@${displayName.lowercase().replace(" ", "").take(20).ifBlank { "zapflow" }}",
                            "virtualPhone" to "+55 (11) 9${(1000..9999).random()}-${(1000..9999).random()}",
                            "statusBio" to "Conta Principal ZapFlow ⚡",
                            "avatarEmoji" to "⚡",
                            "avatarColorHex" to "#00A86B",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeZapAccounts(userId: String): Flow<List<ZapAccount>> = flow {
        val path = "users/$userId/zap_accounts"
        emitAll(
            db.collection("users").document(userId).collection("zap_accounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ZapAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createZapAccount(
        displayName: String,
        handle: String,
        statusBio: String,
        avatarEmoji: String,
        avatarColorHex: String
    ): Result<String> {
        var path = "users/zap_accounts"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val accRef = userRef.collection("zap_accounts").document()
            path = accRef.path
            val cleanName = displayName.trim().take(60).ifEmpty { "Nova Conta Zap" }
            val cleanHandle = handle.trim().ifEmpty {
                "@${cleanName.lowercase().replace(Regex("[^a-z0-9_]"), "").take(18).ifEmpty { "zap" }}"
            }.let { if (it.startsWith("@")) it else "@$it" }.take(40)
            val virtualPhone = "+55 (11) 9${(1000..9999).random()}-${(1000..9999).random()}"

            accRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "virtualPhone" to virtualPhone,
                    "statusBio" to statusBio.trim().take(160).ifEmpty { "Disponível no ZapFlow ⚡" },
                    "avatarEmoji" to avatarEmoji.ifBlank { "⚡" }.take(16),
                    "avatarColorHex" to avatarColorHex.ifBlank { "#0EA5E9" }.take(12),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Create a dedicated personal "Mensagens Salvas" chat for this new Zap account
            val savedRef = userRef.collection("chats").document()
            savedRef.set(
                mapOf(
                    "userId" to uid,
                    "accountId" to accRef.id,
                    "title" to "Mensagens Salvas ($cleanName)",
                    "chatType" to ChatType.SAVED.name,
                    "avatarEmoji" to avatarEmoji.ifBlank { "📌" }.take(16),
                    "avatarColorHex" to avatarColorHex.ifBlank { "#0EA5E9" }.take(12),
                    "description" to "Espaço privado da conta $cleanName ($virtualPhone).",
                    "memberCount" to 1L,
                    "maxMembers" to 2L,
                    "slowModeSeconds" to 0L,
                    "ephemeralSeconds" to 0L,
                    "pinned" to true,
                    "archived" to false,
                    "locked" to false,
                    "unreadCount" to 0L,
                    "lastMessagePreview" to "Conta $cleanName pronta para conversar!",
                    "lastMessageType" to "TEXT",
                    "topics" to listOf("Geral", "Arquivos", "Notas"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(accRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteZapAccount(accountId: String): Result<Unit> {
        var path = "users/zap_accounts/$accountId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("zap_accounts").document(accountId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
        val path = "users/$userId/chats"
        emitAll(
            db.collection("users").document(userId).collection("chats")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<ChatThread> { it.pinned }.thenByDescending { it.updatedAt?.toDate()?.time ?: 0L })
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicRooms(): Flow<List<PublicRoom>> = flow {
        val path = "public_rooms"
        emitAll(
            db.collection("public_rooms")
                .whereEqualTo("roomVisibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.memberCount }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(userId: String, chatId: String, isPublicRoom: Boolean): Flow<List<ChatMessage>> = flow {
        if (isPublicRoom) {
            val path = "public_rooms/$chatId/messages"
            emitAll(
                db.collection("public_rooms").document(chatId).collection("messages")
                    .whereEqualTo("roomVisibility", "PUBLIC")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(PublicRoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .map { it.toChatMessage() }
                            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                    }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        if (auth.currentUser != null) {
                            handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        } else {
            val path = "users/$userId/chats/$chatId/messages"
            emitAll(
                db.collection("users").document(userId).collection("chats").document(chatId).collection("messages")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                    }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        if (auth.currentUser?.uid == userId) {
                            handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeMembers(userId: String, chatId: String): Flow<List<ChatMember>> = flow {
        val path = "users/$userId/chats/$chatId/members"
        emitAll(
            db.collection("users").document(userId).collection("chats").document(chatId).collection("members")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCalls(userId: String): Flow<List<CallRecord>> = flow {
        val path = "users/$userId/calls"
        emitAll(
            db.collection("users").document(userId).collection("calls")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeStatuses(userId: String): Flow<List<StatusStory>> = flow {
        val path = "users/$userId/statuses"
        emitAll(
            db.collection("users").document(userId).collection("statuses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StatusStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createChat(
        accountId: String,
        senderDisplayName: String,
        title: String,
        chatType: ChatType,
        avatarEmoji: String,
        avatarColorHex: String,
        description: String,
        initialMemberCount: Long,
        maxMembers: Long,
        slowModeSeconds: Long,
        topics: List<String>,
        alsoPublishPublicRoom: Boolean
    ): Result<String> {
        var docPath = "users/chats"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80).ifEmpty { "Nova Conversa" }
            val cleanTopics = topics.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(10).ifEmpty { listOf("Geral") }
            val safeMembers = initialMemberCount.coerceIn(1L, 50000L)
            val safeMax = maxMembers.coerceIn(2L, 50000L)
            val authorName = senderDisplayName.ifBlank { currentDisplayName() }.take(60)

            if (alsoPublishPublicRoom && (chatType == ChatType.SUPERGROUP || chatType == ChatType.CHANNEL)) {
                val roomRef = db.collection("public_rooms").document()
                docPath = roomRef.path
                val payload = mapOf(
                    "ownerId" to uid,
                    "ownerName" to authorName,
                    "title" to cleanTitle.padEnd(2, ' '),
                    "description" to description.trim().take(240),
                    "roomType" to chatType.name,
                    "roomVisibility" to "PUBLIC",
                    "avatarEmoji" to avatarEmoji.ifBlank { "🌐" }.take(16),
                    "avatarColorHex" to avatarColorHex.ifBlank { "#0EA5E9" }.take(12),
                    "memberCount" to safeMembers.coerceAtLeast(1000L),
                    "maxMembers" to safeMax.coerceAtLeast(1000L),
                    "slowModeSeconds" to slowModeSeconds.coerceIn(0L, 3600L),
                    "topics" to cleanTopics,
                    "lastMessagePreview" to "Supergrupo criado por $authorName",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                roomRef.set(payload).await()
                return Result.success("public:${roomRef.id}")
            }

            val chatRef = db.collection("users").document(uid).collection("chats").document()
            docPath = chatRef.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "accountId" to accountId.takeIf { it.isNotBlank() },
                "title" to cleanTitle,
                "chatType" to chatType.name,
                "avatarEmoji" to avatarEmoji.ifBlank { "💬" }.take(16),
                "avatarColorHex" to avatarColorHex.ifBlank { "#00A86B" }.take(12),
                "description" to description.trim().take(240),
                "memberCount" to safeMembers,
                "maxMembers" to safeMax,
                "slowModeSeconds" to slowModeSeconds.coerceIn(0L, 3600L),
                "ephemeralSeconds" to 0L,
                "pinned" to false,
                "archived" to false,
                "locked" to false,
                "unreadCount" to 0L,
                "lastMessagePreview" to "Conversa iniciada",
                "lastMessageType" to "TEXT",
                "topics" to cleanTopics,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            chatRef.set(payload.filterValues { it != null } as Map<String, Any>).await()

            // Seed owner member in scalable subcollection
            val ownerMemberRef = chatRef.collection("members").document("member_$uid".take(64))
            ownerMemberRef.set(
                mapOf(
                    "userId" to uid,
                    "chatId" to chatRef.id,
                    "displayName" to authorName,
                    "handle" to "@${authorName.lowercase().replace(" ", "").take(20).ifBlank { "zap" }}",
                    "role" to MemberRole.OWNER.name,
                    "muted" to false,
                    "avatarEmoji" to "👑",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(chatRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        chatId: String,
        isPublicRoom: Boolean,
        message: ChatMessage,
        senderDisplayName: String = ""
    ): Result<String> {
        var docPath = "messages"
        return try {
            val uid = requireUserId()
            val senderName = senderDisplayName.ifBlank { currentDisplayName() }.take(60)
            val preview = when (MessageType.fromRaw(message.messageType)) {
                MessageType.TEXT, MessageType.EMOJI -> message.text.take(160)
                MessageType.STICKER -> "🏷️ Figurinha"
                MessageType.AUDIO_STICKER -> "🔊 Figurinha com áudio"
                MessageType.VOICE_NOTE -> "🎤 Mensagem de voz (${message.durationMs / 1000}s)"
                MessageType.FILE -> "📎 ${message.fileName ?: "Arquivo"}"
                MessageType.IMAGE -> "🖼️ Foto / Mídia"
                MessageType.POLL -> "📊 Enquete: ${message.pollQuestion ?: ""}".take(160)
                MessageType.EVENT -> "📅 Evento: ${message.eventTitle ?: ""}".take(160)
                MessageType.CALL_LOG -> "📞 ${message.text}"
            }

            if (isPublicRoom) {
                val roomRef = db.collection("public_rooms").document(chatId)
                val msgRef = roomRef.collection("messages").document()
                docPath = msgRef.path
                val payload = buildMessageMap(
                    userId = null,
                    chatId = null,
                    roomId = chatId,
                    roomVisibility = "PUBLIC",
                    senderId = uid,
                    senderName = senderName,
                    message = message
                )
                msgRef.set(payload).await()
                roomRef.update(
                    mapOf(
                        "lastMessagePreview" to preview.take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(msgRef.id)
            } else {
                val chatRef = db.collection("users").document(uid).collection("chats").document(chatId)
                val msgRef = chatRef.collection("messages").document()
                docPath = msgRef.path
                val payload = buildMessageMap(
                    userId = uid,
                    chatId = chatId,
                    roomId = null,
                    roomVisibility = null,
                    senderId = uid,
                    senderName = senderName,
                    message = message
                )
                msgRef.set(payload).await()
                chatRef.update(
                    mapOf(
                        "lastMessagePreview" to preview.take(200),
                        "lastMessageType" to message.messageType,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(msgRef.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun buildMessageMap(
        userId: String?,
        chatId: String?,
        roomId: String?,
        roomVisibility: String?,
        senderId: String,
        senderName: String,
        message: ChatMessage
    ): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "chatId" to chatId,
            "roomId" to roomId,
            "roomVisibility" to roomVisibility,
            "senderId" to senderId,
            "senderName" to senderName,
            "topic" to message.topic.ifBlank { "Geral" }.take(40),
            "messageType" to message.messageType,
            "text" to message.text.take(4000),
            "replyToId" to message.replyToId?.take(128),
            "replyPreview" to message.replyPreview?.take(160),
            "stickerId" to message.stickerId?.take(64),
            "audioPresetId" to message.audioPresetId?.take(64),
            "audioBase64" to message.audioBase64?.take(250000),
            "durationMs" to message.durationMs.coerceIn(0L, 600000L),
            "fileName" to message.fileName?.take(200),
            "fileSizeBytes" to message.fileSizeBytes.coerceIn(0L, 5000000000L),
            "fileMimeType" to message.fileMimeType?.take(120),
            "fileUri" to message.fileUri?.take(1000),
            "pollQuestion" to message.pollQuestion?.take(240),
            "pollOptions" to message.pollOptions?.take(6),
            "pollCounts" to message.pollCounts?.take(6),
            "pollSelectedIndex" to message.pollSelectedIndex.coerceIn(-1L, 5L),
            "pollAllowMultiple" to message.pollAllowMultiple,
            "eventTitle" to message.eventTitle?.take(120),
            "eventLocation" to message.eventLocation?.take(160),
            "eventDateTimeText" to message.eventDateTimeText?.take(80),
            "eventRsvpStatus" to message.eventRsvpStatus,
            "eventGoingCount" to message.eventGoingCount.coerceIn(0L, 50000L),
            "reactions" to message.reactions.take(10),
            "pinned" to message.pinned,
            "viewOnce" to message.viewOnce,
            "scheduledForMillis" to message.scheduledForMillis.coerceAtLeast(0L),
            "ephemeralExpiresAtMillis" to message.ephemeralExpiresAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return raw.filterValues { it != null } as Map<String, Any>
    }

    suspend fun votePoll(
        chatId: String,
        isPublicRoom: Boolean,
        message: ChatMessage,
        optionIndex: Int
    ): Result<Unit> {
        var docPath = "messages/${message.id}"
        return try {
            val uid = requireUserId()
            val options = message.pollOptions ?: return Result.success(Unit)
            if (optionIndex !in options.indices) return Result.success(Unit)

            val currentCounts = (message.pollCounts ?: List(options.size) { 0L }).toMutableList()
            while (currentCounts.size < options.size) currentCounts.add(0L)

            val prevIndex = message.pollSelectedIndex.toInt()
            if (!message.pollAllowMultiple && prevIndex in options.indices && prevIndex != optionIndex) {
                currentCounts[prevIndex] = (currentCounts[prevIndex] - 1L).coerceAtLeast(0L)
            }
            if (prevIndex != optionIndex || message.pollAllowMultiple) {
                currentCounts[optionIndex] = currentCounts[optionIndex] + 1L
            }

            val ref = if (isPublicRoom) {
                db.collection("public_rooms").document(chatId).collection("messages").document(message.id)
            } else {
                db.collection("users").document(uid).collection("chats").document(chatId).collection("messages").document(message.id)
            }
            docPath = ref.path
            val updateMap = if (isPublicRoom) {
                mapOf(
                    "pollCounts" to currentCounts,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "pollCounts" to currentCounts,
                    "pollSelectedIndex" to optionIndex.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            ref.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondToEvent(
        chatId: String,
        isPublicRoom: Boolean,
        message: ChatMessage,
        rsvp: EventRsvpStatus
    ): Result<Unit> {
        var docPath = "messages/${message.id}"
        return try {
            val uid = requireUserId()
            val wasGoing = message.eventRsvpStatus == EventRsvpStatus.GOING.name
            val nowGoing = rsvp == EventRsvpStatus.GOING
            val delta = when {
                !wasGoing && nowGoing -> 1L
                wasGoing && !nowGoing -> -1L
                else -> 0L
            }
            val nextGoing = (message.eventGoingCount + delta).coerceAtLeast(0L)

            val ref = if (isPublicRoom) {
                db.collection("public_rooms").document(chatId).collection("messages").document(message.id)
            } else {
                db.collection("users").document(uid).collection("chats").document(chatId).collection("messages").document(message.id)
            }
            docPath = ref.path
            val updateMap = if (isPublicRoom) {
                mapOf(
                    "eventGoingCount" to nextGoing,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "eventRsvpStatus" to rsvp.name,
                    "eventGoingCount" to nextGoing,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            ref.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(
        chatId: String,
        isPublicRoom: Boolean,
        message: ChatMessage,
        emoji: String
    ): Result<Unit> {
        var docPath = "messages/${message.id}"
        return try {
            val uid = requireUserId()
            val updated = message.reactions.toMutableList()
            if (updated.contains(emoji)) updated.remove(emoji) else if (updated.size < 10) updated.add(emoji)
            val ref = if (isPublicRoom) {
                db.collection("public_rooms").document(chatId).collection("messages").document(message.id)
            } else {
                db.collection("users").document(uid).collection("chats").document(chatId).collection("messages").document(message.id)
            }
            docPath = ref.path
            ref.update(
                mapOf(
                    "reactions" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePinMessage(
        chatId: String,
        isPublicRoom: Boolean,
        message: ChatMessage
    ): Result<Unit> {
        var docPath = "messages/${message.id}"
        return try {
            val uid = requireUserId()
            val ref = if (isPublicRoom) {
                db.collection("public_rooms").document(chatId).collection("messages").document(message.id)
            } else {
                db.collection("users").document(uid).collection("chats").document(chatId).collection("messages").document(message.id)
            }
            docPath = ref.path
            ref.update(
                mapOf(
                    "pinned" to !message.pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateChatSettings(
        chatId: String,
        pinned: Boolean? = null,
        archived: Boolean? = null,
        locked: Boolean? = null,
        ephemeralSeconds: Long? = null,
        slowModeSeconds: Long? = null,
        memberCountDelta: Long? = null
    ): Result<Unit> {
        var docPath = "chats/$chatId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("chats").document(chatId)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (pinned != null) updates["pinned"] = pinned
            if (archived != null) updates["archived"] = archived
            if (locked != null) updates["locked"] = locked
            if (ephemeralSeconds != null) updates["ephemeralSeconds"] = ephemeralSeconds.coerceIn(0L, 7776000L)
            if (slowModeSeconds != null) updates["slowModeSeconds"] = slowModeSeconds.coerceIn(0L, 3600L)
            if (memberCountDelta != null) updates["memberCount"] = FieldValue.increment(memberCountDelta)
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMemberToSupergroup(
        chatId: String,
        displayName: String,
        handle: String,
        role: MemberRole,
        avatarEmoji: String
    ): Result<Unit> {
        var docPath = "chats/$chatId/members"
        return try {
            val uid = requireUserId()
            val chatRef = db.collection("users").document(uid).collection("chats").document(chatId)
            val memberRef = chatRef.collection("members").document()
            docPath = memberRef.path
            memberRef.set(
                mapOf(
                    "userId" to uid,
                    "chatId" to chatId,
                    "displayName" to displayName.trim().take(60).ifEmpty { "Novo Membro" },
                    "handle" to handle.trim().take(40).ifEmpty { "@membro" },
                    "role" to role.name,
                    "muted" to false,
                    "avatarEmoji" to avatarEmoji.ifBlank { "🧑" }.take(16),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            chatRef.update(
                mapOf(
                    "memberCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMemberMute(chatId: String, member: ChatMember): Result<Unit> {
        var docPath = "chats/$chatId/members/${member.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("chats").document(chatId).collection("members").document(member.id)
            docPath = ref.path
            ref.update(
                mapOf(
                    "muted" to !member.muted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun startCallRecord(
        accountId: String,
        chatId: String,
        peerName: String,
        callType: CallType
    ): Result<String> {
        var docPath = "calls"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("calls").document()
            docPath = ref.path
            val quality = if (callType == CallType.VIDEO_HD) "1080p60 HD" else "Opus 48kHz HD"
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "accountId" to accountId.takeIf { it.isNotBlank() },
                "chatId" to chatId.take(128),
                "peerName" to peerName.trim().take(80).ifEmpty { "Chamada HD" },
                "callType" to callType.name,
                "direction" to CallDirection.OUTGOING.name,
                "status" to CallStatus.CONNECTED.name,
                "qualityLabel" to quality,
                "durationSeconds" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            ref.set(payload.filterValues { it != null } as Map<String, Any>).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun endCallRecord(callId: String, durationSeconds: Long): Result<Unit> {
        var docPath = "calls/$callId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("calls").document(callId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to CallStatus.ENDED.name,
                    "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun postStatusStory(
        accountId: String,
        authorDisplayName: String,
        caption: String,
        bgColorHex: String,
        mediaUri: String?
    ): Result<Unit> {
        var docPath = "statuses"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("statuses").document()
            docPath = ref.path
            val raw = mutableMapOf<String, Any?>(
                "userId" to uid,
                "accountId" to accountId.takeIf { it.isNotBlank() },
                "authorName" to authorDisplayName.ifBlank { currentDisplayName() }.take(60),
                "caption" to caption.trim().take(300).ifEmpty { "Atualização no ZapFlow ⚡" },
                "bgColorHex" to bgColorHex.ifBlank { "#00A86B" }.take(12),
                "mediaUri" to mediaUri?.take(1000),
                "viewedCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            ref.set(raw.filterValues { it != null } as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMaxFileLimitProfile(limitMb: Long): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "maxFileLimitMb" to limitMb.coerceIn(256L, 4096L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
