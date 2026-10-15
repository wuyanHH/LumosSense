package com.example.lumossense.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.sqrt

/**
 * 手机手摇动力加速度感知管理器
 *
 * 核心机制：
 * 1. 过滤地球静态重力加速度 (9.8 m/s²)，提取纯动态三轴合加速度动态向量 G。
 * 2. 模拟真实机械手摇发电筒的动能飞轮物理惯性：
 *    - 摇晃加速时快速蓄能 (0.6 动态权重)；
 *    - 停止摇晃后慢速回落 (线性衰减 -0.04f)，营造极其真实的机械蓄能手感。
 */
class AccelerometerManager(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _shakeIntensityFlow = MutableStateFlow(0f) // 0.0f .. 1.0f
    val shakeIntensityFlow: StateFlow<Float> = _shakeIntensityFlow.asStateFlow()

    private val _rawGForceFlow = MutableStateFlow(0f) // 0 .. 30 m/s^2
    val rawGForceFlow: StateFlow<Float> = _rawGForceFlow.asStateFlow()

    private var isListening = false
    private var smoothedShake = 0f

    /**
     * 开始监听手摇加速度
     */
    fun startListening() {

        if (isListening || accelerometer == null) return
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        isListening = true
    }

    fun stopListening() {
        if (!isListening) return
        sensorManager.unregisterListener(this)
        isListening = false
        _shakeIntensityFlow.value = 0f
        _rawGForceFlow.value = 0f
        smoothedShake = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            val gValue = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
            // 减去常规重力 acceleration 9.8m/s^2
            val dynamicG = max(0f, gValue - SensorManager.GRAVITY_EARTH)
            _rawGForceFlow.value = dynamicG

            // 映射到 0.0 .. 1.0 (假设 20 m/s^2 为最大摇晃)
            val targetShake = (dynamicG / 18f).coerceIn(0f, 1f)
            
            // 增加上升快、衰减慢的真实手摇物理弹性质感
            if (targetShake > smoothedShake) {
                smoothedShake = smoothedShake * 0.4f + targetShake * 0.6f
            } else {
                smoothedShake = max(0f, smoothedShake - 0.04f)
            }

            _shakeIntensityFlow.value = smoothedShake
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
