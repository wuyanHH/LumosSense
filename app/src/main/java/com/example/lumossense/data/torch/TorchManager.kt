package com.example.lumossense.data.torch

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.util.Log
import kotlin.math.pow

/**
 * 手电筒底层硬件驱动管理器
 *
 * 核心特性与架构职责：
 * 1. 硬件兼容适配：兼容 Android 13 (API 33) 及以上的 [CameraManager.turnOnTorchWithStrengthLevel] 精细物理分级调光；
 *    低版本或不支持物理多级调光的机型自动回退到 [CameraManager.setTorchMode] 双态开关。
 * 2. 人眼感知伽马矫正 (Gamma 2.2)：物理 LED 线性发光与人眼对数感知不一致，通过伽马矫正实现均匀的视觉亮度渐变。
 * 3. IPC 缓存优化：在 60 FPS 平滑插值调光引擎下，通过记录 [lastTorchState] 与 [lastStrengthLevel]，
 *    彻底避免数值未变时的无意义系统 Binder IPC 调用，显著降低 CPU 占用与耗电。
 *
 * @param context 应用程序上下文
 */
class TorchManager(private val context: Context) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private var cameraId: String? = null
    private var maxStrengthLevel: Int = 1
    private var isTorchSupported: Boolean = false

    // 状态缓存：避免 60FPS 调光引擎下的高频重复 IPC 损耗
    private var lastTorchState: Boolean? = null
    private var lastStrengthLevel: Int? = null

    init {
        try {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            }?.let { id ->
                cameraId = id
                isTorchSupported = true
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val characteristics = cameraManager.getCameraCharacteristics(id)
                    maxStrengthLevel = characteristics.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                }
            }
        } catch (e: Exception) {
            Log.e("TorchManager", "Error initializing TorchManager", e)
        }
    }

    /**
     * 判断当前设备是否具备后置闪光灯硬件
     */
    fun isSupported(): Boolean = isTorchSupported

    /**
     * 获取当前硬件支持的最大亮度等级 (Android 13+ 支持，默认 1)
     */
    fun getMaxStrengthLevel(): Int = maxStrengthLevel

    /**
     * 设置闪光灯平滑亮度
     *
     * @param brightness 归一化亮度值，范围 [0.0f, 1.0f]
     */
    fun setTorchBrightness(brightness: Float) {
        val id = cameraId ?: return
        if (!isTorchSupported) return

        val clamped = brightness.coerceIn(0.0f, 1.0f)
        try {
            if (clamped <= 0.02f) {
                // 极微光区域 (0% ~ 2%)：物理 Flashlight 熄灭，屏幕柔和补光接管
                if (lastTorchState != false) {
                    cameraManager?.setTorchMode(id, false)
                    lastTorchState = false
                    lastStrengthLevel = 0
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrengthLevel > 1) {
                    // 人眼 Gamma 2.2 视觉矫正曲线
                    val gammaAdjusted = clamped.toDouble().pow(2.2).toFloat()
                    val level = ((gammaAdjusted * (maxStrengthLevel - 1)).toInt() + 1).coerceIn(1, maxStrengthLevel)
                    
                    // 仅当状态或等级发生实质改变时才发起系统 IPC
                    if (lastTorchState != true || lastStrengthLevel != level) {
                        cameraManager?.turnOnTorchWithStrengthLevel(id, level)
                        lastTorchState = true
                        lastStrengthLevel = level
                    }
                } else {
                    if (lastTorchState != true) {
                        cameraManager?.setTorchMode(id, true)
                        lastTorchState = true
                        lastStrengthLevel = 1
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("TorchManager", "Error setting torch brightness", e)
        }
    }

    /**
     * 立即关闭手电筒硬件并重置内部缓存状态
     */
    fun turnOff() {
        val id = cameraId ?: return
        try {
            if (lastTorchState != false) {
                cameraManager?.setTorchMode(id, false)
                lastTorchState = false
                lastStrengthLevel = 0
            }
        } catch (e: Exception) {
            Log.e("TorchManager", "Error turning off torch", e)
        }
    }
}

