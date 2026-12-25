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
 * 航海级地磁与旋转矢量罗盘方位角感知管理器
 *
 * 核心机制：
 * 1. 优先采用官方硬件融合传感器 [Sensor.TYPE_ROTATION_VECTOR] 或 [Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR]，
 *    内置卡尔曼滤波，抗电机/车厢等外来杂散磁场干扰，极度稳定无漂移；
 *    无融合传感器时自动降级采用加速度计 + 地磁计互补滤波方案。
 * 2. 内存优化 (Zero Allocation)：将旋转矩阵与方位角数组作为类成员持久复用，
 *    彻底消除 [SensorManager.SENSOR_DELAY_GAME] 高频回调中产生的临时对象堆分配与 GC 抖动。
 * 3. 死区防抖 (Deadband)：设定 0.4° 动态防抖区间，手持静止如磐石；转动加速时自动提高平滑追踪权重。
 */
class CompassManager(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    
    // 优先使用官方融算法 ROTATION_VECTOR，极度稳定，无地磁噪声
    private val rotationVectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)

    // 备用传感器
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    // 内存复用缓存，避免每秒百次高频回调产生 GC 抖动
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private val gravityValues = FloatArray(3)
    private val geomagneticValues = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    private var smoothedAzimuth = 0f
    private var isFirstValue = true
    private var isListening = false

    private val _azimuthFlow = MutableStateFlow(0f)
    val azimuthFlow: StateFlow<Float> = _azimuthFlow.asStateFlow()

    /**
     * 开始监听方位角旋转
     */
    fun startListening() {
        if (isListening || sensorManager == null) return
        if (rotationVectorSensor != null) {
            sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME)
            isListening = true
        } else if (accelerometer != null && magnetometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_GAME)
            isListening = true
        }
        isFirstValue = true
    }

    /**
     * 停止监听并重置状态
     */
    fun stopListening() {
        if (!isListening) return
        sensorManager?.unregisterListener(this)
        isListening = false
        hasGravity = false
        hasGeomagnetic = false
        isFirstValue = true
        smoothedAzimuth = 0f
        _azimuthFlow.value = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        var rawAzimuth = -1f

        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR || event.sensor.type == Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientation)
            rawAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            if (rawAzimuth < 0) rawAzimuth += 360f
        } else {
            val alpha = 0.08f
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    gravityValues[0] += alpha * (event.values[0] - gravityValues[0])
                    gravityValues[1] += alpha * (event.values[1] - gravityValues[1])
                    gravityValues[2] += alpha * (event.values[2] - gravityValues[2])
                    hasGravity = true
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    geomagneticValues[0] += alpha * (event.values[0] - geomagneticValues[0])
                    geomagneticValues[1] += alpha * (event.values[1] - geomagneticValues[1])
                    geomagneticValues[2] += alpha * (event.values[2] - geomagneticValues[2])
                    hasGeomagnetic = true
                }
            }

            if (hasGravity && hasGeomagnetic) {
                if (SensorManager.getRotationMatrix(rotationMatrix, null, gravityValues, geomagneticValues)) {
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    rawAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    if (rawAzimuth < 0) rawAzimuth += 360f
                }
            }
        }

        if (rawAzimuth >= 0f) {
            if (isFirstValue) {
                smoothedAzimuth = rawAzimuth
                isFirstValue = false
                _azimuthFlow.value = smoothedAzimuth
                return
            }

            // 计算最短角度差值
            val diff = ((rawAzimuth - smoothedAzimuth + 540f) % 360f) - 180f

            // 智能死区防抖算法 (Deadband): 小于 0.4° 的手部微抖动忽略不计，确保静态如磐石
            if (abs(diff) < 0.4f) {
                return
            }

            // 动态平滑插值 (基于转动速度)
            val factor = if (abs(diff) > 20f) 0.25f else 0.10f
            smoothedAzimuth = (smoothedAzimuth + diff * factor + 360f) % 360f

            _azimuthFlow.value = smoothedAzimuth
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}

