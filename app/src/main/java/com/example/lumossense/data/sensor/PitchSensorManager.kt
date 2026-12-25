package com.example.lumossense.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2

/**
 * 手机俯仰姿态角 (Pitch Angle) 感知管理器
 *
 * 核心机制：
 * 1. 利用加速度计重力向量在 Y 轴与 Z 轴的三角投影计算 Pitch 倾角 [-90°, +90°]。
 * 2. 0.15f 阻尼滤波平滑手抖，仰起抬头快速增亮，低头俯视平滑渐暗。
 * 3. 增加 [isListening] 防重复注册保护，并在 [stopListening] 中完整复位滤波历史值。
 */
class PitchSensorManager(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var smoothedPitch = 0f
    private var isListening = false

    private val _pitchAngleFlow = MutableStateFlow(0f)
    val pitchAngleFlow: StateFlow<Float> = _pitchAngleFlow.asStateFlow()

    /**
     * 开始监听俯仰姿态角度
     */
    fun startListening() {
        if (isListening || accelerometer == null || sensorManager == null) return
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        isListening = true
    }

    /**
     * 停止监听并完整复位平滑角度缓存
     */
    fun stopListening() {
        if (!isListening) return
        sensorManager?.unregisterListener(this)
        isListening = false
        smoothedPitch = 0f
        _pitchAngleFlow.value = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val ay = event.values[1]
        val az = event.values[2]

        val pitchRad = atan2(ay.toDouble(), az.toDouble())
        var rawPitch = Math.toDegrees(pitchRad).toFloat()

        if (rawPitch > 90f) rawPitch = 180f - rawPitch
        if (rawPitch < -90f) rawPitch = -180f - rawPitch

        // 姿态平滑滤波
        smoothedPitch += (rawPitch - smoothedPitch) * 0.15f
        _pitchAngleFlow.value = smoothedPitch
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
