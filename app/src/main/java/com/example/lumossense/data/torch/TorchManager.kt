package com.example.lumossense.data.torch

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log

/**
 * 闪光灯硬件实测诊断信息（用于在全局设置中透明呈现当前系统开放的 Camera2 调光能力）
 *
 * @param cameraId 当前选中的后置闪光灯通道 ID
 * @param candidateFlashCount 扫描到的后置带闪光灯通道总数（含逻辑与物理子镜头）
 * @param maxStrengthLevel Camera2 上报的最大亮度级数（1 表示仅支持开/关双态）
 * @param defaultStrengthLevel Camera2 上报的默认开启亮度级数
 * @param reportedCurrentLevel Android 13+ 通过 getTorchStrengthLevel() 实时回读的物理级数
 * @param lastError 最近一次调用异常摘要（无异常时为 null）
 */
data class TorchHardwareDiagnostics(
    val cameraId: String? = null,
    val candidateFlashCount: Int = 0,
    val maxStrengthLevel: Int = 1,
    val defaultStrengthLevel: Int = 1,
    val reportedCurrentLevel: Int = 0,
    val lastError: String? = null
)

/**
 * 手电筒底层硬件驱动管理器
 *
 * 核心特性与 OriginOS 7 / 国产 ROM 深度加固：
 * 1. 全量通道择优：遍历逻辑相机与 API 28+ 物理子相机中的全部后置闪光灯通道，
 *    自动选取 [CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL] 最大的一路。
 * 2. 高频 Binder IPC 节流保护：对连续 `turnOnTorchWithStrengthLevel` 增加 35ms 节流间隔，
 *    并支持 `forceImmediate = true` 末帧必达，避免 16ms 高频调用压垮厂商 CameraService。
 * 3. 国产 ROM 兼容预热模式 (`oemCompatMode`)：参考 FlashDim 针对 vivo/OriginOS 的实测策略，
 *    在从关闭态首次以指定强度点亮时先触发 `setTorchMode(true)` 初始化 HAL，再设置目标物理级数；
 *    若异常则记录 [lastError] 并安全回退标准开关。
 * 4. 线程安全 IPC 缓存与双向同步：通过 [stateLock] 保护并发读写并响应 `onTorchStrengthLevelChanged`。
 */
