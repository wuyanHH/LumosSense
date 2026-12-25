package com.example.lumossense.service

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.example.lumossense.data.preference.FlashlightPreferences
import com.example.lumossense.data.torch.TorchBrightnessMapper
import com.example.lumossense.data.torch.TorchManager
import kotlin.math.roundToInt

/**
 * 系统快捷设置磁贴服务 (Quick Settings Tile)
 *
 * 特性：
 * 1. 自动从后置带闪光灯镜头中选择物理调光级数最高的一路；
 * 2. 点击磁贴直接读取用户在 App 内保存的目标亮度与调光曲线，在 Android 13+ / OriginOS 7 上直接以预设强度点亮；
 * 3. 实时监听 [CameraManager.TorchCallback] 同步真实开关与物理档位至磁贴状态与副标题。
 */
class FlashlightTileService : TileService() {
    private var cameraManager: CameraManager? = null
    private var cameraId: String? = null
    private var maxStrengthLevel: Int = 1
    private var isTorchOn: Boolean = false
    private var currentStrengthLevel: Int = 0
    private var isCallbackRegistered: Boolean = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(changedCameraId: String, enabled: Boolean) {
            if (changedCameraId != cameraId) return
            isTorchOn = enabled
            if (!enabled) currentStrengthLevel = 0
            updateTileUi()
        }

        override fun onTorchModeUnavailable(changedCameraId: String) {
            if (changedCameraId != cameraId) return
            isTorchOn = false
            currentStrengthLevel = 0
            updateTileUi(unavailable = true)
        }

        override fun onTorchStrengthLevelChanged(changedCameraId: String, newStrengthLevel: Int) {
            if (changedCameraId != cameraId) return
            currentStrengthLevel = newStrengthLevel
            isTorchOn = newStrengthLevel > 0
            updateTileUi()
        }
    }

    override fun onStartListening() {
        super.onStartListening()
        initCameraIfNeeded()
        val manager = cameraManager
        if (manager != null && cameraId != null && !isCallbackRegistered) {
            try {
                manager.registerTorchCallback(torchCallback, mainHandler)
                isCallbackRegistered = true
            } catch (e: Exception) {
                Log.e("FlashlightTileService", "Error registering TorchCallback", e)
            }
        }
        updateTileUi(unavailable = cameraId == null)
    }

    override fun onStopListening() {
        if (isCallbackRegistered) {
            try {
                cameraManager?.unregisterTorchCallback(torchCallback)
            } catch (e: Exception) {
                Log.e("FlashlightTileService", "Error unregistering TorchCallback", e)
            } finally {
                isCallbackRegistered = false
            }
        }
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        initCameraIfNeeded()
        val manager = cameraManager ?: return
        val id = cameraId ?: return

        try {
            if (isTorchOn) {
                manager.setTorchMode(id, false)
                isTorchOn = false
                currentStrengthLevel = 0
            } else {
                val prefs = FlashlightPreferences(this)
                val targetBrightness = prefs.loadNormalBrightness()
                val curve = prefs.loadDimmingCurve()

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrengthLevel > 1) {
                    val level = TorchBrightnessMapper.brightnessToLevel(
                        brightness = targetBrightness,
                        maxStrengthLevel = maxStrengthLevel,
                        curve = curve
                    )
                    manager.turnOnTorchWithStrengthLevel(id, level)
                    currentStrengthLevel = level
                } else {
                    manager.setTorchMode(id, true)
                    currentStrengthLevel = 1
                }
                isTorchOn = true
            }
            updateTileUi()
        } catch (e: Exception) {
            Log.e("FlashlightTileService", "Error toggling torch from tile", e)
            updateTileUi(unavailable = true)
        }
    }

    private fun initCameraIfNeeded() {
        if (cameraManager == null) {
            cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        }
        if (cameraId != null) return
        val manager = cameraManager ?: return

        try {
            val best = TorchManager.findBestBackFlashCamera(manager) ?: return
            cameraId = best.cameraId
            maxStrengthLevel = best.maxStrengthLevel
        } catch (e: Exception) {
            Log.e("FlashlightTileService", "Error selecting flash camera", e)
        }
    }

    private fun updateTileUi(unavailable: Boolean = false) {
        val tile = qsTile ?: return
        tile.state = when {
            unavailable -> Tile.STATE_UNAVAILABLE
            isTorchOn -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                unavailable -> "不可用"
                isTorchOn && maxStrengthLevel > 1 && currentStrengthLevel > 0 -> {
                    val curve = FlashlightPreferences(this).loadDimmingCurve()
                    val brightness = TorchBrightnessMapper.levelToBrightness(
                        level = currentStrengthLevel,
                        maxStrengthLevel = maxStrengthLevel,
                        curve = curve
                    )
                    val percent = (brightness * 100f).roundToInt()
                    "$percent% · L$currentStrengthLevel"
                }
                isTorchOn -> "已开启"
                else -> "已关闭"
            }
        }
        tile.updateTile()
    }
}
