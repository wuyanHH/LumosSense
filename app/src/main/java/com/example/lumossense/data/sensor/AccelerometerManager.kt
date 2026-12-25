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
 * 过滤地球静态重力加速度 (9.8 m/s²)，提取纯动态三轴合加速度 [rawGForceFlow] (m/s²)。
 * 飞轮惯性映射已统一收口至 ViewModel，避免重复维护两套滤波状态。
 */
class AccelerometerManager(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _rawGForceFlow = MutableStateFlow(0f) // 0 .. 40+ m/s^2
    val rawGForceFlow: StateFlow<Float> = _rawGForceFlow.asStateFlow()

    private var isListening = false

    /**
     * 开始监听手摇加速度
     */
    fun startListening() {
        if (isListening || accelerometer == null || sensorManager == null) return
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        isListening = true
    }

    /**
     * 停止监听并归零加速度输出
     */
    fun stopListening() {
        if (!isListening) return
        sensorManager?.unregisterListener(this)
        isListening = false
        _rawGForceFlow.value = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
            val gValue = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
            _rawGForceFlow.value = max(0f, gValue - SensorManager.GRAVITY_EARTH)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
