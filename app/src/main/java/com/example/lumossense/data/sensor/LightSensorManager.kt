package com.example.lumossense.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 环境光线照度感应器 ([Sensor.TYPE_LIGHT]) 管理器
 *
 * 核心机制：
 * 实时获取自然光照度 Lux (0 Lux 极黑 ~ 100,000 Lux 强日光)，支持常规响应模式与暗处反转补光模式。
 */
class LightSensorManager(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val _luxFlow = MutableStateFlow(0f)
    val luxFlow: StateFlow<Float> = _luxFlow.asStateFlow()

    private var isListening = false

    /**
     * 开始监听环境光强度
     */
    fun startListening() {

        if (isListening || lightSensor == null) return
        sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_UI)
        isListening = true
    }

    fun stopListening() {
        if (!isListening) return
        sensorManager.unregisterListener(this)
        isListening = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            _luxFlow.value = event.values[0]
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
