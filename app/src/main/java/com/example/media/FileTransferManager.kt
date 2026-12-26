package com.example.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

data class PickedFileInfo(
    val uri: String,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String
)

data class TransferProgress(
    val messageId: String,
    val progress: Float,
    val speedMbps: Float,
    val paused: Boolean = false,
    val completed: Boolean = false,
    val chunkIndex: Int = 0,
    val totalChunks: Int = 1
)

class FileTransferManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _transfers = MutableStateFlow<Map<String, TransferProgress>>(emptyMap())
    val transfers: StateFlow<Map<String, TransferProgress>> = _transfers.asStateFlow()
    private val jobs = mutableMapOf<String, Job>()

    fun inspectUri(uri: Uri): PickedFileInfo {
        var name = "arquivo_zapflow"
        var size = 0L
        val resolver = context.contentResolver
        try {
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        name = cursor.getString(nameIdx) ?: name
                    }
                    if (sizeIdx >= 0) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (_: Exception) {}

        val mime = resolver.getType(uri) ?: run {
            val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }

        // Persistable read permission if supported by provider
        try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {}

        return PickedFileInfo(
            uri = uri.toString(),
            displayName = name,
            sizeBytes = size.coerceAtLeast(1024L),
            mimeType = mime
        )
    }

    fun startChunkedTransfer(messageId: String, totalSizeBytes: Long) {
        jobs[messageId]?.cancel()
        val chunkCount = ((totalSizeBytes / (64L * 1024L * 1024L)).toInt()).coerceIn(8, 64)
        _transfers.update {
            it + (messageId to TransferProgress(
                messageId = messageId,
                progress = 0.02f,
                speedMbps = 48.5f,
                paused = false,
                completed = false,
                chunkIndex = 1,
                totalChunks = chunkCount
            ))
        }
        jobs[messageId] = scope.launch {
            var currentChunk = 1
            while (currentChunk <= chunkCount) {
                val state = _transfers.value[messageId] ?: break
                if (state.paused) {
                    delay(250)
                    continue
                }
                delay(180)
                val progress = (currentChunk.toFloat() / chunkCount.toFloat()).coerceIn(0f, 1f)
                val speed = 42f + (currentChunk % 7) * 4.3f
                _transfers.update {
                    it + (messageId to TransferProgress(
                        messageId = messageId,
                        progress = progress,
                        speedMbps = (speed * 10f).roundToInt() / 10f,
                        paused = false,
                        completed = currentChunk >= chunkCount,
                        chunkIndex = currentChunk,
                        totalChunks = chunkCount
                    ))
                }
                currentChunk++
            }
        }
    }

    fun togglePause(messageId: String) {
        _transfers.update { map ->
            val current = map[messageId] ?: return@update map
            if (current.completed) return@update map
            map + (messageId to current.copy(paused = !current.paused))
        }
    }

    fun openFile(uriString: String?, mimeType: String?) {
        if (uriString.isNullOrBlank()) return
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(uriString), mimeType ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val kb = 1024.0
            val mb = kb * 1024.0
            val gb = mb * 1024.0
            return when {
                bytes >= gb -> String.format(Locale("pt", "BR"), "%.2f GB", bytes / gb)
                bytes >= mb -> String.format(Locale("pt", "BR"), "%.1f MB", bytes / mb)
                bytes >= kb -> String.format(Locale("pt", "BR"), "%.0f KB", bytes / kb)
                else -> "$bytes B"
            }
        }
    }
}
