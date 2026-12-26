package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.media.AudioEngine
import com.example.model.EmojiCatalog
import com.example.model.StickerCatalog
import com.example.model.StickerItem

@Composable
fun StickerAndEmojiTray(
    audioEngine: AudioEngine,
    playingId: String?,
    isRecording: Boolean,
    recordingSeconds: Int,
    onEmojiSelected: (String) -> Unit,
    onStickerSelected: (StickerItem, String?, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedEmojiCategory by remember { mutableIntStateOf(0) }
    var selectedCustomSticker by remember { mutableStateOf(StickerCatalog.staticStickers.first()) }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micNotice = null
            audioEngine.startRecording(maxSeconds = 5)
        } else {
            micNotice = "Permita o acesso ao microfone para gravar figurinhas com áudio."
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().height(340.dp)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Emojis", maxLines = 1) },
                    modifier = Modifier.testTag("tray_tab_emojis")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Figurinhas", maxLines = 1) },
                    modifier = Modifier.testTag("tray_tab_stickers")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Com Áudio 🔊", maxLines = 1) },
                    modifier = Modifier.testTag("tray_tab_audio_stickers")
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(EmojiCatalog.categories.indices.toList()) { idx ->
                            FilterChip(
                                selected = selectedEmojiCategory == idx,
                                onClick = { selectedEmojiCategory = idx },
                                label = { Text(EmojiCatalog.categories[idx].first) }
                            )
                        }
                    }
                    val emojis = EmojiCatalog.categories[selectedEmojiCategory].second
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 52.dp),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(emojis) { emoji ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onEmojiSelected(emoji) }
                            ) {
                                Text(text = emoji, fontSize = 26.sp)
                            }
                        }
                    }
                }

                1 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 96.dp),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(StickerCatalog.staticStickers, key = { it.id }) { sticker ->
                            StickerTile(
                                sticker = sticker,
                                isAudio = false,
                                isPlaying = false,
                                onPreview = null,
                                onSend = { onStickerSelected(sticker, null, 0L) }
                            )
                        }
                    }
                }

                2 -> {
                    Column(modifier = Modifier.weight(1f)) {
                        // Custom Voice Audio-Sticker Studio Strip
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StickerArtwork(
                                    sticker = selectedCustomSticker,
                                    modifier = Modifier.size(42.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isRecording) "Gravando áudio... ${recordingSeconds}s / 5s" else "Criar Figurinha c/ Sua Voz",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = micNotice ?: "Toque no microfone para gravar até 5s no sticker",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (isRecording) {
                                            val clip = audioEngine.stopRecordingAndEncode()
                                            if (clip != null) {
                                                onStickerSelected(selectedCustomSticker, clip.base64, clip.durationMs)
                                            }
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                audioEngine.startRecording(maxSeconds = 5)
                                            } else {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("record_audio_sticker_button")
                                ) {
                                    Icon(
                                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = "Gravar áudio na figurinha",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isRecording) "Enviar" else "Gravar")
                                }
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 104.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(StickerCatalog.audioStickers, key = { it.id }) { sticker ->
                                val isPlaying = playingId == "preview_${sticker.id}"
                                StickerTile(
                                    sticker = sticker,
                                    isAudio = true,
                                    isPlaying = isPlaying,
                                    onPreview = {
                                        selectedCustomSticker = sticker
                                        audioEngine.playAudioStickerOrClip(
                                            playbackKey = "preview_${sticker.id}",
                                            presetId = sticker.defaultAudioPresetId,
                                            audioBase64 = null
                                        )
                                    },
                                    onSend = {
                                        onStickerSelected(sticker, null, sticker.durationMs)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerTile(
    sticker: StickerItem,
    isAudio: Boolean,
    isPlaying: Boolean,
    onPreview: (() -> Unit)?,
    onSend: () -> Unit
) {
    val pulse = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "sticker_pulse")
        val s by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(tween(260), RepeatMode.Reverse),
            label = "scale"
        )
        s
    } else 1f

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .scale(pulse)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onSend() }
            .testTag("sticker_tile_${sticker.id}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(8.dp)
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                StickerArtwork(sticker = sticker, modifier = Modifier.size(64.dp))
                if (isAudio && onPreview != null) {
                    IconButton(
                        onClick = onPreview,
                        modifier = Modifier
                            .size(28.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.VolumeUp,
                            contentDescription = "Ouvir figurinha",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = sticker.label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (isAudio) {
                Text(
                    text = sticker.audioTitle ?: "Som HD",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StickerArtwork(sticker: StickerItem, modifier: Modifier = Modifier) {
    if (sticker.drawableRes != null) {
        Image(
            painter = painterResource(id = sticker.drawableRes),
            contentDescription = sticker.label,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(16.dp))
        )
    } else {
        val bg = Color(sticker.accentHex).copy(alpha = 0.16f)
        val border = Color(sticker.accentHex).copy(alpha = 0.5f)
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(bg)
                .border(1.5.dp, border, RoundedCornerShape(16.dp))
        ) {
            Text(text = sticker.emojiArt.ifBlank { "⚡" }, fontSize = 34.sp)
        }
    }
}
