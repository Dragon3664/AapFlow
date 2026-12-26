package com.example.model

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ChatType {
    DIRECT, GROUP, SUPERGROUP, CHANNEL, SAVED;

    companion object {
        fun fromRaw(raw: String?): ChatType =
            entries.firstOrNull { it.name == raw } ?: DIRECT
    }
}

enum class MessageType {
    TEXT, EMOJI, STICKER, AUDIO_STICKER, VOICE_NOTE, FILE, IMAGE, POLL, EVENT, CALL_LOG;

    companion object {
        fun fromRaw(raw: String?): MessageType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class EventRsvpStatus {
    NONE, GOING, MAYBE, DECLINED;

    companion object {
        fun fromRaw(raw: String?): EventRsvpStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class MemberRole {
    OWNER, ADMIN, MODERATOR, MEMBER;

    companion object {
        fun fromRaw(raw: String?): MemberRole =
            entries.firstOrNull { it.name == raw } ?: MEMBER
    }
}

enum class CallType {
    VOICE_HD, VIDEO_HD;

    companion object {
        fun fromRaw(raw: String?): CallType =
            entries.firstOrNull { it.name == raw } ?: VOICE_HD
    }
}

enum class CallDirection {
    OUTGOING, INCOMING, MISSED;

    companion object {
        fun fromRaw(raw: String?): CallDirection =
            entries.firstOrNull { it.name == raw } ?: OUTGOING
    }
}

enum class CallStatus {
    RINGING, CONNECTED, ENDED;

    companion object {
        fun fromRaw(raw: String?): CallStatus =
            entries.firstOrNull { it.name == raw } ?: ENDED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val statusBio: String = "",
    val avatarEmoji: String = "⚡",
    val maxFileLimitMb: Long = 2048L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ZapAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val virtualPhone: String = "",
    val statusBio: String = "",
    val avatarEmoji: String = "⚡",
    val avatarColorHex: String = "#00A86B",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val title: String = "",
    val chatType: String = ChatType.DIRECT.name,
    val avatarEmoji: String = "💬",
    val avatarColorHex: String = "#00A86B",
    val description: String = "",
    val memberCount: Long = 2L,
    val maxMembers: Long = 256L,
    val slowModeSeconds: Long = 0L,
    val ephemeralSeconds: Long = 0L,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val locked: Boolean = false,
    val unreadCount: Long = 0L,
    val lastMessagePreview: String = "",
    val lastMessageType: String = "NONE",
    val topics: List<String> = listOf("Geral"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val topic: String = "Geral",
    val messageType: String = MessageType.TEXT.name,
    val text: String = "",
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val stickerId: String? = null,
    val audioPresetId: String? = null,
    val audioBase64: String? = null,
    val durationMs: Long = 0L,
    val fileName: String? = null,
    val fileSizeBytes: Long = 0L,
    val fileMimeType: String? = null,
    val fileUri: String? = null,
    val pollQuestion: String? = null,
    val pollOptions: List<String>? = null,
    val pollCounts: List<Long>? = null,
    val pollSelectedIndex: Long = -1L,
    val pollAllowMultiple: Boolean = false,
    val eventTitle: String? = null,
    val eventLocation: String? = null,
    val eventDateTimeText: String? = null,
    val eventRsvpStatus: String = EventRsvpStatus.NONE.name,
    val eventGoingCount: Long = 0L,
    val reactions: List<String> = emptyList(),
    val pinned: Boolean = false,
    val viewOnce: Boolean = false,
    val scheduledForMillis: Long = 0L,
    val ephemeralExpiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chatId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val role: String = MemberRole.MEMBER.name,
    val muted: Boolean = false,
    val avatarEmoji: String = "🧑",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val chatId: String = "",
    val peerName: String = "",
    val callType: String = CallType.VOICE_HD.name,
    val direction: String = CallDirection.OUTGOING.name,
    val status: String = CallStatus.CONNECTED.name,
    val qualityLabel: String = "Opus 48kHz HD",
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusStory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val authorName: String = "",
    val caption: String = "",
    val bgColorHex: String = "#00A86B",
    val mediaUri: String? = null,
    val viewedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicRoom(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val roomType: String = ChatType.SUPERGROUP.name,
    val roomVisibility: String = "PUBLIC",
    val avatarEmoji: String = "🌐",
    val avatarColorHex: String = "#0EA5E9",
    val memberCount: Long = 1000L,
    val maxMembers: Long = 5000L,
    val slowModeSeconds: Long = 0L,
    val topics: List<String> = listOf("Geral", "Avisos", "Mídia"),
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicRoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomVisibility: String = "PUBLIC",
    val senderId: String = "",
    val senderName: String = "",
    val topic: String = "Geral",
    val messageType: String = MessageType.TEXT.name,
    val text: String = "",
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val stickerId: String? = null,
    val audioPresetId: String? = null,
    val audioBase64: String? = null,
    val durationMs: Long = 0L,
    val fileName: String? = null,
    val fileSizeBytes: Long = 0L,
    val fileMimeType: String? = null,
    val fileUri: String? = null,
    val pollQuestion: String? = null,
    val pollOptions: List<String>? = null,
    val pollCounts: List<Long>? = null,
    val pollSelectedIndex: Long = -1L,
    val pollAllowMultiple: Boolean = false,
    val eventTitle: String? = null,
    val eventLocation: String? = null,
    val eventDateTimeText: String? = null,
    val eventRsvpStatus: String = EventRsvpStatus.NONE.name,
    val eventGoingCount: Long = 0L,
    val reactions: List<String> = emptyList(),
    val pinned: Boolean = false,
    val viewOnce: Boolean = false,
    val scheduledForMillis: Long = 0L,
    val ephemeralExpiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun PublicRoomMessage.toChatMessage(): ChatMessage = ChatMessage(
    id = id,
    userId = senderId,
    chatId = roomId,
    senderId = senderId,
    senderName = senderName,
    topic = topic,
    messageType = messageType,
    text = text,
    replyToId = replyToId,
    replyPreview = replyPreview,
    stickerId = stickerId,
    audioPresetId = audioPresetId,
    audioBase64 = audioBase64,
    durationMs = durationMs,
    fileName = fileName,
    fileSizeBytes = fileSizeBytes,
    fileMimeType = fileMimeType,
    fileUri = fileUri,
    pollQuestion = pollQuestion,
    pollOptions = pollOptions,
    pollCounts = pollCounts,
    pollSelectedIndex = pollSelectedIndex,
    pollAllowMultiple = pollAllowMultiple,
    eventTitle = eventTitle,
    eventLocation = eventLocation,
    eventDateTimeText = eventDateTimeText,
    eventRsvpStatus = eventRsvpStatus,
    eventGoingCount = eventGoingCount,
    reactions = reactions,
    pinned = pinned,
    viewOnce = viewOnce,
    scheduledForMillis = scheduledForMillis,
    ephemeralExpiresAtMillis = ephemeralExpiresAtMillis,
    createdAt = createdAt,
    updatedAt = updatedAt
)

data class StickerItem(
    val id: String,
    val label: String,
    val drawableRes: Int? = null,
    val emojiArt: String = "",
    val accentHex: Long = 0xFF00C875,
    val defaultAudioPresetId: String? = null,
    val audioTitle: String? = null,
    val durationMs: Long = 0L
)

object StickerCatalog {
    val staticStickers = listOf(
        StickerItem("sticker_capybara", "Capivara Vibes", drawableRes = R.drawable.img_sticker_capybara),
        StickerItem("sticker_djcat", "Gato DJ", drawableRes = R.drawable.img_sticker_djcat),
        StickerItem("sticker_robopup", "RoboDog Amor", drawableRes = R.drawable.img_sticker_robopup),
        StickerItem("sticker_rocket", "Decolando!", emojiArt = "🚀", accentHex = 0xFF0EA5E9),
        StickerItem("sticker_fire", "Mandou Bem!", emojiArt = "🔥", accentHex = 0xFFF97316),
        StickerItem("sticker_party", "Sextou!", emojiArt = "🥳", accentHex = 0xFFEC4899),
        StickerItem("sticker_100", "Nota 1000", emojiArt = "💯", accentHex = 0xFF10B981),
        StickerItem("sticker_mindblown", "Chocado!", emojiArt = "🤯", accentHex = 0xFF8B5CF6)
    )

    val audioStickers = listOf(
        StickerItem(
            id = "audio_capy_chill",
            label = "Capivara Suave",
            drawableRes = R.drawable.img_sticker_capybara,
            defaultAudioPresetId = "chill_chime",
            audioTitle = "Acorde Zen",
            durationMs = 1600L
        ),
        StickerItem(
            id = "audio_djcat_drop",
            label = "Drop do DJ",
            drawableRes = R.drawable.img_sticker_djcat,
            defaultAudioPresetId = "dj_drop",
            audioTitle = "Batida Synth",
            durationMs = 2100L
        ),
        StickerItem(
            id = "audio_pup_love",
            label = "Coração Pulse",
            drawableRes = R.drawable.img_sticker_robopup,
            defaultAudioPresetId = "heart_pulse",
            audioTitle = "Batimento Feliz",
            durationMs = 1500L
        ),
        StickerItem(
            id = "audio_applause",
            label = "Palmas / Aplausos",
            emojiArt = "👏",
            accentHex = 0xFF10B981,
            defaultAudioPresetId = "applause_synth",
            audioTitle = "Fanfarra 👏",
            durationMs = 1900L
        ),
        StickerItem(
            id = "audio_laugh",
            label = "Risada Turbo",
            emojiArt = "😂",
            accentHex = 0xFFF59E0B,
            defaultAudioPresetId = "laugh_boing",
            audioTitle = "Risada Boing",
            durationMs = 1400L
        ),
        StickerItem(
            id = "audio_horn",
            label = "Buzina Épica",
            emojiArt = "📣",
            accentHex = 0xFFEF4444,
            defaultAudioPresetId = "air_horn",
            audioTitle = "Corneta HD",
            durationMs = 1700L
        )
    )

    fun findById(id: String?): StickerItem? =
        (audioStickers + staticStickers).firstOrNull { it.id == id }
}

object EmojiCatalog {
    val categories: List<Pair<String, List<String>>> = listOf(
        "Populares" to listOf("😂", "❤️", "🔥", "👏", "😍", "🙏", "🥳", "🚀", "💯", "😎", "🤩", "🫶", "⚡", "🎉", "🤯", "🤝"),
        "Carinhas" to listOf("😀", "😃", "😄", "😁", "😅", "🤣", "😊", "😇", "😉", "😌", "🥰", "😘", "😋", "😜", "🤪", "🤨", "🧐", "🤓", "🥹", "😭"),
        "Gestos" to listOf("👍", "👎", "👌", "✌️", "🤞", "🤟", "🤘", "🤙", "👋", "🙌", "🫶", "💪", "🫡", "✍️", "👀", "🗣️"),
        "Mídia & Som" to listOf("🎵", "🎶", "🎧", "🎤", "🔊", "🎙️", "📹", "📸", "🎬", "📊", "📅", "📁", "📦", "💎", "🏆", "🌟")
    )

    val quickReactions = listOf("❤️", "😂", "🔥", "👏", "😮", "🙏", "👍")
}
