package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.data.LocalPrefsRepository
import com.example.data.ZapFlowRepository
import com.example.media.AudioEngine
import com.example.media.FileTransferManager
import com.example.model.CallType
import com.example.ui.screens.CallScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.GroupInfoScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.ZapFlowTheme
import com.example.viewmodel.ZapFlowViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        ZapFlowTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedZapFlowApp(currentUserId = uid)
        }
    }
}

@Composable
private fun AuthenticatedZapFlowApp(currentUserId: String) {
    val zapViewModel: ZapFlowViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ZapFlowViewModel(
                    repository = ZapFlowRepository(db),
                    prefsRepository = LocalPrefsRepository(app),
                    audioEngine = AudioEngine(app),
                    fileTransferManager = FileTransferManager(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val settings by zapViewModel.localSettings.collectAsStateWithLifecycle()
    val useDark = settings.darkThemeOverride ?: isSystemInDarkTheme()
    val navController = rememberNavController()

    ZapFlowTheme(darkTheme = useDark) {
        NavHost(navController = navController, startDestination = "home") {
            composable("home") {
                HomeScreen(
                    viewModel = zapViewModel,
                    onOpenChat = { chatId, isPublic ->
                        navController.navigate("chat/${Uri.encode(chatId)}/$isPublic")
                    },
                    onStartCall = { callId, chatId, peerName, callType, isPublic ->
                        navController.navigate(
                            "call/${Uri.encode(callId)}/${Uri.encode(chatId)}/${Uri.encode(peerName)}/${callType.name}/$isPublic"
                        )
                    }
                )
            }

            composable(
                route = "chat/{chatId}/{isPublic}",
                arguments = listOf(
                    navArgument("chatId") { type = NavType.StringType },
                    navArgument("isPublic") { type = NavType.BoolType }
                )
            ) { backStackEntry ->
                val chatId = backStackEntry.arguments?.getString("chatId").orEmpty()
                val isPublic = backStackEntry.arguments?.getBoolean("isPublic") ?: false
                ChatScreen(
                    viewModel = zapViewModel,
                    chatId = chatId,
                    isPublicRoom = isPublic,
                    onBack = { navController.popBackStack() },
                    onOpenGroupInfo = { id ->
                        navController.navigate("group_info/${Uri.encode(id)}")
                    },
                    onStartCall = { callId, cId, peerName, callType, pub ->
                        navController.navigate(
                            "call/${Uri.encode(callId)}/${Uri.encode(cId)}/${Uri.encode(peerName)}/${callType.name}/$pub"
                        )
                    }
                )
            }

            composable(
                route = "group_info/{chatId}",
                arguments = listOf(navArgument("chatId") { type = NavType.StringType })
            ) { backStackEntry ->
                val chatId = backStackEntry.arguments?.getString("chatId").orEmpty()
                GroupInfoScreen(
                    viewModel = zapViewModel,
                    chatId = chatId,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "call/{callId}/{chatId}/{peerName}/{callType}/{isPublic}",
                arguments = listOf(
                    navArgument("callId") { type = NavType.StringType },
                    navArgument("chatId") { type = NavType.StringType },
                    navArgument("peerName") { type = NavType.StringType },
                    navArgument("callType") { type = NavType.StringType },
                    navArgument("isPublic") { type = NavType.BoolType }
                )
            ) { backStackEntry ->
                val callId = backStackEntry.arguments?.getString("callId").orEmpty()
                val chatId = backStackEntry.arguments?.getString("chatId").orEmpty()
                val peerName = backStackEntry.arguments?.getString("peerName").orEmpty()
                val callType = CallType.fromRaw(backStackEntry.arguments?.getString("callType"))
                val isPublic = backStackEntry.arguments?.getBoolean("isPublic") ?: false
                CallScreen(
                    viewModel = zapViewModel,
                    callId = callId,
                    chatId = chatId,
                    peerName = peerName,
                    callType = callType,
                    isPublicRoom = isPublic,
                    onHangUp = { navController.popBackStack() }
                )
            }
        }
    }
}
