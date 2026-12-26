package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.auth.signOut
import com.example.data.UiState
import com.example.model.CallRecord
import com.example.model.CallType
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.PublicRoom
import com.example.model.StatusStory
import com.example.model.StickerCatalog
import com.example.model.ZapAccount
import com.example.ui.components.AccountSwitcherSheet
import com.example.ui.components.CreateChatOrSupergroupSheet
import com.example.ui.components.StickerArtwork
import com.example.viewmodel.ZapFlowViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: ZapFlowViewModel,
    onOpenChat: (chatId: String, isPublicRoom: Boolean) -> Unit,
    onStartCall: (callId: String, chatId: String, peerName: String, callType: CallType, isPublic: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val callsState by viewModel.callsState.collectAsStateWithLifecycle()
    val statusesState by viewModel.statusesState.collectAsStateWithLifecycle()
    val zapAccountsState by viewModel.zapAccountsState.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val settings by viewModel.localSettings.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()

    val accounts = (zapAccountsState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var chatFilter by remember { mutableStateOf("ALL") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var createDefaultType by remember { mutableStateOf(ChatType.SUPERGROUP) }
    var showStatusComposer by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var lockedChatPrompt by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var viewingStatus by remember { mutableStateOf<StatusStory?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionError, actionBanner) {
        val msg = actionError ?: actionBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearNotices()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "ZapFlow",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showAccountSheet = true }
                                    .testTag("account_switcher_pill")
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = activeAccount?.avatarEmoji ?: "⚡",
                                            fontSize = 14.sp
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = activeAccount?.displayName?.take(12) ?: "Contas",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (accounts.size > 1) {
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "(${accounts.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Trocar ou criar conta Zap",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                createDefaultType = ChatType.SUPERGROUP
                                showCreateSheet = true
                            },
                            modifier = Modifier.testTag("top_create_supergroup_button")
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = "Criar Supergrupo 1000+")
                        }
                        IconButton(
                            onClick = { showStatusComposer = true },
                            modifier = Modifier.testTag("top_status_button")
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = "Novo Status")
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Rounded.Chat, contentDescription = "Conversas") },
                            label = { Text("Conversas", maxLines = 1) },
                            modifier = Modifier.testTag("nav_chats")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Rounded.Update, contentDescription = "Atualizações") },
                            label = { Text("Status", maxLines = 1) },
                            modifier = Modifier.testTag("nav_updates")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Rounded.Call, contentDescription = "Chamadas") },
                            label = { Text("Chamadas", maxLines = 1) },
                            modifier = Modifier.testTag("nav_calls")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "Inovações") },
                            label = { Text("Inovações", maxLines = 1) },
                            modifier = Modifier.testTag("nav_innovations")
                        )
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab == 0 || selectedTab == 1) {
                    FloatingActionButton(
                        onClick = {
                            if (selectedTab == 1) showStatusComposer = true
                            else {
                                createDefaultType = ChatType.DIRECT
                                showCreateSheet = true
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("home_fab")
                    ) {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Rounded.PhotoCamera else Icons.Rounded.Add,
                            contentDescription = "Nova conversa ou status"
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Rounded.Chat, contentDescription = "Conversas") },
                            label = { Text("Conversas") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Rounded.Update, contentDescription = "Status") },
                            label = { Text("Status") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Rounded.Call, contentDescription = "Chamadas") },
                            label = { Text("Chamadas") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "Inovações") },
                            label = { Text("Inovações") }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> ChatsTab(
                            chatsState = chatsState,
                            publicRoomsState = publicRoomsState,
                            statusesState = statusesState,
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            chatFilter = chatFilter,
                            onFilterChange = { chatFilter = it },
                            onOpenChat = { id, isPublic, isLocked ->
                                if (isLocked) lockedChatPrompt = id to isPublic
                                else onOpenChat(id, isPublic)
                            },
                            onCreateSupergroup = {
                                createDefaultType = ChatType.SUPERGROUP
                                showCreateSheet = true
                            },
                            onAddStatus = { showStatusComposer = true },
                            onViewStatus = { viewingStatus = it }
                        )

                        1 -> UpdatesTab(
                            statusesState = statusesState,
                            publicRoomsState = publicRoomsState,
                            onAddStatus = { showStatusComposer = true },
                            onViewStatus = { viewingStatus = it },
                            onOpenPublicRoom = { roomId -> onOpenChat(roomId, true) },
                            onCreatePublicSupergroup = {
                                createDefaultType = ChatType.SUPERGROUP
                                showCreateSheet = true
                            }
                        )

                        2 -> CallsTab(
                            callsState = callsState,
                            chatsState = chatsState,
                            onStartQuickCall = { chatId, peerName, callType ->
                                viewModel.startHdCall(chatId, peerName, callType) { callId ->
                                    onStartCall(callId, chatId, peerName, callType, false)
                                }
                            }
                        )

                        3 -> InnovationsTab(
                            viewModel = viewModel,
                            profileName = profile?.displayName ?: "Você",
                            accounts = accounts,
                            activeAccount = activeAccount,
                            onOpenAccountSheet = { showAccountSheet = true },
                            maxFileLimitMb = settings.maxFileLimitMb,
                            darkModeOverride = settings.darkThemeOverride,
                            onSignOut = {
                                signOut(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateChatOrSupergroupSheet(
            defaultType = createDefaultType,
            onDismiss = { showCreateSheet = false },
            onCreate = { title, type, emoji, colorHex, desc, members, maxMembers, slow, topics, pub ->
                viewModel.createChatOrSupergroup(
                    title = title,
                    chatType = type,
                    avatarEmoji = emoji,
                    avatarColorHex = colorHex,
                    description = desc,
                    memberCount = members,
                    maxMembers = maxMembers,
                    slowModeSeconds = slow,
                    topics = topics,
                    publishPublic = pub,
                    onCreated = { createdId, isPublic ->
                        onOpenChat(createdId, isPublic)
                    }
                )
            }
        )
    }

    if (showStatusComposer) {
        CreateStatusDialog(
            onDismiss = { showStatusComposer = false },
            onPost = { caption, bgHex, mediaUri ->
                viewModel.postStatus(caption, bgHex, mediaUri)
                showStatusComposer = false
            }
        )
    }

    if (lockedChatPrompt != null) {
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { lockedChatPrompt = null },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = { Text("Conversa Trancada") },
            text = {
                Column {
                    Text("Digite o PIN de 4 dígitos (padrão: 0000).")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4) pinInput = it; pinError = false },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = pinError,
                        label = { Text("PIN") },
                        singleLine = true
                    )
                    if (pinError) {
                        Text("PIN incorreto", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput == settings.lockPin) {
                        val target = lockedChatPrompt!!
                        lockedChatPrompt = null
                        onOpenChat(target.first, target.second)
                    } else {
                        pinError = true
                    }
                }) { Text("Desbloquear") }
            },
            dismissButton = {
                TextButton(onClick = { lockedChatPrompt = null }) { Text("Cancelar") }
            }
        )
    }

    if (viewingStatus != null) {
        val status = viewingStatus!!
        AlertDialog(
            onDismissRequest = { viewingStatus = null },
            title = { Text("${status.authorName} • Status 24h") },
            text = {
                Column {
                    if (!status.mediaUri.isNullOrBlank()) {
                        AsyncImage(
                            model = status.mediaUri,
                            contentDescription = status.caption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Surface(
                        color = runCatching { Color(android.graphics.Color.parseColor(status.bgColorHex)) }
                            .getOrDefault(MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = status.caption,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingStatus = null }) { Text("Fechar") }
            }
        )
    }

    if (showAccountSheet) {
        AccountSwitcherSheet(
            accounts = accounts,
            activeAccountId = activeAccount?.id ?: "acc_principal",
            onDismiss = { showAccountSheet = false },
            onSwitchAccount = { accId -> viewModel.switchZapAccount(accId) },
            onCreateAccount = { name, handle, bio, emoji, colorHex ->
                viewModel.createZapAccount(name, handle, bio, emoji, colorHex)
            },
            onDeleteAccount = { accId -> viewModel.deleteZapAccount(accId) }
        )
    }
}

@Composable
private fun ChatsTab(
    chatsState: UiState<List<ChatThread>>,
    publicRoomsState: UiState<List<PublicRoom>>,
    statusesState: UiState<List<StatusStory>>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    chatFilter: String,
    onFilterChange: (String) -> Unit,
    onOpenChat: (id: String, isPublic: Boolean, isLocked: Boolean) -> Unit,
    onCreateSupergroup: () -> Unit,
    onAddStatus: () -> Unit,
    onViewStatus: (StatusStory) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 88.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Buscar conversas, supergrupos 1k+...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("chat_search_input")
            )
        }

        // Status Stories Strip
        item {
            val stories = (statusesState as? UiState.Success)?.data ?: emptyList()
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onAddStatus() }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Meu Status", tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Meu Status", style = MaterialTheme.typography.labelSmall)
                    }
                }
                items(stories, key = { it.id }) { story ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onViewStatus(story) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .border(
                                    2.5.dp,
                                    Brush.linearGradient(listOf(Color(0xFF00E58B), Color(0xFF0EA5E9))),
                                    CircleShape
                                )
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text("⚡", fontSize = 22.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = story.authorName.take(10),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf(
                    "ALL" to "Todas",
                    "SUPERGROUP" to "Supergrupos 1.000+",
                    "PINNED" to "Fixadas",
                    "LOCKED" to "Trancadas"
                )
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = chatFilter == key,
                        onClick = { onFilterChange(key) },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (chatsState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(
                        text = chatsState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            is UiState.Success -> {
                val filtered = chatsState.data.filter { chat ->
                    val matchesQuery = searchQuery.isBlank() || chat.title.contains(searchQuery, ignoreCase = true)
                    val matchesFilter = when (chatFilter) {
                        "SUPERGROUP" -> chat.chatType == ChatType.SUPERGROUP.name || chat.chatType == ChatType.CHANNEL.name
                        "PINNED" -> chat.pinned
                        "LOCKED" -> chat.locked
                        else -> !chat.archived
                    }
                    matchesQuery && matchesFilter
                }

                items(filtered, key = { it.id }) { chat ->
                    ChatRowItem(
                        emoji = chat.avatarEmoji,
                        colorHex = chat.avatarColorHex,
                        title = chat.title,
                        subtitle = chat.lastMessagePreview.ifBlank { chat.description },
                        memberCount = chat.memberCount,
                        isSupergroup = chat.chatType == ChatType.SUPERGROUP.name || chat.chatType == ChatType.CHANNEL.name,
                        isPinned = chat.pinned,
                        isLocked = chat.locked,
                        timeMillis = chat.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                        onClick = { onOpenChat(chat.id, false, chat.locked) }
                    )
                }
            }
        }

        // Public Supergroups Section
        if (publicRoomsState is UiState.Success && publicRoomsState.data.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Supergrupos Públicos (1.000+)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    TextButton(onClick = onCreateSupergroup) {
                        Text("+ Criar 1.000+")
                    }
                }
            }
            val rooms = publicRoomsState.data.filter {
                searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true)
            }
            items(rooms, key = { "pub_${it.id}" }) { room ->
                ChatRowItem(
                    emoji = room.avatarEmoji,
                    colorHex = room.avatarColorHex,
                    title = room.title,
                    subtitle = room.lastMessagePreview.ifBlank { room.description },
                    memberCount = room.memberCount,
                    isSupergroup = true,
                    isPinned = false,
                    isLocked = false,
                    timeMillis = room.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    onClick = { onOpenChat(room.id, true, false) }
                )
            }
        } else {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clickable { onCreateSupergroup() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Crie seu Supergrupo 1.000+", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Tópicos, modo lento, enquetes, eventos, arquivos 2 GB+ e chamadas HD.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRowItem(
    emoji: String,
    colorHex: String,
    title: String,
    subtitle: String,
    memberCount: Long,
    isSupergroup: Boolean,
    isPinned: Boolean,
    isLocked: Boolean,
    timeMillis: Long,
    onClick: () -> Unit
) {
    val avatarColor = remember(colorHex) {
        runCatching { Color(android.graphics.Color.parseColor(colorHex)) }.getOrDefault(Color(0xFF00A86B))
    }
    val timeText = remember(timeMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timeMillis))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(avatarColor.copy(alpha = 0.18f))
                .border(1.5.dp, avatarColor.copy(alpha = 0.5f), CircleShape)
        ) {
            Text(text = emoji, fontSize = 24.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isSupergroup) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${memberCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                if (isLocked) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.Lock, contentDescription = "Trancada", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (isLocked) "Conversa protegida por PIN" else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isPinned) {
                Spacer(Modifier.height(4.dp))
                Icon(Icons.Rounded.PushPin, contentDescription = "Fixada", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun UpdatesTab(
    statusesState: UiState<List<StatusStory>>,
    publicRoomsState: UiState<List<PublicRoom>>,
    onAddStatus: () -> Unit,
    onViewStatus: (StatusStory) -> Unit,
    onOpenPublicRoom: (String) -> Unit,
    onCreatePublicSupergroup: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Status (24h)", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onAddStatus) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Publicar")
                }
            }
        }

        val stories = (statusesState as? UiState.Success)?.data ?: emptyList()
        if (stories.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nenhum status recente. Publique fotos ou avisos rápidos que desaparecem em 24h!",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(stories, key = { it.id }) { story ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onViewStatus(story) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(runCatching { Color(android.graphics.Color.parseColor(story.bgColorHex)) }.getOrDefault(MaterialTheme.colorScheme.primary))
                        ) {
                            Text("⚡", fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(story.authorName, style = MaterialTheme.typography.titleSmall)
                            Text(story.caption, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Canais & Supergrupos 1.000+", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = onCreatePublicSupergroup) {
                    Text("Criar")
                }
            }
        }

        val rooms = (publicRoomsState as? UiState.Success)?.data ?: emptyList()
        items(rooms, key = { it.id }) { room ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().clickable { onOpenPublicRoom(room.id) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(room.avatarEmoji, fontSize = 28.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(room.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${room.memberCount} / ${room.maxMembers} membros • ${room.description}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CallsTab(
    callsState: UiState<List<CallRecord>>,
    chatsState: UiState<List<ChatThread>>,
    onStartQuickCall: (chatId: String, peerName: String, CallType) -> Unit
) {
    val firstChat = (chatsState as? UiState.Success)?.data?.firstOrNull()
    var customPeer by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Chamadas em HD (1080p60 & Opus 48kHz)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customPeer,
                        onValueChange = { customPeer = it },
                        placeholder = { Text("Nome do contato ou grupo...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val targetName = customPeer.ifBlank { firstChat?.title ?: "Equipe ZapFlow" }
                                onStartQuickCall(firstChat?.id ?: "direct_hd", targetName, CallType.VOICE_HD)
                            },
                            modifier = Modifier.weight(1f).testTag("quick_voice_call_button")
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Voz HD")
                        }
                        Button(
                            onClick = {
                                val targetName = customPeer.ifBlank { firstChat?.title ?: "Equipe ZapFlow" }
                                onStartQuickCall(firstChat?.id ?: "direct_hd", targetName, CallType.VIDEO_HD)
                            },
                            modifier = Modifier.weight(1f).testTag("quick_video_call_button")
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Vídeo HD")
                        }
                    }
                }
            }
        }

        item {
            Text("Histórico Recente", style = MaterialTheme.typography.titleMedium)
        }

        when (callsState) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { Text(callsState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                if (callsState.data.isEmpty()) {
                    item {
                        Text(
                            "Nenhuma chamada HD realizada ainda. Inicie uma chamada de Voz ou Vídeo acima!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(callsState.data, key = { it.id }) { call ->
                        val dateText = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                            .format(call.createdAt?.toDate() ?: Date())
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (call.callType == CallType.VIDEO_HD.name) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(call.peerName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${call.qualityLabel} • ${call.durationSeconds}s • $dateText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                    onStartQuickCall(
                                        call.chatId.ifBlank { "direct_hd" },
                                        call.peerName,
                                        CallType.fromRaw(call.callType)
                                    )
                                }) {
                                    Icon(Icons.Rounded.Videocam, contentDescription = "Ligar novamente")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InnovationsTab(
    viewModel: ZapFlowViewModel,
    profileName: String,
    accounts: List<ZapAccount>,
    activeAccount: ZapAccount?,
    onOpenAccountSheet: () -> Unit,
    maxFileLimitMb: Int,
    darkModeOverride: Boolean?,
    onSignOut: () -> Unit
) {
    val playingId by viewModel.audioEngine.playingId.collectAsStateWithLifecycle()
    var pinInput by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Central de Inovações & Ajustes", style = MaterialTheme.typography.titleLarge)
            Text("Google conectado: $profileName", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Unlimited Zap Accounts Manager Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SwitchAccount, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Contas de Zap (Ilimitadas)", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = activeAccount?.let {
                            "Ativa: ${it.avatarEmoji} ${it.displayName} (${it.virtualPhone}) • ${accounts.size} conta(s)"
                        } ?: "${accounts.size} conta(s) configurada(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (accounts.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(accounts, key = { it.id }) { acc ->
                                FilterChip(
                                    selected = acc.id == activeAccount?.id,
                                    onClick = { viewModel.switchZapAccount(acc.id) },
                                    label = { Text("${acc.avatarEmoji} ${acc.displayName}") }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onOpenAccountSheet,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_account_manager_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Criar Nova Conta Zap ou Alternar")
                    }
                }
            }
        }

        // File Limit up to 4GB (exceeding 1.5 GB!)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("Limite de Arquivos Grandes", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Escolha o limite máximo por arquivo enviado no chat (padrão 2,0 GB, acima dos 1,5 GB).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1536 to "1,5 GB", 2048 to "2,0 GB", 4096 to "4,0 GB").forEach { (mb, label) ->
                            FilterChip(
                                selected = maxFileLimitMb == mb,
                                onClick = { viewModel.setMaxFileLimitMb(mb) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Audio Sticker Soundboard Preview
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Estúdio de Figurinhas com Áudio", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(StickerCatalog.audioStickers, key = { it.id }) { st ->
                            val active = playingId == "preview_${st.id}"
                            Surface(
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(104.dp)
                                    .clickable { viewModel.previewAudioSticker(st) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    StickerArtwork(sticker = st, modifier = Modifier.size(56.dp))
                                    Spacer(Modifier.height(4.dp))
                                    Text(st.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = "Tocar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Theme & Chat Lock PIN
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Tema do App", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = darkModeOverride == null, onClick = { viewModel.setDarkMode(null) }, label = { Text("Sistema") })
                        FilterChip(selected = darkModeOverride == false, onClick = { viewModel.setDarkMode(false) }, label = { Text("Claro") })
                        FilterChip(selected = darkModeOverride == true, onClick = { viewModel.setDarkMode(true) }, label = { Text("Escuro") })
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("PIN das Conversas Trancadas", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) pinInput = it },
                            placeholder = { Text("Novo PIN 4 dígitos") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (pinInput.length == 4) {
                                    viewModel.setLockPin(pinInput)
                                    pinInput = ""
                                }
                            },
                            enabled = pinInput.length == 4
                        ) { Text("Salvar") }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text("Sair da Conta Google", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun CreateStatusDialog(
    onDismiss: () -> Unit,
    onPost: (caption: String, bgColorHex: String, mediaUri: Uri?) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var bgHex by remember { mutableStateOf("#00A86B") }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> mediaUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publicar Status (24h)") },
        text = {
            Column {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 300) caption = it },
                    label = { Text("O que está acontecendo?") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("#00A86B" to "Verde", "#0EA5E9" to "Azul", "#8B5CF6" to "Roxo").forEach { (hex, lbl) ->
                        FilterChip(selected = bgHex == hex, onClick = { bgHex = hex }, label = { Text(lbl) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (mediaUri != null) "Foto selecionada ✅" else "Anexar foto (Photo Picker)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPost(caption, bgHex, mediaUri) },
                enabled = caption.isNotBlank() || mediaUri != null
            ) { Text("Publicar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
