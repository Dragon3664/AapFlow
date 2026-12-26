package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.media.FileTransferManager
import com.example.media.TransferProgress
import com.example.model.ChatMessage
import com.example.model.EmojiCatalog
import com.example.model.EventRsvpStatus
import com.example.model.MessageType
import com.example.model.StickerCatalog
import com.example.ui.theme.DarkIncomingBubble
import com.example.ui.theme.DarkOutgoingBubble
import com.example.ui.theme.LightIncomingBubble
import com.example.ui.theme.LightOutgoingBubble
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessageBubbleItem(
    message: ChatMessage,
    isMine: Boolean,
    isDark: Boolean = isSystemInDarkTheme(),
    playingId: String?,
    transferProgress: TransferProgress?,
    onPlayAudio: (playbackKey: String, presetId: String?, audioBase64: String?, speed: Float) -> Unit,
    onStopAudio: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onRsvpEvent: (EventRsvpStatus) -> Unit,
    onToggleReaction: (String) -> Unit,
    onReply: () -> Unit,
    onPin: () -> Unit,
    onSpeakText: (String) -> Unit,
    onToggleFilePause: (String) -> Unit,
    onOpenFile: (String?, String?) -> Unit
) {
    val msgType = MessageType.fromRaw(message.messageType)
    val bubbleColor = when {
        msgType == MessageType.STICKER || msgType == MessageType.AUDIO_STICKER -> Color.Transparent
        isMine && isDark -> DarkOutgoingBubble
        isMine && !isDark -> LightOutgoingBubble
        !isMine && isDark -> DarkIncomingBubble
        else -> LightIncomingBubble
    }
    var showMenu by remember { mutableStateOf(false) }
    var viewOnceRevealed by remember { mutableStateOf(false) }
    val timeLabel = remember(message.createdAt) {
        val date = message.createdAt?.toDate() ?: Date()
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
    }

    Column(
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Box {
            Surface(
                color = bubbleColor,
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isMine) 18.dp else 4.dp,
                    bottomEnd = if (isMine) 4.dp else 18.dp
                ),
                tonalElevation = if (bubbleColor == Color.Transparent) 0.dp else 1.dp,
                shadowElevation = if (bubbleColor == Color.Transparent) 0.dp else 1.dp,
                modifier = Modifier
                    .widthIn(min = 110.dp, max = 310.dp)
                    .clickable { showMenu = true }
            ) {
                Column(modifier = Modifier.padding(if (bubbleColor == Color.Transparent) 4.dp else 10.dp)) {
                    if (!isMine && message.senderName.isNotBlank()) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                    }

                    if (!message.replyPreview.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = message.replyPreview,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (message.viewOnce && !viewOnceRevealed) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewOnceRevealed = true }
                                .padding(6.dp)
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Mensagem de Visualização Única • Toque para abrir",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        when (msgType) {
                            MessageType.EMOJI -> {
                                Text(text = message.text, fontSize = 42.sp)
                            }

                            MessageType.TEXT -> {
                                Text(text = message.text, style = MaterialTheme.typography.bodyLarge)
                            }

                            MessageType.STICKER, MessageType.AUDIO_STICKER -> {
                                AudioOrStaticStickerBubble(
                                    message = message,
                                    isAudio = msgType == MessageType.AUDIO_STICKER,
                                    isPlaying = playingId == message.id,
                                    onTogglePlay = {
                                        if (playingId == message.id) onStopAudio()
                                        else onPlayAudio(message.id, message.audioPresetId, message.audioBase64, 1.0f)
                                    }
                                )
                            }

                            MessageType.VOICE_NOTE -> {
                                VoiceNoteBubble(
                                    message = message,
                                    isPlaying = playingId == message.id,
                                    onPlay = { spd ->
                                        if (playingId == message.id) onStopAudio()
                                        else onPlayAudio(message.id, null, message.audioBase64, spd)
                                    }
                                )
                            }

                            MessageType.IMAGE -> {
                                Column {
                                    if (!message.fileUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = message.fileUri,
                                            contentDescription = message.fileName ?: "Imagem",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(190.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Spacer(Modifier.height(6.dp))
                                    }
                                    Text(
                                        text = message.fileName ?: "Foto enviada",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            MessageType.FILE -> {
                                LargeFileBubble(
                                    message = message,
                                    transfer = transferProgress,
                                    onTogglePause = { onToggleFilePause(message.id) },
                                    onOpen = { onOpenFile(message.fileUri, message.fileMimeType) }
                                )
                            }

                            MessageType.POLL -> {
                                PollBubble(message = message, onVote = onVotePoll)
                            }

                            MessageType.EVENT -> {
                                EventBubble(message = message, onRsvp = onRsvpEvent)
                            }

                            MessageType.CALL_LOG -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(message.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (message.pinned) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Fixada",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        if (message.scheduledForMillis > 0L) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = "Agendada",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isMine) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.DoneAll,
                                contentDescription = "Entregue",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    EmojiCatalog.quickReactions.forEach { r ->
                        Text(
                            text = r,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    onToggleReaction(r)
                                    showMenu = false
                                }
                                .padding(6.dp)
                        )
                    }
                }
                DropdownMenuItem(
                    text = { Text("Responder") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null) },
                    onClick = { showMenu = false; onReply() }
                )
                DropdownMenuItem(
                    text = { Text(if (message.pinned) "Desafixar" else "Fixar no topo") },
                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                    onClick = { showMenu = false; onPin() }
                )
                if (message.text.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text("Ouvir em voz alta") },
                        leadingIcon = { Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null) },
                        onClick = { showMenu = false; onSpeakText(message.text) }
                    )
                }
            }
        }

        if (message.reactions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
            ) {
                message.reactions.forEach { emoji ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.clickable { onToggleReaction(emoji) }
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioOrStaticStickerBubble(
    message: ChatMessage,
    isAudio: Boolean,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit
) {
    val sticker = remember(message.stickerId) {
        StickerCatalog.findById(message.stickerId) ?: StickerCatalog.staticStickers.first()
    }
    val pulseScale = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "audio_sticker")
        val s by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(240), RepeatMode.Reverse),
            label = "scale"
        )
        s
    } else 1f

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.BottomEnd,
            modifier = Modifier
                .scale(pulseScale)
                .clickable { if (isAudio) onTogglePlay() }
        ) {
            StickerArtwork(
                sticker = sticker,
                modifier = Modifier.size(136.dp)
            )
            if (isAudio) {
                Surface(
                    color = if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    shadowElevation = 4.dp,
                    modifier = Modifier.padding(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.VolumeUp,
                            contentDescription = "Tocar figurinha com áudio",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isPlaying) "Tocando" else "${(message.durationMs / 1000.0).coerceAtLeast(1.0).toInt()}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceNoteBubble(
    message: ChatMessage,
    isPlaying: Boolean,
    onPlay: (Float) -> Unit
) {
    var speed by remember { mutableFloatStateOf(1.0f) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        IconButton(
            onClick = { onPlay(speed) },
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Reproduzir voz",
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            LinearProgressIndicator(
                progress = { if (isPlaying) 0.65f else 0.15f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Áudio • ${(message.durationMs / 1000).coerceAtLeast(1)}s",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(6.dp))
        Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50),
            modifier = Modifier.clickable {
                speed = when (speed) {
                    1.0f -> 1.5f
                    1.5f -> 2.0f
                    else -> 1.0f
                }
            }
        ) {
            Text(
                text = "${speed}x",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun LargeFileBubble(
    message: ChatMessage,
    transfer: TransferProgress?,
    onTogglePause: () -> Unit,
    onOpen: () -> Unit
) {
    val sizeText = remember(message.fileSizeBytes) {
        FileTransferManager.formatBytes(message.fileSizeBytes)
    }
    val progress by animateFloatAsState(targetValue = transfer?.progress ?: 1f, label = "file_prog")
    val isDone = transfer == null || transfer.completed

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message.fileName ?: "Arquivo",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$sizeText • ${if (isDone) "Enviado em blocos" else "${transfer?.speedMbps ?: 0f} MB/s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!isDone && transfer != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Bloco ${transfer.chunkIndex}/${transfer.totalChunks} (${(progress * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall
                )
                FilledTonalButton(
                    onClick = onTogglePause,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(if (transfer.paused) "Retomar" else "Pausar", style = MaterialTheme.typography.labelSmall)
                }
            }
        } else if (!message.fileUri.isNullOrBlank()) {
            FilledTonalButton(
                onClick = onOpen,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Abrir Arquivo")
            }
        }
    }
}

@Composable
private fun PollBubble(
    message: ChatMessage,
    onVote: (Int) -> Unit
) {
    val options = message.pollOptions ?: emptyList()
    val counts = message.pollCounts ?: List(options.size) { 0L }
    val totalVotes = counts.sum().coerceAtLeast(1L)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (message.pollAllowMultiple) "ENQUETE • MÚLTIPLA" else "ENQUETE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = message.pollQuestion ?: message.text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        options.forEachIndexed { idx, opt ->
            val votes = counts.getOrElse(idx) { 0L }
            val ratio = (votes.toFloat() / totalVotes.toFloat()).coerceIn(0f, 1f)
            val isSelected = message.pollSelectedIndex.toInt() == idx
            Surface(
                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onVote(idx) }
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (isSelected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                            }
                            Text(opt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                        Text(
                            text = "${(ratio * 100).toInt()}% ($votes)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }
        Text(
            text = "${counts.sum()} votos totais • Toque para votar",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EventBubble(
    message: ChatMessage,
    onRsvp: (EventRsvpStatus) -> Unit
) {
    val currentRsvp = EventRsvpStatus.fromRaw(message.eventRsvpStatus)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = message.eventDateTimeText ?: "Em breve",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = message.eventTitle ?: "Evento",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (!message.eventLocation.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(4.dp))
                Text(message.eventLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (message.text.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(message.text, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${message.eventGoingCount} confirmados",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            val btnMods = Modifier.weight(1f)
            RsvpChip("Vou ✅", currentRsvp == EventRsvpStatus.GOING, btnMods) { onRsvp(EventRsvpStatus.GOING) }
            RsvpChip("Talvez", currentRsvp == EventRsvpStatus.MAYBE, btnMods) { onRsvp(EventRsvpStatus.MAYBE) }
            RsvpChip("Não", currentRsvp == EventRsvpStatus.DECLINED, btnMods) { onRsvp(EventRsvpStatus.DECLINED) }
        }
    }
}

@Composable
private fun RsvpChip(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.height(34.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
