package com.myra.assistant.voice

import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Process
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.math.sqrt

/**
 * Clean, adaptive half-duplex Voice Input Engine for MYRA.
 *
 * Key design guarantees:
 * 1. Adaptive Noise Floor: Continuously tracks quiet ambient noise level so room hum or
 *    emulator hiss never falsely triggers a "Thinking" loop.
 * 2. Fast & Accurate Speech Capture: Uses a pre-roll ring buffer (captures the start of words
 *    cleanly without clipping) and commits speech after 440ms of post-speech silence.
 * 3. Strict Hardware Half-Duplex: [pauseInput] physically stops & releases AudioRecord while MYRA
 *    thinks or speaks, and [resumeInput] cleanly re-arms capture once MYRA finishes speaking.
 */
class VoiceInputManager(private val context: Context) {

    companion object {
        private const val TAG = "VoiceInputManager"
        const val SAMPLE_RATE = 16000
        private const val FRAME_BYTES = 1280 // 40ms @ 16kHz 16-bit mono
        private const val PRE_ROLL_FRAMES = 7 // ~280ms pre-speech buffer
        private const val MIN_START_RMS = 0.026f
        private const val MIN_CONTINUE_RMS = 0.017f
        private const val MIN_PEAK_RMS = 0.032f
        private const val START_CONSECUTIVE_FRAMES = 3 // ~120ms human speech
        private const val END_SILENCE_MS = 440L
        private const val MIN_UTTERANCE_BYTES = SAMPLE_RATE * 2 * 30 / 100 // 300ms min
        private const val MAX_UTTERANCE_BYTES = SAMPLE_RATE * 2 * 14 // 14s max

        fun encodePcmToWav(
            pcmBytes: ByteArray,
            sampleRate: Int = SAMPLE_RATE,
            channels: Int = 1,
            bitsPerSample: Int = 16
        ): ByteArray {
            val byteRate = sampleRate * channels * bitsPerSample / 8
            val blockAlign = channels * bitsPerSample / 8
            val dataSize = pcmBytes.size
            val chunkSize = 36 + dataSize

            val out = ByteArray(44 + dataSize)
            val header = ByteBuffer.wrap(out, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt(chunkSize)
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16)
            header.putShort(1)
            header.putShort(channels.toShort())
            header.putInt(sampleRate)
            header.putInt(byteRate)
            header.putShort(blockAlign.toShort())
            header.putShort(bitsPerSample.toShort())
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(dataSize)
            System.arraycopy(pcmBytes, 0, out, 44, dataSize)
            return out
        }

        fun calculateRms(buffer: ByteArray, length: Int, startOffset: Int = 0): Float {
            var sum = 0.0
            var i = startOffset
            val end = minOf(buffer.size, startOffset + length) - 1
            while (i < end) {
                val sample = (buffer[i].toInt() and 0xFF) or (buffer[i + 1].toInt() shl 8)
                val s = sample.toShort()
                sum += (s * s).toDouble()
                i += 2
            }
            val count = (end - startOffset + 1) / 2
            if (count <= 0) return 0f
            val rms = sqrt(sum / count)
            return (rms / 32768.0).coerceIn(0.0, 1.0).toFloat()
        }
    }

    private val micLock = Any()
    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var captureThread: Thread? = null

    @Volatile private var isCapturing = false
    @Volatile var isUserMuted: Boolean = false
        private set
    @Volatile var isPausedForAi: Boolean = false
        private set

    var onAmplitudeChanged: ((Float) -> Unit)? = null
    var onSpeechStarted: (() -> Unit)? = null
    var onUtteranceCaptured: ((ByteArray) -> Unit)? = null

    fun setUserMuted(muted: Boolean) {
        isUserMuted = muted
        if (muted) {
            pauseCaptureHardware()
        } else if (!isPausedForAi) {
            startCaptureHardware()
        }
    }

    /**
     * Strictly disables mic hardware while MYRA thinks or speaks so her own audio
     * can never be re-captured.
     */
    fun pauseInput() {
        isPausedForAi = true
        pauseCaptureHardware()
        onAmplitudeChanged?.invoke(0.05f)
    }

    /**
     * Re-arms mic hardware cleanly as soon as MYRA finishes speaking (unless user muted).
     */
    fun resumeInput() {
        isPausedForAi = false
        if (!isUserMuted) {
            startCaptureHardware()
        }
    }

    fun release() {
        isUserMuted = true
        isPausedForAi = true
        pauseCaptureHardware()
    }