class TorchManager(private val context: Context) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val stateLock = Any()

    private var cameraId: String? = null
    private var candidateFlashCount: Int = 0
    private var maxStrengthLevel: Int = 1
    private var defaultStrengthLevel: Int = 1
    private var isTorchSupported: Boolean = false
    private var isCallbackRegistered: Boolean = false

    // 受 stateLock 保护的并发状态字段
    private var lastTorchState: Boolean? = null
    private var lastStrengthLevel: Int = 0
    private var expectedTorchState: Boolean? = null
    private var lastCommandElapsedMs: Long = 0L
    private var lastStrengthIpcElapsedMs: Long = 0L
    private var isHighFrequencyMode: Boolean = false
    private var dimmingCurve: DimmingCurve = DimmingCurve.ADAPTIVE
    // 默认直接调用 turnOnTorchWithStrengthLevel（避免预热先亮默认级再切档导致微闪）
    private var oemCompatMode: Boolean = false
    private var lastError: String? = null

    /**
     * 当外部（系统通知栏开关、其他相机应用抢占等）关闭或释放闪光灯时触发回调
     */
    @Volatile
    var onExternalTorchOff: (() -> Unit)? = null

    /**
     * 当外部（如 OriginOS 7 控制中心无级滑块）调整物理亮度档位时触发回调
     */
    @Volatile
    var onExternalStrengthChanged: ((newLevel: Int) -> Unit)? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(changedCameraId: String, enabled: Boolean) {
            if (changedCameraId != cameraId) return

            val shouldNotifyOff = synchronized(stateLock) {
                lastTorchState = enabled
                if (!enabled) {
                    lastStrengthLevel = 0
                }
                val sinceLastCmd = SystemClock.elapsedRealtime() - lastCommandElapsedMs
                if (!enabled && expectedTorchState == true && !isHighFrequencyMode && sinceLastCmd > 350L) {
                    expectedTorchState = false
                    true
                } else {
                    false
                }
            }

            if (shouldNotifyOff) {
                onExternalTorchOff?.invoke()
            }
        }

        override fun onTorchModeUnavailable(changedCameraId: String) {
            if (changedCameraId != cameraId) return

            val shouldNotifyOff = synchronized(stateLock) {
                lastTorchState = false
                lastStrengthLevel = 0
                if (expectedTorchState == true) {
                    expectedTorchState = false
                    true
                } else {
                    false
                }
            }

            if (shouldNotifyOff) {
                onExternalTorchOff?.invoke()
            }
        }

        override fun onTorchStrengthLevelChanged(changedCameraId: String, newStrengthLevel: Int) {
            if (changedCameraId != cameraId) return

            val shouldNotifyLevel = synchronized(stateLock) {
                val previousLevel = lastStrengthLevel
                lastStrengthLevel = newStrengthLevel
                lastTorchState = newStrengthLevel > 0

                val sinceLastCmd = SystemClock.elapsedRealtime() - lastCommandElapsedMs
                !isHighFrequencyMode &&
                    newStrengthLevel > 0 &&
                    newStrengthLevel != previousLevel &&
                    sinceLastCmd > 350L
            }

            if (shouldNotifyLevel) {
                onExternalStrengthChanged?.invoke(newStrengthLevel)
            }
        }
    }

    init {
        selectBestBackFlashCamera()
    }

    companion object {
        // 连续硬件强度调节最小 IPC 间隔（ms），避免高频调用塞爆厂商 CameraService
        private const val MIN_STRENGTH_IPC_INTERVAL_MS = 35L

        /**
         * 后置闪光灯最佳硬件通道描述
         */
        data class FlashCameraInfo(
            val cameraId: String,
            val maxStrengthLevel: Int,
            val defaultStrengthLevel: Int,
            val candidateFlashCount: Int
        )

        /**
         * 扫描全部逻辑相机与 API 28+ 物理子相机中的后置闪光灯通道，
         * 择优选择支持最高物理亮度等级的一路，供 [TorchManager] 与快捷磁贴复用。
         */
        fun findBestBackFlashCamera(manager: CameraManager): FlashCameraInfo? {
            val inspectedIds = LinkedHashSet<String>()
            val logicalIds = manager.cameraIdList
            for (id in logicalIds) {
                inspectedIds.add(id)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    try {
                        val chars = manager.getCameraCharacteristics(id)
                        if (chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK) {
                            inspectedIds.addAll(chars.physicalCameraIds)
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            var bestId: String? = null
            var bestMaxLevel = 0
            var bestDefaultLevel = 1
            var flashCount = 0

            for (id in inspectedIds) {
                try {
                    val characteristics = manager.getCameraCharacteristics(id)
                    val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                    val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                    if (!hasFlash || facing != CameraCharacteristics.LENS_FACING_BACK) continue

                    flashCount++
                    val maxLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        characteristics.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                    } else {
                        1
                    }
                    val defaultLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        characteristics.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: 1
                    } else {
                        1
                    }

                    // 若级数相同，优先保留主逻辑列表里排在前面的 ID
                    val isBetter = bestId == null ||
                        maxLevel > bestMaxLevel ||
                        (maxLevel == bestMaxLevel && id in logicalIds && bestId !in logicalIds)
                    if (isBetter) {
                        bestId = id
                        bestMaxLevel = maxLevel.coerceAtLeast(1)
                        bestDefaultLevel = defaultLevel.coerceIn(1, bestMaxLevel)
                    }
                } catch (_: Exception) {
                    // 部分物理子 ID 不允许直接查询或控制闪光灯，安全跳过
                }
            }

            return bestId?.let {
                FlashCameraInfo(
                    cameraId = it,
                    maxStrengthLevel = bestMaxLevel,
                    defaultStrengthLevel = bestDefaultLevel,
                    candidateFlashCount = flashCount
                )
            }
        }
    }

    private fun selectBestBackFlashCamera() {
        val manager = cameraManager ?: return
        try {
            val best = findBestBackFlashCamera(manager) ?: return
            cameraId = best.cameraId
            candidateFlashCount = best.candidateFlashCount
            maxStrengthLevel = best.maxStrengthLevel
            defaultStrengthLevel = best.defaultStrengthLevel
            isTorchSupported = true

            manager.registerTorchCallback(torchCallback, mainHandler)
            isCallbackRegistered = true
            Log.i(
                "TorchManager",
                "Selected cameraId=${best.cameraId}, candidates=$candidateFlashCount, maxLevel=$maxStrengthLevel, defaultLevel=$defaultStrengthLevel"
            )
        } catch (e: Exception) {
            synchronized(stateLock) {
                lastError = "${e.javaClass.simpleName}: ${e.message ?: "init error"}"
            }
            Log.e("TorchManager", "Error initializing TorchManager", e)
        }
    }

    fun isSupported(): Boolean = isTorchSupported

    fun getMaxStrengthLevel(): Int = maxStrengthLevel

    fun getDefaultStrengthLevel(): Int = defaultStrengthLevel

    fun getCurrentStrengthLevel(): Int = synchronized(stateLock) { lastStrengthLevel }

    fun setHighFrequencyMode(enabled: Boolean) {
        synchronized(stateLock) {
            isHighFrequencyMode = enabled
        }
    }

    fun setDimmingCurve(curve: DimmingCurve) {
        synchronized(stateLock) {
            dimmingCurve = curve
        }
    }

    fun setOemCompatMode(enabled: Boolean) {
        synchronized(stateLock) {
            oemCompatMode = enabled
        }
    }

    /**
     * 获取当前闪光灯硬件实测诊断信息（含 Android 13+ getTorchStrengthLevel 真实回读值）
     */
    fun queryDiagnostics(): TorchHardwareDiagnostics {
        val id = cameraId
        val reported = if (id != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                cameraManager?.getTorchStrengthLevel(id) ?: synchronized(stateLock) { lastStrengthLevel }
            } catch (_: Exception) {
                synchronized(stateLock) { lastStrengthLevel }
            }
        } else {
            synchronized(stateLock) { lastStrengthLevel }
        }
        val err = synchronized(stateLock) { lastError }
        return TorchHardwareDiagnostics(
            cameraId = id,
            candidateFlashCount = candidateFlashCount,
            maxStrengthLevel = maxStrengthLevel,
            defaultStrengthLevel = defaultStrengthLevel,
            reportedCurrentLevel = reported,
            lastError = err
        )
    }

    /**
     * 设置闪光灯平滑亮度
     *
     * @param brightness 归一化亮度值，范围 [0.0f, 1.0f]
     * @param forceImmediate 是否绕过 35ms 节流（用于手指松手/停驻最终档位保证 100% 必达）
     * @return 本次调用后实际生效的物理亮度等级（0 表示熄灭）
     */
    fun setTorchBrightness(brightness: Float, forceImmediate: Boolean = false): Int {
        val id = cameraId ?: return 0
        if (!isTorchSupported) return 0

        val clamped = brightness.coerceIn(0.0f, 1.0f)
        return try {
            if (clamped <= TorchBrightnessMapper.MIN_HARDWARE_BRIGHTNESS) {
                val shouldTurnOff = synchronized(stateLock) {
                    if (lastTorchState != false) {
                        expectedTorchState = false
                        lastCommandElapsedMs = SystemClock.elapsedRealtime()
                        lastTorchState = false
                        lastStrengthLevel = 0
                        true
                    } else {
                        false
                    }
                }
                if (shouldTurnOff) {
                    cameraManager?.setTorchMode(id, false)
                }
                0
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrengthLevel > 1) {
                val now = SystemClock.elapsedRealtime()
                var needWarmup = false
                val targetLevel: Int
                val levelToApply: Int?
                synchronized(stateLock) {
                    targetLevel = TorchBrightnessMapper.brightnessToLevel(
                        brightness = clamped,
                        maxStrengthLevel = maxStrengthLevel,
                        curve = dimmingCurve
                    )
                    val changed = (lastTorchState != true || lastStrengthLevel != targetLevel)
                    val isOpeningFromOff = (lastTorchState != true)
                    val intervalOk = forceImmediate ||
                        isOpeningFromOff ||
                        (now - lastStrengthIpcElapsedMs >= MIN_STRENGTH_IPC_INTERVAL_MS)

                    if (changed && intervalOk) {
                        needWarmup = oemCompatMode && isOpeningFromOff
                        expectedTorchState = true
                        lastCommandElapsedMs = now
                        lastStrengthIpcElapsedMs = now
                        lastTorchState = true
                        lastStrengthLevel = targetLevel
                        levelToApply = targetLevel
                    } else {
                        levelToApply = null
                    }
                }

                if (levelToApply != null) {
                    try {
                        // 国产 ROM（如 vivo / OriginOS）部分机型从关态首次调用可能忽略强度参数，先预热开启通道
                        if (needWarmup) {
                            cameraManager?.setTorchMode(id, true)
                        }
                        cameraManager?.turnOnTorchWithStrengthLevel(id, levelToApply)
                        synchronized(stateLock) { lastError = null }
                    } catch (e: Exception) {
                        synchronized(stateLock) {
                            lastError = "${e.javaClass.simpleName}: ${e.message ?: "strength rejected"}"
                        }
                        Log.w("TorchManager", "turnOnTorchWithStrengthLevel($levelToApply) failed, fallback to setTorchMode(true)", e)
                        cameraManager?.setTorchMode(id, true)
                    }
                }
                synchronized(stateLock) { lastStrengthLevel }
            } else {
                val shouldTurnOn = synchronized(stateLock) {
                    if (lastTorchState != true) {
                        expectedTorchState = true
                        lastCommandElapsedMs = SystemClock.elapsedRealtime()
                        lastTorchState = true
                        lastStrengthLevel = 1
                        true
                    } else {
                        false
                    }
                }
                if (shouldTurnOn) {
                    cameraManager?.setTorchMode(id, true)
                }
                1
            }
        } catch (e: Exception) {
            Log.e("TorchManager", "Error setting torch brightness", e)
            synchronized(stateLock) {
                lastTorchState = null
                lastError = "${e.javaClass.simpleName}: ${e.message ?: "torch error"}"
            }
            0
        }
    }

    /**
     * 立即关闭手电筒硬件并重置内部缓存状态
     */
    fun turnOff() {
        val id = cameraId ?: return
        try {
            val shouldTurnOff = synchronized(stateLock) {
                if (lastTorchState != false) {
                    expectedTorchState = false
                    lastCommandElapsedMs = SystemClock.elapsedRealtime()
                    lastTorchState = false
                    lastStrengthLevel = 0
                    true
                } else {
                    false
                }
            }
            if (shouldTurnOff) {
                cameraManager?.setTorchMode(id, false)
            }
        } catch (e: Exception) {
            Log.e("TorchManager", "Error turning off torch", e)
            synchronized(stateLock) {
                lastTorchState = null
                lastError = "${e.javaClass.simpleName}: ${e.message ?: "turnOff error"}"
            }
        }
    }

    /**
     * 释放 TorchCallback 监听，避免生命周期结束后的引用泄漏
     */
    fun release() {
        onExternalTorchOff = null
        onExternalStrengthChanged = null
        if (isCallbackRegistered) {
            try {
                cameraManager?.unregisterTorchCallback(torchCallback)
            } catch (e: Exception) {
                Log.e("TorchManager", "Error unregistering TorchCallback", e)
            } finally {
                isCallbackRegistered = false
            }
        }
    }
}
