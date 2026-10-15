package com.example.lumossense.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * 手机翻转与扣放熄灭智能感知管理器
 *
 * 核心机制：
 * 1. 距离感应器 ([Sensor.TYPE_PROXIMITY]) + 重力加速度计 ([Sensor.TYPE_ACCELEROMETER]) 双模复合校验。
 * 2. 防误触优化：针对躺卧、低头看手机等场景，避免因单纯 Z 轴负向重力导致误熄灭。
 *    - 若设备支持距离感应器：必须同时满足“屏幕朝下 ([isFaceDown])”与“物体/桌面贴近贴合 ([isNear])”。
 *    - 若设备无距离感应器：采用严格的桌面水平倒扣判定 (Z < -8.5 m/s² 且 X, Y 倾角极小)。
 */
class FlipSensorManager(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val proximity = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private val _isFlippedDownFlow = MutableStateFlow(false)
    val isFlippedDownFlow: StateFlow<Boolean> = _isFlippedDownFlow.asStateFlow()

    private var isNear = false
    private var isFaceDown = false
    private var isStrictFlatFaceDown = false
    private var isListening = false

    /**
     * 开始监听翻转与贴近状态
     */
    fun startListening() {
        if (isListening || sensorManager == null) return
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        proximity?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        isListening = true
    }

    /**
     * 停止监听并恢复初始非扣放状态
     */
    fun stopListening() {
        if (!isListening) return
        sensorManager?.unregisterListener(this)
        isListening = false
        isNear = false
        isFaceDown = false
        isStrictFlatFaceDown = false
        _isFlippedDownFlow.value = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                
                // 屏幕朝下广义姿态 (用于搭配贴近感应器)
                isFaceDown = (z < -6.5f)
                // 桌面平放严谨姿态 (用于无贴近感应器备用)
                isStrictFlatFaceDown = (z < -8.5f && abs(x) < 3.0f && abs(y) < 3.0f)
                
                updateFlipState()
            }
            Sensor.TYPE_PROXIMITY -> {
                val distance = event.values[0]
                val maxRange = event.sensor.maximumRange
                // 距离小于 3cm 且小于传感器最大量程判定为贴近桌面或障碍物
                isNear = (distance < maxRange && distance < 3.0f)
                updateFlipState()
            }
        }
    }

    private fun updateFlipState() {
        val flipped = if (proximity != null) {
            // 支持距离感应器：必须双重满足屏幕朝下且距离贴合，彻底排除手持悬空低头
            isFaceDown && isNear
        } else {
            // 无距离感应器：采用高严谨平放倒扣判定
            isStrictFlatFaceDown
        }
        if (_isFlippedDownFlow.value != flipped) {
            _isFlippedDownFlow.value = flipped
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}