    private fun startCaptureHardware() {
        synchronized(micLock) {
            if (isCapturing || isUserMuted || isPausedForAi) return
            if (ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.RECORD_AUDIO
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.w(TAG, "RECORD_AUDIO permission missing")
                return
            }

            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(minBuf * 2, FRAME_BYTES * 4)
            val record = openBestAudioRecord(bufferSize) ?: run {
                Log.e(TAG, "Failed to create AudioRecord")
                return
            }

            audioRecord = record
            attachAudioFx(record.audioSessionId)

            try {
                record.startRecording()
            } catch (e: Exception) {
                Log.e(TAG, "AudioRecord.startRecording failed: ${e.message}", e)
                stopCaptureLocked()
                return
            }

            isCapturing = true
            captureThread = thread(name = "MyraVoiceInputThread", isDaemon = true) {
                try {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
                } catch (_: Throwable) {}

                val frame = ByteArray(FRAME_BYTES)
                val preRoll = ArrayDeque<ByteArray>(PRE_ROLL_FRAMES + 1)
                val speechBuffer = ByteArrayOutputStream()
                var speaking = false
                var loudStreak = 0
                var lastVoiceAtMs = 0L
                var peakRms = 0f
                var ambientFloor = 0.008f

                while (isCapturing) {
                    val bytesRead = try {
                        record.read(frame, 0, frame.size)
                    } catch (_: Exception) {
                        -1
                    }
                    if (bytesRead <= 0) continue

                    if (isUserMuted || isPausedForAi) {
                        if (speaking) {
                            speaking = false
                            speechBuffer.reset()
                        }
                        preRoll.clear()
                        loudStreak = 0
                        peakRms = 0f
                        continue
                    }

                    val copy = if (bytesRead == frame.size) frame.copyOf() else frame.copyOf(bytesRead)
                    val rms = calculateRms(copy, copy.size)
                    onAmplitudeChanged?.invoke(rms)

                    val startThreshold = maxOf(MIN_START_RMS, ambientFloor * 2.7f).coerceAtMost(0.11f)
                    val continueThreshold = maxOf(MIN_CONTINUE_RMS, ambientFloor * 1.9f).coerceAtMost(0.08f)
                    val now = System.currentTimeMillis()

                    if (!speaking) {
                        // Slowly adapt background noise floor during silence
                        if (rms < startThreshold) {
                            ambientFloor = (ambientFloor * 0.94f + rms * 0.06f).coerceIn(0.004f, 0.030f)
                        }

                        preRoll.addLast(copy)
                        while (preRoll.size > PRE_ROLL_FRAMES) {
                            preRoll.removeFirst()
                        }

                        if (rms >= startThreshold) {
                            loudStreak++
                            if (loudStreak >= START_CONSECUTIVE_FRAMES) {
                                speaking = true
                                lastVoiceAtMs = now
                                peakRms = rms
                                speechBuffer.reset()
                                preRoll.forEach { speechBuffer.write(it) }
                                preRoll.clear()
                                onSpeechStarted?.invoke()
                            }
                        } else {
                            loudStreak = 0
                        }
                    } else {
                        speechBuffer.write(copy)
                        if (rms > peakRms) peakRms = rms
                        if (rms >= continueThreshold) {
                            lastVoiceAtMs = now
                        }

                        val silenceElapsed = now - lastVoiceAtMs
                        val capReached = speechBuffer.size() >= MAX_UTTERANCE_BYTES
                        if (silenceElapsed >= END_SILENCE_MS || capReached) {
                            speaking = false
                            loudStreak = 0
                            val pcm = speechBuffer.toByteArray()
                            val capturedPeak = peakRms
                            peakRms = 0f
                            speechBuffer.reset()

                            val requiredPeak = maxOf(MIN_PEAK_RMS, ambientFloor * 3.1f).coerceAtMost(0.13f)
                            if (pcm.size >= MIN_UTTERANCE_BYTES && capturedPeak >= requiredPeak) {
                                val wav = encodePcmToWav(pcm, SAMPLE_RATE)
                                onUtteranceCaptured?.invoke(wav)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun pauseCaptureHardware() {
        synchronized(micLock) {
            stopCaptureLocked()
        }
    }

    private fun stopCaptureLocked() {
        isCapturing = false
        releaseAudioFx()
        try {
            audioRecord?.stop()
        } catch (_: Exception) {}
        try {
            audioRecord?.release()
        } catch (_: Exception) {}
        audioRecord = null
        captureThread = null
    }

    private fun openBestAudioRecord(bufferSize: Int): AudioRecord? {
        val sources = listOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.MIC
        )
        for (source in sources) {
            try {
                val candidate = AudioRecord(
                    source,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )
                if (candidate.state == AudioRecord.STATE_INITIALIZED) {
                    return candidate
                }
                candidate.release()
            } catch (_: Exception) {}
        }
        return null
    }

    private fun attachAudioFx(sessionId: Int) {
        releaseAudioFx()
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
            }
        } catch (_: Exception) {}
        try {
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
            }
        } catch (_: Exception) {}
    }

    private fun releaseAudioFx() {
        try {
            echoCanceler?.release()
        } catch (_: Exception) {}
        echoCanceler = null
        try {
            noiseSuppressor?.release()
        } catch (_: Exception) {}
        noiseSuppressor = null
    }
}
