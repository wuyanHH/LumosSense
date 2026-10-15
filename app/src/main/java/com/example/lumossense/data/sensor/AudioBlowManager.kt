package com.example.lumossense.data.sensor

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/**
 * 麦克风吹气气流与声压检测管理器
 *
 * 核心机制：
 * 1. 采用 [AudioRecord] 底层 PCM 原始流采集，绕过系统高阶降噪滤波（保留对着麦克风吹气的强风噪低频爆发特征）。
 * 2. 结合 RMS（均方根能量）与 Peak（瞬时绝对峰值）双重算法，既灵敏捕获微弱吹气，又抗持续背景环境白噪音。
 * 3. 采用上升极快（0.7权重）、下降平缓（每次 -0.06f）的非对称平滑插值，呈现极佳的气流吹动响应质感。
 * 4. 线程模型优化：在 [Dispatchers.IO] 下执行阻塞式 [AudioRecord.read]，不占用计算密集型 CPU 线程池。
 */
class AudioBlowManager(private val context: Context) {
    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _volumeFlow = MutableStateFlow(0f) // 0.0f .. 1.0f
    val volumeFlow: StateFlow<Float> = _volumeFlow.asStateFlow()

    private val _dbFlow = MutableStateFlow(0f) // 0 .. 100 dB
    val dbFlow: StateFlow<Float> = _dbFlow.asStateFlow()

    private var isRecording = false

    /**
     * 检测当前应用是否已被授予录音权限
     */
    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * 开启麦克风气流监听
     */
    @SuppressLint("MissingPermission")
    fun startListening() {
        if (isRecording || !hasPermission()) return

        val sampleRate = 44100
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBufSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        val bufferSize = max(minBufSize, 2048)

        if (bufferSize <= 0) return

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                audioRecord?.release()
                audioRecord = null
                return
            }

            audioRecord?.startRecording()
            isRecording = true

            recordingJob = scope.launch {
                val buffer = ShortArray(bufferSize)
                var smoothedVol = 0f

                while (isActive && isRecording) {
                    val readSize = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (readSize > 0) {
                        var sumSq = 0.0
                        var maxSample = 0
                        for (i in 0 until readSize) {
                            val sample = buffer[i].toInt()
                            val absSample = if (sample < 0) -sample else sample
                            if (absSample > maxSample) maxSample = absSample
                            sumSq += sample.toDouble() * sample.toDouble()
                        }

                        val rms = sqrt(sumSq / readSize)
                        
                        // 1. 计算分贝 (0 .. 90 dB)
                        val db = if (rms > 1.0) 20 * log10(rms) else 0.0
                        val clampedDb = db.toFloat().coerceIn(0f, 90f)
                        _dbFlow.value = clampedDb

                        // 2. 计算吹气风量响应
                        val rmsRatio = (rms / 3000.0).toFloat()
                        val peakRatio = (maxSample / 16000.0).toFloat()
                        val targetVol = max(rmsRatio, peakRatio).coerceIn(0f, 1f)

                        // 物理风动惯性模拟：迅速拉高、缓速衰减
                        smoothedVol = if (targetVol > smoothedVol) {
                            smoothedVol * 0.3f + targetVol * 0.7f
                        } else {
                            max(0f, smoothedVol - 0.06f)
                        }

                        _volumeFlow.value = smoothedVol
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            stopListening()
        }
    }

    /**
     * 停止录音并释放音频硬件资源
     */
    fun stopListening() {
        isRecording = false
        recordingJob?.cancel()
        recordingJob = null
        try {
            if (audioRecord?.state == AudioRecord.STATE_INITIALIZED) {
                audioRecord?.stop()
            }
            audioRecord?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            audioRecord = null
            _volumeFlow.value = 0f
            _dbFlow.value = 0f
        }
    }
}

