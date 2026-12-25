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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * 麦克风吹气气流与声压检测管理器
 *
 * 核心机制：
 * 1. 采用 [AudioRecord] 底层 PCM 原始流采集，基于 RMS 均方根能量换算分贝（0 ~ 90 dB，对齐 16-bit 量程）。
 * 2. 串行化启停与并发安全释放：
 *    - [startListening] 会先等待上一轮正在退出/释放的 [recordingJob] 完成，彻底根治快速“关灯→开灯”
 *      时因旧协程尚在 Cancelling 状态而导致录音静默启动失败的 Bug；
 *    - [stopListening] 仅置位退出并调用 `stop()` 唤醒阻塞中的 `read()`，`release()` 统一在协程 `finally` 块执行。
 * 3. 已清理无人订阅的旧 `volumeFlow` 冗余计算逻辑，降低采样线程开销。
 */
class AudioBlowManager(private val context: Context) {
    private val lifecycleLock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null

    @Volatile
    private var isRecording = false

    private val _dbFlow = MutableStateFlow(0f) // 0 .. 90 dB (PCM 16-bit 理论上限 90.3 dB)
    val dbFlow: StateFlow<Float> = _dbFlow.asStateFlow()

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
     * 开启麦克风气流监听（支持快速关开串行交接，绝不静默丢弃启动请求）
     */
    @SuppressLint("MissingPermission")
    fun startListening() {
        if (!hasPermission()) return

        val previousJob: Job?
        synchronized(lifecycleLock) {
            if (isRecording) return
            isRecording = true
            previousJob = recordingJob

            recordingJob = scope.launch {
                // 等待上一轮退出并彻底释放硬件 AudioRecord 实例后再创建新实例
                try {
                    previousJob?.join()
                } catch (_: Exception) {
                }
                if (!isActive || !isRecording) return@launch

                val sampleRate = 44100
                val channelConfig = AudioFormat.CHANNEL_IN_MONO
                val audioFormat = AudioFormat.ENCODING_PCM_16BIT
                val minBufSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
                val bufferSize = maxOf(minBufSize, 2048)

                if (bufferSize <= 0) {
                    synchronized(lifecycleLock) {
                        isRecording = false
                        recordingJob = null
                    }
                    return@launch
                }

                val record: AudioRecord
                try {
                    record = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        sampleRate,
                        channelConfig,
                        audioFormat,
                        bufferSize
                    )

                    if (record.state != AudioRecord.STATE_INITIALIZED) {
                        record.release()
                        synchronized(lifecycleLock) {
                            isRecording = false
                            recordingJob = null
                        }
                        return@launch
                    }

                    // 再次检查在初始化期间是否已被调用 stopListening()
                    if (!isActive || !isRecording) {
                        record.release()
                        synchronized(lifecycleLock) {
                            isRecording = false
                            recordingJob = null
                        }
                        return@launch
                    }

                    synchronized(lifecycleLock) {
                        audioRecord = record
                    }
                    record.startRecording()
                } catch (e: Exception) {
                    e.printStackTrace()
                    synchronized(lifecycleLock) {
                        isRecording = false
                        recordingJob = null
                    }
                    return@launch
                }

                val buffer = ShortArray(bufferSize)
                try {
                    while (isActive && isRecording) {
                        val readSize = record.read(buffer, 0, buffer.size)
                        if (readSize > 0) {
                            var sumSq = 0.0
                            for (i in 0 until readSize) {
                                val sample = buffer[i].toDouble()
                                sumSq += sample * sample
                            }
                            val rms = sqrt(sumSq / readSize)
                            val db = if (rms > 1.0) 20 * log10(rms) else 0.0
                            _dbFlow.value = db.toFloat().coerceIn(0f, 90f)
                        } else if (readSize < 0) {
                            // 硬件读取异常或录音已被停止时安全退出循环
                            break
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    // 仅在采集线程退出后安全释放原生 AudioRecord 实例，避免 read/release 并发崩溃
                    try {
                        if (record.state == AudioRecord.STATE_INITIALIZED) {
                            record.stop()
                        }
                    } catch (_: Exception) {
                    }
                    try {
                        record.release()
                    } catch (_: Exception) {
                    }

                    synchronized(lifecycleLock) {
                        if (audioRecord === record) {
                            audioRecord = null
                        }
                        if (!isRecording) {
                            recordingJob = null
                        }
                    }
                    _dbFlow.value = 0f
                }
            }
        }
    }

    /**
     * 停止录音：仅置位退出标志并调用 stop() 唤醒阻塞 read()，
     * 资源 release 交由录音协程 finally 块统一安全执行。
     */
    fun stopListening() {
        val recordToStop: AudioRecord?
        val jobToCancel: Job?
        synchronized(lifecycleLock) {
            isRecording = false
            recordToStop = audioRecord
            jobToCancel = recordingJob
        }

        try {
            if (recordToStop?.state == AudioRecord.STATE_INITIALIZED) {
                recordToStop.stop()
            }
        } catch (_: Exception) {
        }
        jobToCancel?.cancel()

        _dbFlow.value = 0f
    }

    /**
     * 销毁管理器并取消内部协程作用域
     */
    fun release() {
        stopListening()
        scope.cancel()
    }
}
