package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class AudioEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private var mediaRecorder: MediaRecorder? = null
    private var currentRecordFile: File? = null
    private var recordTimerJob: Job? = null
    private var playbackJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("pt", "BR")
                ttsReady = true
            }
        }
    }

    fun speakText(text: String) {
        if (ttsReady && text.isNotBlank()) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "zap_tts_${System.currentTimeMillis()}")
        }
    }

    fun playAudioStickerOrClip(
        playbackKey: String,
        presetId: String?,
        audioBase64: String?,
        speed: Float = 1.0f
    ) {
        stopPlayback()
        if (!audioBase64.isNullOrBlank()) {
            playBase64Audio(playbackKey, audioBase64, speed)
            return
        }
        val preset = presetId ?: "chill_chime"
        _playingId.value = playbackKey
        playbackJob = scope.launch {
            try {
                playSynthesizedPreset(preset)
            } catch (e: Exception) {
                Log.w("AudioEngine", "Preset playback error: ${e.message}")
            } finally {
                if (_playingId.value == playbackKey) {
                    _playingId.value = null
                }
            }
        }
    }

    private fun playBase64Audio(playbackKey: String, base64: String, speed: Float) {
        _playingId.value = playbackKey
        playbackJob = scope.launch {
            var tempFile: File? = null
            try {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                tempFile = File.createTempFile("zap_play_", ".m4a", context.cacheDir)
                tempFile.writeBytes(bytes)
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(tempFile.absolutePath)
                    prepare()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        playbackParams = playbackParams.setSpeed(speed.coerceIn(0.75f, 2.0f))
                    }
                    start()
                }
                mediaPlayer = player
                while (player.isPlaying) {
                    delay(80)
                }
            } catch (e: Exception) {
                Log.w("AudioEngine", "Base64 audio play error: ${e.message}")
            } finally {
                mediaPlayer?.release()
                mediaPlayer = null
                tempFile?.delete()
                if (_playingId.value == playbackKey) {
                    _playingId.value = null
                }
            }
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        mediaPlayer?.release()
        mediaPlayer = null
        try {
            audioTrack?.stop()
        } catch (_: Exception) {}
        audioTrack?.release()
        audioTrack = null
        _playingId.value = null
    }

    fun startRecording(maxSeconds: Int = 30) {
        if (_isRecording.value) return
        stopPlayback()
        try {
            val outFile = File(context.cacheDir, "zap_rec_${System.currentTimeMillis()}.m4a")
            currentRecordFile = outFile
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(22050)
                setAudioEncodingBitRate(32000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            _isRecording.value = true
            _recordingSeconds.value = 0
            recordTimerJob = scope.launch {
                while (_isRecording.value && _recordingSeconds.value < maxSeconds) {
                    delay(1000)
                    _recordingSeconds.value += 1
                }
            }
        } catch (e: Exception) {
            Log.e("AudioEngine", "Failed to start recording", e)
            _isRecording.value = false
            mediaRecorder?.release()
            mediaRecorder = null
        }
    }

    data class RecordedClip(
        val base64: String,
        val durationMs: Long
    )

    fun stopRecordingAndEncode(): RecordedClip? {
        recordTimerJob?.cancel()
        recordTimerJob = null
        val durationMs = (_recordingSeconds.value.coerceAtLeast(1) * 1000L)
        return try {
            mediaRecorder?.stop()
            mediaRecorder?.release()
            mediaRecorder = null
            _isRecording.value = false
            val file = currentRecordFile
            if (file != null && file.exists()) {
                val bytes = file.readBytes()
                file.delete()
                if (bytes.size <= 180_000) {
                    RecordedClip(
                        base64 = Base64.encodeToString(bytes, Base64.NO_WRAP),
                        durationMs = durationMs
                    )
                } else {
                    RecordedClip(
                        base64 = Base64.encodeToString(bytes.copyOf(180_000), Base64.NO_WRAP),
                        durationMs = durationMs
                    )
                }
            } else null
        } catch (e: Exception) {
            Log.w("AudioEngine", "Stop recording error: ${e.message}")
            mediaRecorder?.release()
            mediaRecorder = null
            _isRecording.value = false
            null
        }
    }

    fun setSpeakerphone(enabled: Boolean) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        am.mode = AudioManager.MODE_IN_COMMUNICATION
        @Suppress("DEPRECATION")
        am.isSpeakerphoneOn = enabled
    }

    private fun playSynthesizedPreset(presetId: String) {
        val sampleRate = 22050
        val samples: ShortArray = when (presetId) {
            "dj_drop" -> synthSequence(sampleRate, listOf(180.0 to 160, 240.0 to 160, 360.0 to 180, 523.25 to 360, 659.25 to 420))
            "heart_pulse" -> synthSequence(sampleRate, listOf(120.0 to 120, 95.0 to 180, 0.0 to 140, 120.0 to 120, 95.0 to 260))
            "applause_synth" -> synthBurstNoise(sampleRate, 1500)
            "laugh_boing" -> synthChirp(sampleRate, 260.0, 740.0, 950)
            "air_horn" -> synthHorn(sampleRate, 466.16, 1200)
            else -> synthSequence(sampleRate, listOf(523.25 to 180, 659.25 to 180, 783.99 to 220, 1046.5 to 420))
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(samples.size * 2)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack = track
        track.write(samples, 0, samples.size)
        track.play()
        val totalMs = (samples.size * 1000L) / sampleRate
        Thread.sleep(totalMs + 60L)
        track.stop()
        track.release()
        audioTrack = null
    }

    private fun synthSequence(sampleRate: Int, notes: List<Pair<Double, Int>>): ShortArray {
        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        val out = ShortArray(totalSamples)
        var offset = 0
        for ((freq, ms) in notes) {
            val count = (sampleRate * ms) / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-3.5 * i / count)
                val wave = if (freq > 0.0) {
                    (sin(2.0 * PI * freq * t) * 0.7 + sin(4.0 * PI * freq * t) * 0.3) * env
                } else 0.0
                out[offset + i] = (wave * 24000).toInt().coerceIn(-32767, 32767).toShort()
            }
            offset += count
        }
        return out
    }

    private fun synthChirp(sampleRate: Int, fStart: Double, fEnd: Double, ms: Int): ShortArray {
        val count = (sampleRate * ms) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val mod = sin(progress * PI * 6.0) * 140.0
            val freq = fStart + (fEnd - fStart) * progress + mod
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(progress * PI)
            out[i] = (sin(phase) * env * 22000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthHorn(sampleRate: Int, baseFreq: Double, ms: Int): ShortArray {
        val count = (sampleRate * ms) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = if (i < count * 0.1) i / (count * 0.1) else if (i > count * 0.85) (count - i) / (count * 0.15) else 1.0
            val wave = sin(2.0 * PI * baseFreq * t) * 0.55 +
                sin(2.0 * PI * (baseFreq * 1.25) * t) * 0.3 +
                sin(2.0 * PI * (baseFreq * 2.0) * t) * 0.15
            out[i] = (wave * env * 24000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthBurstNoise(sampleRate: Int, ms: Int): ShortArray {
        val count = (sampleRate * ms) / 1000
        val out = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val pulse = 0.45 + 0.55 * sin(2.0 * PI * 7.5 * i / sampleRate)
            val env = sin(PI * i / count)
            val sample = (rng.nextDouble() * 2.0 - 1.0) * pulse * env
            out[i] = (sample * 19000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    fun release() {
        stopPlayback()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
