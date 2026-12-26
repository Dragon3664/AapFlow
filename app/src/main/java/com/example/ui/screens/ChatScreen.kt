package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.ChatType
import com.example.ui.components.CreateEventSheet
import com.example.ui.components.CreatePollSheet
import com.example.ui.components.MessageBubbleItem
import com.example.ui.components.ScheduleMessageSheet
import com.example.ui.components.StickerAndEmojiTray
import com.example.viewmodel.ZapFlowViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ZapFlowViewModel,
    chatId: String,
    isPublicRoom: Boolean,
    onBack: () -> Unit,
    onOpenGroupInfo: (String) -> Unit,
    onStartCall: (callId: String, chatId: String, peerName: String, callType: CallType, isPublic: Boolean) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(chatId, isPublicRoom) {
        viewModel.selectChat(chatId, isPublicRoom)
    }

    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val playingId by viewModel.audioEngine.playingId.collectAsStateWithLifecycle()
    val isRecording by viewModel.audioEngine.isRecording.collectAsStateWithLifecycle()
    val recordingSeconds by viewModel.audioEngine.recordingSeconds.collectAsStateWithLifecycle()
    val transferProgress by viewModel.transferProgress.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()

    val currentChat = (chatsState as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
    val currentPublicRoom = (publicRoomsState as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
    val chatTitle = currentPublicRoom?.title ?: currentChat?.title ?: "Conversa ZapFlow"
    val chatEmoji = currentPublicRoom?.avatarEmoji ?: currentChat?.avatarEmoji ?: "💬"
    val memberCount = currentPublicRoom?.memberCount ?: currentChat?.memberCount ?: 2L
    val topics = (currentPublicRoom?.topics ?: currentChat?.topics ?: listOf("Geral")).ifEmpty { listOf("Geral") }
    val isGroupLike = isPublicRoom || (currentChat?.chatType in listOf(ChatType.GROUP.name, ChatType.SUPERGROUP.name, ChatType.CHANNEL.name))

    var selectedTopic by remember(topics) { mutableStateOf(topics.first()) }
    var inputText by remember { mutableStateOf("") }
    var showTray by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showPollSheet by remember { mutableStateOf(false) }
    var showEventSheet by remember { mutableStateOf(false) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    var replyToMessage by remember { mutableStateOf<ChatMessage?>(null) }

    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionError, actionBanner) {
        val msg = actionError ?: actionBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearNotices()
        }
    }

    // SAF Large File Picker (up to 2GB-4GB+, zero storage permissions needed!)
    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.sendPickedFile(chatId, isPublicRoom, selectedTopic, uri, isImage = false)
        }
    }

    // Android Photo Picker (zero permission!)
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.sendPickedFile(chatId, isPublicRoom, selectedTopic, uri, isImage = true)
        }
    }

    val voiceMicLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.audioEngine.startRecording(maxSeconds = 60)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            if (!isPublicRoom && isGroupLike) onOpenGroupInfo(chatId)
                        }
                    ) {
                        Text(chatEmoji, fontSize = 24.sp)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(chatTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (isGroupLike) "$memberCount membros • HD" else "Online • Criptografia ativa",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.startHdCall(chatId, chatTitle, CallType.VOICE_HD) { callId ->
                                onStartCall(callId, chatId, chatTitle, CallType.VOICE_HD, isPublicRoom)
                            }
                        },
                        modifier = Modifier.testTag("chat_voice_call_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Chamada de Voz HD")
                    }
                    IconButton(
                        onClick = {
                            viewModel.startHdCall(chatId, chatTitle, CallType.VIDEO_HD) { callId ->
                                onStartCall(callId, chatId, chatTitle, CallType.VIDEO_HD, isPublicRoom)
                            }
                        },
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Chamada de Vídeo HD")
                    }
                    if (!isPublicRoom) {
                        Box {
                            IconButton(onClick = { showOverflow = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Opções")
                            }
                            DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
                                if (isGroupLike) {
                                    DropdownMenuItem(
                                        text = { Text("Gerenciar Supergrupo (1.000+)") },
                                        leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                                        onClick = { showOverflow = false; onOpenGroupInfo(chatId) }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(if (currentChat?.pinned == true) "Desafixar conversa" else "Fixar conversa") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                    onClick = {
                                        showOverflow = false
                                        viewModel.updateChatSettings(chatId, pinned = !(currentChat?.pinned ?: false))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (currentChat?.locked == true) "Destrancar conversa" else "Trancar com PIN") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    onClick = {
                                        showOverflow = false
                                        viewModel.updateChatSettings(chatId, locked = !(currentChat?.locked ?: false))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if ((currentChat?.ephemeralSeconds ?: 0L) > 0L) "Desativar msgs efêmeras" else "Mensagens efêmeras (24h)") },
                                    leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
                                    onClick = {
                                        showOverflow = false
                                        val next = if ((currentChat?.ephemeralSeconds ?: 0L) > 0L) 0L else 86400L
                                        viewModel.updateChatSettings(chatId, ephemeralSeconds = next)
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Supergroup Topic Tabs
            if (topics.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(topics) { topic ->
                        FilterChip(
                            selected = selectedTopic == topic,
                            onClick = { selectedTopic = topic },
                            label = { Text("#$topic") }
                        )
                    }
                }
            }

            // Messages Stream
            val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
            val topicMessages = remember(messages, selectedTopic, topics) {
                if (topics.size <= 1) messages else messages.filter { it.topic == selectedTopic }
            }
            val pinnedMsg = remember(topicMessages) { topicMessages.lastOrNull { it.pinned } }

            if (pinnedMsg != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Fixada: ${pinnedMsg.text.ifBlank { pinnedMsg.messageType }}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (messagesState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    is UiState.Error -> {
                        Text(
                            text = (messagesState as UiState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.Center).padding(16.dp)
                        )
                    }
                    is UiState.Success -> {
                        if (topicMessages.isEmpty()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize().padding(24.dp)
                            ) {
                                Text(chatEmoji, fontSize = 48.sp)
                                Spacer(Modifier.height(8.dp))
                                Text("Comece a conversa em #$selectedTopic", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Envie figurinhas com áudio, arquivos de até 2 GB+, enquetes, eventos ou inicie uma chamada HD.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = false, onClick = { showTray = true }, label = { Text("🔊 Figurinhas") })
                                    FilterChip(selected = false, onClick = { showPollSheet = true }, label = { Text("📊 Enquete") })
                                    FilterChip(selected = false, onClick = { showEventSheet = true }, label = { Text("📅 Evento") })
                                }
                            }
                        } else {
                            LaunchedEffect(topicMessages.size) {
                                if (topicMessages.isNotEmpty()) {
                                    listState.animateScrollToItem(topicMessages.lastIndex)
                                }
                            }
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(vertical = 8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(topicMessages, key = { it.id }) { msg ->
                                    MessageBubbleItem(
                                        message = msg,
                                        isMine = msg.senderId == viewModel.currentUserId,
                                        playingId = playingId,
                                        transferProgress = transferProgress[msg.id],
                                        onPlayAudio = { key, preset, b64, spd ->
                                            viewModel.audioEngine.playAudioStickerOrClip(key, preset, b64, spd)
                                        },
                                        onStopAudio = { viewModel.audioEngine.stopPlayback() },
                                        onVotePoll = { idx -> viewModel.votePoll(chatId, isPublicRoom, msg, idx) },
                                        onRsvpEvent = { rsvp -> viewModel.respondToEvent(chatId, isPublicRoom, msg, rsvp) },
                                        onToggleReaction = { emoji -> viewModel.toggleReaction(chatId, isPublicRoom, msg, emoji) },
                                        onReply = { replyToMessage = msg },
                                        onPin = { viewModel.togglePinMessage(chatId, isPublicRoom, msg) },
                                        onSpeakText = { txt -> viewModel.audioEngine.speakText(txt) },
                                        onToggleFilePause = { id -> viewModel.fileTransferManager.togglePause(id) },
                                        onOpenFile = { uri, mime -> viewModel.fileTransferManager.openFile(uri, mime) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reply Quote Banner
            if (replyToMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Respondendo a ${replyToMessage!!.senderName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(
                                replyToMessage!!.text.ifBlank { replyToMessage!!.messageType },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { replyToMessage = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar resposta")
                        }
                    }
                }
            }

            // Composer Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = { showTray = !showTray },
                        modifier = Modifier.testTag("toggle_sticker_tray_button")
                    ) {
                        Icon(
                            imageVector = if (showTray) Icons.Rounded.GraphicEq else Icons.Rounded.EmojiEmotions,
                            contentDescription = "Emojis e Figurinhas com Áudio",
                            tint = if (showTray) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                if (isRecording) "Gravando voz... ${recordingSeconds}s" else "Mensagem...",
                                maxLines = 1
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).testTag("chat_message_input")
                    )

                    IconButton(
                        onClick = { showAttachSheet = true },
                        modifier = Modifier.testTag("attach_button")
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "Anexar arquivo, enquete ou evento")
                    }

                    if (inputText.isNotBlank()) {
                        IconButton(
                            onClick = {
                                viewModel.sendTextMessage(
                                    chatId = chatId,
                                    isPublicRoom = isPublicRoom,
                                    text = inputText,
                                    topic = selectedTopic,
                                    replyTo = replyToMessage,
                                    ephemeralSeconds = currentChat?.ephemeralSeconds ?: 0L
                                )
                                inputText = ""
                                replyToMessage = null
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("send_message_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Enviar",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                if (isRecording) {
                                    val clip = viewModel.audioEngine.stopRecordingAndEncode()
                                    if (clip != null) {
                                        viewModel.sendVoiceNote(chatId, isPublicRoom, selectedTopic, clip.base64, clip.durationMs)
                                    }
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.audioEngine.startRecording(maxSeconds = 60)
                                    } else {
                                        voiceMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                                .testTag("voice_record_button")
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = "Gravar áudio",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            if (showTray) {
                StickerAndEmojiTray(
                    audioEngine = viewModel.audioEngine,
                    playingId = playingId,
                    isRecording = isRecording,
                    recordingSeconds = recordingSeconds,
                    onEmojiSelected = { emoji -> inputText += emoji },
                    onStickerSelected = { sticker, customAudio, duration ->
                        viewModel.sendSticker(chatId, isPublicRoom, sticker, selectedTopic, customAudio, duration)
                    }
                )
            }
        }
    }

    if (showAttachSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text("Enviar no Chat", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    AttachTile(Icons.Rounded.UploadFile, "Arquivo 2GB+", MaterialTheme.colorScheme.secondary, Modifier.weight(1f)) {
                        showAttachSheet = false
                        filePickerLauncher.launch(arrayOf("*/*"))
                    }
                    AttachTile(Icons.Rounded.PhotoLibrary, "Foto / Vídeo", MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                        showAttachSheet = false
                        mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    }
                    AttachTile(Icons.Rounded.Poll, "Enquete", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f)) {
                        showAttachSheet = false
                        showPollSheet = true
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    AttachTile(Icons.Rounded.Event, "Evento", MaterialTheme.colorScheme.secondary, Modifier.weight(1f)) {
                        showAttachSheet = false
                        showEventSheet = true
                    }
                    AttachTile(Icons.Rounded.ScheduleSend, "Agendar / 1x", MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                        showAttachSheet = false
                        showScheduleSheet = true
                    }
                    AttachTile(Icons.Rounded.GraphicEq, "Pacote 1,8 GB", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f)) {
                        showAttachSheet = false
                        viewModel.sendSimulatedLargeArchive(
                            chatId = chatId,
                            isPublicRoom = isPublicRoom,
                            topic = selectedTopic,
                            fileName = "pacote_midia_4k_hd.zip",
                            sizeBytes = 1_932_735_283L // 1.80 GB
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showPollSheet) {
        CreatePollSheet(
            onDismiss = { showPollSheet = false },
            onCreatePoll = { q, opts, multi ->
                viewModel.sendPoll(chatId, isPublicRoom, selectedTopic, q, opts, multi)
            }
        )
    }

    if (showEventSheet) {
        CreateEventSheet(
            onDismiss = { showEventSheet = false },
            onCreateEvent = { title, dt, loc, desc ->
                viewModel.sendEvent(chatId, isPublicRoom, selectedTopic, title, dt, loc, desc)
            }
        )
    }

    if (showScheduleSheet) {
        ScheduleMessageSheet(
            initialText = inputText,
            onDismiss = { showScheduleSheet = false },
            onSchedule = { msg, mins, viewOnce ->
                viewModel.sendTextMessage(
                    chatId = chatId,
                    isPublicRoom = isPublicRoom,
                    text = msg,
                    topic = selectedTopic,
                    replyTo = replyToMessage,
                    viewOnce = viewOnce,
                    delayMinutes = mins
                )
                inputText = ""
            }
        )
    }
}

@Composable
private fun AttachTile(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
