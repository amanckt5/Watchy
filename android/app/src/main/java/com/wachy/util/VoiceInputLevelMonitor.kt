package com.wachy.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.Manifest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

data class SelfVoiceLevel(
    val isSpeaking: Boolean = false,
    val audioLevel: Float = 0f
)

/**
 * Real-time local microphone amplitude detector using Android's AudioRecord.
 * - Strictly runs ONLY when [enabled] is true AND RECORD_AUDIO permission is granted.
 * - Never saves, buffers, or uploads any audio data.
 * - Releases AudioRecord immediately on mute, room switch, or composable disposal.
 */
@Composable
fun rememberSelfVoiceLevel(enabled: Boolean): State<SelfVoiceLevel> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(SelfVoiceLevel()) }

    LaunchedEffect(enabled) {
        if (!enabled) {
            state.value = SelfVoiceLevel(isSpeaking = false, audioLevel = 0f)
            return@LaunchedEffect
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            state.value = SelfVoiceLevel(isSpeaking = false, audioLevel = 0f)
            return@LaunchedEffect
        }

        monitorMicAmplitude(context) { sample ->
            state.value = sample
        }
    }

    return state
}

@SuppressLint("MissingPermission")
private suspend fun monitorMicAmplitude(
    context: Context,
    onLevel: (SelfVoiceLevel) -> Unit
) = withContext(Dispatchers.IO) {
    val sampleRate = 16000
    val channelConfig = AudioFormat.CHANNEL_IN_MONO
    val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
    if (minBuf <= 0) {
        withContext(Dispatchers.Main) { onLevel(SelfVoiceLevel()) }
        return@withContext
    }

    val bufferSize = maxOf(minBuf, 2048)
    val shortBuffer = ShortArray(bufferSize / 2)
    var recorder: AudioRecord? = null

    try {
        // Double-check permission right before creating AudioRecord
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext
        }

        recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSize
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            return@withContext
        }

        recorder.startRecording()

        var smoothedLevel = 0f
        var lastSpeakingMs = 0L
        var lastEmitMs = 0L

        while (currentCoroutineContext().isActive) {
            val read = recorder.read(shortBuffer, 0, shortBuffer.size)
            if (read > 0) {
                var sumSquares = 0.0
                for (i in 0 until read) {
                    val v = shortBuffer[i].toDouble()
                    sumSquares += v * v
                }
                val rms = sqrt(sumSquares / read)
                // Normalize typical speech RMS (~400..6500 out of 32767) with quiet noise gate
                val rawLevel = ((rms - 350.0) / 5200.0).toFloat().coerceIn(0f, 1f)

                val alpha = if (rawLevel > smoothedLevel) 0.55f else 0.25f
                smoothedLevel = (smoothedLevel + alpha * (rawLevel - smoothedLevel)).coerceIn(0f, 1f)
                if (smoothedLevel < 0.03f) smoothedLevel = 0f

                val now = System.currentTimeMillis()
                if (smoothedLevel >= 0.11f) {
                    lastSpeakingMs = now
                }
                val speaking = (now - lastSpeakingMs) < 260L && smoothedLevel >= 0.05f

                // Throttle UI updates (~18 Hz) to keep Compose smooth and battery-friendly
                if (now - lastEmitMs >= 55L || abs(rawLevel - smoothedLevel) > 0.25f) {
                    lastEmitMs = now
                    val emitted = SelfVoiceLevel(
                        isSpeaking = speaking,
                        audioLevel = if (speaking) smoothedLevel.coerceIn(0.18f, 1f) else 0f
                    )
                    withContext(Dispatchers.Main) {
                        onLevel(emitted)
                    }
                }
            } else {
                delay(40L)
            }
        }
    } catch (_: Exception) {
        // Gracefully ignore device mic-busy / cancellation errors
    } finally {
        try {
            recorder?.let {
                if (it.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    it.stop()
                }
                it.release()
            }
        } catch (_: Exception) {
        }
        withContext(Dispatchers.Main.immediate) {
            onLevel(SelfVoiceLevel(isSpeaking = false, audioLevel = 0f))
        }
    }
}
