package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.CallType
import com.example.viewmodel.ZapFlowViewModel
import kotlinx.coroutines.delay

@Composable
fun CallScreen(
    viewModel: ZapFlowViewModel,
    callId: String,
    chatId: String,
    peerName: String,
    callType: CallType,
    isPublicRoom: Boolean,
    onHangUp: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isVideoMode by remember { mutableStateOf(callType == CallType.VIDEO_HD) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeaker by remember { mutableStateOf(callType == CallType.VIDEO_HD) }
    var durationSeconds by remember { mutableLongStateOf(0L) }
    var floatingEmoji by remember { mutableStateOf<String?>(null) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasCameraPerm = perms[Manifest.permission.CAMERA] ?: hasCameraPerm
        hasMicPerm = perms[Manifest.permission.RECORD_AUDIO] ?: hasMicPerm
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!hasMicPerm) add(Manifest.permission.RECORD_AUDIO)
            if (callType == CallType.VIDEO_HD && !hasCameraPerm) add(Manifest.permission.CAMERA)
        }
        if (needed.isNotEmpty()) {
            permLauncher.launch(needed.toTypedArray())
        }
        viewModel.audioEngine.setSpeakerphone(isSpeaker)
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            durationSeconds += 1
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.audioEngine.setSpeakerphone(false)
        }
    }

    val formattedTime = remember(durationSeconds) {
        val m = durationSeconds / 60
        val s = durationSeconds % 60
        String.format("%02d:%02d", m, s)
    }

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "ring"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF04130E), Color(0xFF0A2A20), Color(0xFF04110C))
                )
            )
    ) {
        // Real CameraX Preview in HD Video Mode
        if (isVideoMode && hasCameraPerm) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        try {
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                        } catch (e: Exception) {
                            Log.w("CallScreen", "CameraX bind error: ${e.message}")
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Overlay HUD
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            // Top HD Quality Pill
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E58B).copy(alpha = 0.5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.HighQuality,
                            contentDescription = null,
                            tint = Color(0xFF00E58B),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isVideoMode) "VÍDEO HD 1080p60 • ÁUDIO OPUS" else "VOZ HD • OPUS 48kHz ESTÉREO",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = peerName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$formattedTime • Conectado em HD",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF6EE7B7)
                )
            }

            // Center Avatar / Audio Ring when voice mode or camera not active
            if (!isVideoMode || !hasCameraPerm) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .scale(if (!isMuted) ringScale else 1f)
                            .clip(CircleShape)
                            .background(Color(0xFF00C875).copy(alpha = 0.18f))
                            .border(2.dp, Color(0xFF00E58B).copy(alpha = 0.5f), CircleShape)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF064E3B))
                    ) {
                        Text(text = peerName.take(1).uppercase(), fontSize = 42.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Floating Emoji Reactions & Controls
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (floatingEmoji != null) {
                    Text(text = floatingEmoji!!, fontSize = 48.sp, modifier = Modifier.padding(bottom = 12.dp))
                }

                // Quick Reaction Strip during HD call
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    listOf("🔥", "❤️", "👏", "😂", "🚀").forEach { emoji ->
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = CircleShape,
                            modifier = Modifier.clickable { floatingEmoji = emoji }
                        ) {
                            Text(emoji, fontSize = 20.sp, modifier = Modifier.padding(10.dp))
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp)
                    ) {
                        CallControlBtn(
                            icon = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            label = if (isMuted) "Mudo" else "Mic",
                            active = isMuted,
                            onClick = { isMuted = !isMuted }
                        )
                        CallControlBtn(
                            icon = if (isVideoMode) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            label = "Vídeo HD",
                            active = isVideoMode,
                            onClick = {
                                if (!hasCameraPerm) {
                                    permLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                                }
                                isVideoMode = !isVideoMode
                            }
                        )
                        if (isVideoMode) {
                            CallControlBtn(
                                icon = Icons.Rounded.Cameraswitch,
                                label = "Virar",
                                active = false,
                                onClick = { useFrontCamera = !useFrontCamera }
                            )
                        }
                        CallControlBtn(
                            icon = Icons.Rounded.VolumeUp,
                            label = "Viva-voz",
                            active = isSpeaker,
                            onClick = {
                                isSpeaker = !isSpeaker
                                viewModel.audioEngine.setSpeakerphone(isSpeaker)
                            }
                        )
                        IconButton(
                            onClick = {
                                viewModel.endHdCall(callId, durationSeconds, chatId, isPublicRoom, callType)
                                onHangUp()
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                                .testTag("hang_up_button")
                        ) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = "Encerrar chamada", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlBtn(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFF00C875) else Color.White.copy(alpha = 0.16f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF002414) else Color.White
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
