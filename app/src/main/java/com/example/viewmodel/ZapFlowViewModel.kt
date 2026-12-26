package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalPrefsRepository
import com.example.data.LocalSettings
import com.example.data.UiState
import com.example.data.ZapFlowRepository
import com.example.media.AudioEngine
import com.example.media.FileTransferManager
import com.example.media.PickedFileInfo
import com.example.media.TransferProgress
import com.example.model.CallRecord
import com.example.model.CallType
import com.example.model.ChatMember
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.EventRsvpStatus
import com.example.model.MemberRole
import com.example.model.MessageType
import com.example.model.PublicRoom
import com.example.model.StatusStory
import com.example.model.StickerCatalog
import com.example.model.StickerItem
import com.example.model.UserProfile
import com.example.model.ZapAccount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ZapFlowViewModel(
    private val repository: ZapFlowRepository,
    private val prefsRepository: LocalPrefsRepository,
    val audioEngine: AudioEngine,
    val fileTransferManager: FileTransferManager,
    val currentUserId: String
) : ViewModel() {

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    val localSettings: StateFlow<LocalSettings> = prefsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalSettings())

    val transferProgress: StateFlow<Map<String, TransferProgress>> = fileTransferManager.transfers

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Profile stream error", unwrapFirestore(error))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val zapAccountsState: StateFlow<UiState<List<ZapAccount>>> = repository.observeZapAccounts(currentUserId)
        .map<List<ZapAccount>, UiState<List<ZapAccount>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestore(error)
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(UiState.Error(root.message ?: "Erro ao carregar contas Zap"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeAccount: StateFlow<ZapAccount?> = combine(zapAccountsState, localSettings) { state, prefs ->
        val accounts = (state as? UiState.Success)?.data ?: emptyList()
        accounts.firstOrNull { it.id == prefs.activeAccountId } ?: accounts.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val chatsState: StateFlow<UiState<List<ChatThread>>> = combine(
        repository.observeChats(currentUserId),
        activeAccount
    ) { chats, account ->
        val accId = account?.id ?: ""
        val filtered = if (accId.isBlank()) chats else chats.filter {
            it.accountId == accId || (it.accountId.isBlank() && accId == "acc_principal")
        }
        UiState.Success(filtered) as UiState<List<ChatThread>>
    }
        .catch { error ->
            val fsError = unwrapFirestore(error)
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Chats stream error", root)
            emit(UiState.Error(root.message ?: "Erro ao carregar conversas"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicRoomsState: StateFlow<UiState<List<PublicRoom>>> = repository.observePublicRooms()
        .map<List<PublicRoom>, UiState<List<PublicRoom>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestore(error)
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Public rooms stream error", root)
            emit(UiState.Error(root.message ?: "Erro ao carregar supergrupos públicos"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val callsState: StateFlow<UiState<List<CallRecord>>> = combine(
        repository.observeCalls(currentUserId),
        activeAccount
    ) { calls, account ->
        val accId = account?.id ?: ""
        val filtered = if (accId.isBlank()) calls else calls.filter {
            it.accountId == accId || (it.accountId.isBlank() && accId == "acc_principal")
        }
        UiState.Success(filtered) as UiState<List<CallRecord>>
    }
        .catch { error ->
            val fsError = unwrapFirestore(error)
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(UiState.Error(root.message ?: "Erro ao carregar chamadas"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val statusesState: StateFlow<UiState<List<StatusStory>>> = combine(
        repository.observeStatuses(currentUserId),
        activeAccount
    ) { stories, account ->
        val accId = account?.id ?: ""
        val filtered = if (accId.isBlank()) stories else stories.filter {
            it.accountId == accId || (it.accountId.isBlank() && accId == "acc_principal")
        }
        UiState.Success(filtered) as UiState<List<StatusStory>>
    }
        .catch { error ->
            val fsError = unwrapFirestore(error)
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(UiState.Error(root.message ?: "Erro ao carregar atualizações"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val activeChatKey = MutableStateFlow<Pair<String, Boolean>?>(null)

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = activeChatKey
        .flatMapLatest { key ->
            if (key == null) flowOf(UiState.Loading)
            else repository.observeMessages(currentUserId, key.first, key.second)
                .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestore(error)
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    emit(UiState.Error(root.message ?: "Erro ao carregar mensagens"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val membersState: StateFlow<UiState<List<ChatMember>>> = activeChatKey
        .flatMapLatest { key ->
            if (key == null || key.second) flowOf(UiState.Success(emptyList()))
            else repository.observeMembers(currentUserId, key.first)
                .map<List<ChatMember>, UiState<List<ChatMember>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestore(error)
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    emit(UiState.Error(root.message ?: "Erro ao carregar membros"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserBootstrapped().onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun selectChat(chatId: String, isPublicRoom: Boolean) {
        activeChatKey.value = chatId to isPublicRoom
    }

    fun clearNotices() {
        _actionError.value = null
        _actionBanner.value = null
    }

    private fun activeAccountId(): String = activeAccount.value?.id ?: "acc_principal"
    private fun activeSenderName(): String = activeAccount.value?.displayName?.ifBlank { null } ?: "Você"

    fun switchZapAccount(accountId: String) {
        viewModelScope.launch {
            prefsRepository.setActiveAccountId(accountId)
            val target = (zapAccountsState.value as? UiState.Success)?.data?.firstOrNull { it.id == accountId }
            if (target != null) {
                _actionBanner.value = "Conta ativa: ${target.avatarEmoji} ${target.displayName}"
            }
        }
    }

    fun createZapAccount(
        displayName: String,
        handle: String,
        statusBio: String,
        avatarEmoji: String,
        avatarColorHex: String
    ) {
        viewModelScope.launch {
            repository.createZapAccount(displayName, handle, statusBio, avatarEmoji, avatarColorHex)
                .onSuccess { newId ->
                    prefsRepository.setActiveAccountId(newId)
                    _actionBanner.value = "Conta $displayName criada e ativada!"
                }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Erro ao criar conta"
                }
        }
    }

    fun deleteZapAccount(accountId: String) {
        viewModelScope.launch {
            val accounts = (zapAccountsState.value as? UiState.Success)?.data ?: emptyList()
            if (accounts.size <= 1) {
                _actionError.value = "Você precisa manter pelo menos 1 conta Zap."
                return@launch
            }
            repository.deleteZapAccount(accountId)
                .onSuccess {
                    val remaining = accounts.firstOrNull { it.id != accountId }
                    if (remaining != null) {
                        prefsRepository.setActiveAccountId(remaining.id)
                    }
                    _actionBanner.value = "Conta removida!"
                }
                .onFailure { _actionError.value = it.localizedMessage }
        }
    }

    fun createChatOrSupergroup(
        title: String,
        chatType: ChatType,
        avatarEmoji: String,
        avatarColorHex: String,
        description: String,
        memberCount: Long,
        maxMembers: Long,
        slowModeSeconds: Long,
        topics: List<String>,
        publishPublic: Boolean,
        onCreated: (String, Boolean) -> Unit
    ) {
        viewModelScope.launch {
            repository.createChat(
                accountId = activeAccountId(),
                senderDisplayName = activeSenderName(),
                title = title,
                chatType = chatType,
                avatarEmoji = avatarEmoji,
                avatarColorHex = avatarColorHex,
                description = description,
                initialMemberCount = memberCount,
                maxMembers = maxMembers,
                slowModeSeconds = slowModeSeconds,
                topics = topics,
                alsoPublishPublicRoom = publishPublic
            ).onSuccess { createdId ->
                if (createdId.startsWith("public:")) {
                    onCreated(createdId.removePrefix("public:"), true)
                } else {
                    onCreated(createdId, false)
                }
            }.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Falha ao criar conversa"
            }
        }
    }

    fun sendTextMessage(
        chatId: String,
        isPublicRoom: Boolean,
        text: String,
        topic: String,
        replyTo: ChatMessage?,
        viewOnce: Boolean = false,
        ephemeralSeconds: Long = 0L,
        delayMinutes: Int = 0
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val msgType = if (clean.length <= 8 && clean.none { it.isLetterOrDigit() }) {
            MessageType.EMOJI.name
        } else {
            MessageType.TEXT.name
        }
        val scheduleMillis = if (delayMinutes > 0) System.currentTimeMillis() + delayMinutes * 60_000L else 0L
        val ephemeralMillis = if (ephemeralSeconds > 0L) System.currentTimeMillis() + ephemeralSeconds * 1000L else 0L

        val message = ChatMessage(
            topic = topic,
            messageType = msgType,
            text = clean,
            replyToId = replyTo?.id,
            replyPreview = replyTo?.let { "${it.senderName}: ${it.text.ifBlank { it.messageType }}" }?.take(140),
            viewOnce = viewOnce,
            scheduledForMillis = scheduleMillis,
            ephemeralExpiresAtMillis = ephemeralMillis
        )
        viewModelScope.launch {
            if (delayMinutes > 0) {
                _actionBanner.value = "Mensagem agendada para daqui a $delayMinutes min!"
                delay((delayMinutes * 1000L).coerceAtMost(8000L))
            }
            repository.sendMessage(chatId, isPublicRoom, message, activeSenderName()).onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun sendSticker(
        chatId: String,
        isPublicRoom: Boolean,
        sticker: StickerItem,
        topic: String,
        customAudioBase64: String? = null,
        customDurationMs: Long = 0L
    ) {
        val isAudio = !customAudioBase64.isNullOrBlank() || sticker.defaultAudioPresetId != null
        val msg = ChatMessage(
            topic = topic,
            messageType = if (isAudio) MessageType.AUDIO_STICKER.name else MessageType.STICKER.name,
            text = sticker.label,
            stickerId = sticker.id,
            audioPresetId = sticker.defaultAudioPresetId,
            audioBase64 = customAudioBase64,
            durationMs = if (customDurationMs > 0L) customDurationMs else sticker.durationMs
        )
        viewModelScope.launch {
            repository.sendMessage(chatId, isPublicRoom, msg, activeSenderName()).onSuccess {
                if (isAudio) {
                    audioEngine.playAudioStickerOrClip(
                        playbackKey = it,
                        presetId = sticker.defaultAudioPresetId,
                        audioBase64 = customAudioBase64
                    )
                }
            }.onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun sendVoiceNote(
        chatId: String,
        isPublicRoom: Boolean,
        topic: String,
        audioBase64: String,
        durationMs: Long
    ) {
        val msg = ChatMessage(
            topic = topic,
            messageType = MessageType.VOICE_NOTE.name,
            text = "Mensagem de voz (${durationMs / 1000}s)",
            audioBase64 = audioBase64,
            durationMs = durationMs
        )
        viewModelScope.launch {
            repository.sendMessage(chatId, isPublicRoom, msg, activeSenderName()).onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun sendPickedFile(
        chatId: String,
        isPublicRoom: Boolean,
        topic: String,
        uri: Uri,
        isImage: Boolean = false
    ) {
        val info: PickedFileInfo = fileTransferManager.inspectUri(uri)
        val limitBytes = localSettings.value.maxFileLimitMb.toLong() * 1024L * 1024L
        if (info.sizeBytes > limitBytes) {
            _actionError.value = "Arquivo (${FileTransferManager.formatBytes(info.sizeBytes)}) excede o limite configurado (${localSettings.value.maxFileLimitMb} MB). Aumente o limite na aba Inovações!"
            return
        }
        val msg = ChatMessage(
            topic = topic,
            messageType = if (isImage) MessageType.IMAGE.name else MessageType.FILE.name,
            text = "${info.displayName} (${FileTransferManager.formatBytes(info.sizeBytes)})",
            fileName = info.displayName,
            fileSizeBytes = info.sizeBytes,
            fileMimeType = info.mimeType,
            fileUri = info.uri
        )
        viewModelScope.launch {
            repository.sendMessage(chatId, isPublicRoom, msg, activeSenderName()).onSuccess { msgId ->
                fileTransferManager.startChunkedTransfer(msgId, info.sizeBytes)
            }.onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun sendSimulatedLargeArchive(
        chatId: String,
        isPublicRoom: Boolean,
        topic: String,
        fileName: String,
        sizeBytes: Long
    ) {
        val msg = ChatMessage(
            topic = topic,
            messageType = MessageType.FILE.name,
            text = "$fileName (${FileTransferManager.formatBytes(sizeBytes)})",
            fileName = fileName,
            fileSizeBytes = sizeBytes,
            fileMimeType = "application/zip"
        )
        viewModelScope.launch {
            repository.sendMessage(chatId, isPublicRoom, msg, activeSenderName()).onSuccess { msgId ->
                fileTransferManager.startChunkedTransfer(msgId, sizeBytes)
            }.onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun sendPoll(
        chatId: String,
        isPublicRoom: Boolean,
        topic: String,
        question: String,
        options: List<String>,
        allowMultiple: Boolean
    ) {
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.take(6)
        if (question.isBlank() || cleanOpts.size < 2) {
            _actionError.value = "Informe a pergunta e pelo menos 2 opções."
            return
        }
        val msg = ChatMessage(
            topic = topic,
            messageType = MessageType.POLL.name,
            text = question.trim(),
            pollQuestion = question.trim(),
            pollOptions = cleanOpts,
            pollCounts = List(cleanOpts.size) { 0L },
            pollSelectedIndex = -1L,
            pollAllowMultiple = allowMultiple
        )
        viewModelScope.launch {
            repository.sendMessage(chatId, isPublicRoom, msg, activeSenderName()).onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun sendEvent(
        chatId: String,
        isPublicRoom: Boolean,
        topic: String,
        title: String,
        dateTimeText: String,
        location: String,
        description: String
    ) {
        if (title.isBlank()) {
            _actionError.value = "Informe o título do evento."
            return
        }
        val msg = ChatMessage(
            topic = topic,
            messageType = MessageType.EVENT.name,
            text = description.trim().ifEmpty { "Evento agendado no ZapFlow" },
            eventTitle = title.trim(),
            eventDateTimeText = dateTimeText.trim().ifEmpty { "Hoje, 20:00" },
            eventLocation = location.trim().ifEmpty { "Chamada HD no ZapFlow" },
            eventRsvpStatus = EventRsvpStatus.GOING.name,
            eventGoingCount = 1L
        )
        viewModelScope.launch {
            repository.sendMessage(chatId, isPublicRoom, msg, activeSenderName()).onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun votePoll(chatId: String, isPublicRoom: Boolean, message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch {
            repository.votePoll(chatId, isPublicRoom, message, optionIndex).onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun respondToEvent(chatId: String, isPublicRoom: Boolean, message: ChatMessage, rsvp: EventRsvpStatus) {
        viewModelScope.launch {
            repository.respondToEvent(chatId, isPublicRoom, message, rsvp).onFailure {
                _actionError.value = it.localizedMessage
            }
        }
    }

    fun toggleReaction(chatId: String, isPublicRoom: Boolean, message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(chatId, isPublicRoom, message, emoji)
        }
    }

    fun togglePinMessage(chatId: String, isPublicRoom: Boolean, message: ChatMessage) {
        viewModelScope.launch {
            repository.togglePinMessage(chatId, isPublicRoom, message)
        }
    }

    fun updateChatSettings(
        chatId: String,
        pinned: Boolean? = null,
        archived: Boolean? = null,
        locked: Boolean? = null,
        ephemeralSeconds: Long? = null,
        slowModeSeconds: Long? = null
    ) {
        viewModelScope.launch {
            repository.updateChatSettings(
                chatId = chatId,
                pinned = pinned,
                archived = archived,
                locked = locked,
                ephemeralSeconds = ephemeralSeconds,
                slowModeSeconds = slowModeSeconds
            )
        }
    }

    fun addSupergroupMember(chatId: String, name: String, role: MemberRole) {
        viewModelScope.launch {
            val handle = "@${name.lowercase().replace(" ", "_").take(20)}"
            repository.addMemberToSupergroup(
                chatId = chatId,
                displayName = name,
                handle = handle,
                role = role,
                avatarEmoji = if (role == MemberRole.ADMIN) "🛡️" else "🧑"
            )
        }
    }

    fun toggleMemberMute(chatId: String, member: ChatMember) {
        viewModelScope.launch {
            repository.toggleMemberMute(chatId, member)
        }
    }

    fun startHdCall(chatId: String, peerName: String, callType: CallType, onCallCreated: (String) -> Unit) {
        viewModelScope.launch {
            repository.startCallRecord(activeAccountId(), chatId, peerName, callType)
                .onSuccess { callId -> onCallCreated(callId) }
                .onFailure { _actionError.value = it.localizedMessage }
        }
    }

    fun endHdCall(callId: String, durationSeconds: Long, chatId: String?, isPublicRoom: Boolean, callType: CallType) {
        viewModelScope.launch {
            repository.endCallRecord(callId, durationSeconds)
            if (!chatId.isNullOrBlank()) {
                val label = if (callType == CallType.VIDEO_HD) "Chamada de Vídeo HD" else "Chamada de Voz HD"
                repository.sendMessage(
                    chatId = chatId,
                    isPublicRoom = isPublicRoom,
                    message = ChatMessage(
                        messageType = MessageType.CALL_LOG.name,
                        text = "$label (${durationSeconds}s) • Concluída"
                    ),
                    senderDisplayName = activeSenderName()
                )
            }
        }
    }

    fun postStatus(caption: String, bgColorHex: String, mediaUri: Uri?) {
        viewModelScope.launch {
            repository.postStatusStory(activeAccountId(), activeSenderName(), caption, bgColorHex, mediaUri?.toString())
                .onSuccess { _actionBanner.value = "Status publicado por 24h!" }
                .onFailure { _actionError.value = it.localizedMessage }
        }
    }

    fun setMaxFileLimitMb(limitMb: Int) {
        viewModelScope.launch {
            prefsRepository.setMaxFileLimitMb(limitMb)
            repository.updateMaxFileLimitProfile(limitMb.toLong())
            _actionBanner.value = "Limite de envio atualizado para ${if (limitMb >= 1024) "${limitMb / 1024.0} GB" else "$limitMb MB"}!"
        }
    }

    fun setDarkMode(override: Boolean?) {
        viewModelScope.launch { prefsRepository.setDarkMode(override) }
    }

    fun setLockPin(pin: String) {
        viewModelScope.launch {
            prefsRepository.setLockPin(pin)
            _actionBanner.value = "PIN das conversas trancadas atualizado!"
        }
    }

    fun previewAudioSticker(sticker: StickerItem) {
        audioEngine.playAudioStickerOrClip(
            playbackKey = "preview_${sticker.id}",
            presetId = sticker.defaultAudioPresetId,
            audioBase64 = null
        )
    }

    private fun unwrapFirestore(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()

    private fun isPureCancellation(error: Throwable): Boolean =
        unwrapFirestore(error) == null && error is CancellationException

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }

    private companion object {
        const val TAG = "ZapFlowVM"
    }
}
