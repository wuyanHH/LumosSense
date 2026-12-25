package com.example.lumossense.data.preference

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.lumossense.data.torch.DimmingCurve
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightUiState

/**
 * 屏幕补光色温预设枚举
 */
enum class ScreenLightTone(val title: String) {
    AMBER("暖琥珀"),
    DAYLIGHT("日光白"),
    RED_NIGHT("护眼红光")
}

/**
 * 手电筒全量用户定制偏好与状态持久化管理器
 *
 * 保证应用重启后完整恢复用户选择的玩法模式、灵敏度阈值、调光曲线、
 * 后台常亮策略、频闪频率、摩斯码文本及屏幕补光色温设置。
 */
class FlashlightPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("lumossense_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_MODE = "key_mode"
        private const val KEY_NORMAL_BRIGHTNESS = "key_normal_brightness"
        private const val KEY_DIMMING_CURVE = "key_dimming_curve"
        private const val KEY_TORCH_OEM_COMPAT_MODE = "key_torch_oem_compat_mode"
        private const val KEY_KEEP_TORCH_IN_BACKGROUND = "key_keep_torch_in_background"

        private const val KEY_SOLAR_MIN_LUX = "key_solar_min_lux"
        private const val KEY_SOLAR_MAX_LUX = "key_solar_max_lux"
        private const val KEY_SOLAR_INVERTED = "key_solar_inverted"

        private const val KEY_WIND_MIN_DB = "key_wind_min_db"
        private const val KEY_WIND_MAX_DB = "key_wind_max_db"

        private const val KEY_SHAKE_MIN_G = "key_shake_min_g"
        private const val KEY_SHAKE_MAX_G = "key_shake_max_g"

        private const val KEY_PRESS_HOLD_TIME = "key_press_hold_time"
        private const val KEY_PRESS_DECAY_TIME = "key_press_decay_time"

        private const val KEY_COMPASS_TARGET_AZIMUTH = "key_compass_target_azimuth"
        private const val KEY_MORSE_TEXT = "key_morse_text"
        private const val KEY_STROBE_HZ = "key_strobe_hz"

        private const val KEY_SCREEN_LIGHT_ENABLED = "key_screen_light_enabled"
        private const val KEY_SCREEN_LIGHT_TONE = "key_screen_light_tone"
        private const val KEY_STROBE_WARNING_ACK = "key_strobe_warning_ack"
    }

    /**
     * 安全加载持久化的 UI 初始配置状态（枚举防混淆/升级兼容，旧版越界值自动钳位）
     */
    fun loadUiState(): FlashlightUiState {
        val modeName = prefs.getString(KEY_MODE, FlashlightMode.NORMAL.name)
        val mode = FlashlightMode.entries.firstOrNull { it.name == modeName } ?: FlashlightMode.NORMAL

        val curveName = prefs.getString(KEY_DIMMING_CURVE, DimmingCurve.ADAPTIVE.name)
        val curve = DimmingCurve.entries.firstOrNull { it.name == curveName } ?: DimmingCurve.ADAPTIVE

        val toneName = prefs.getString(KEY_SCREEN_LIGHT_TONE, ScreenLightTone.AMBER.name)
        val tone = ScreenLightTone.entries.firstOrNull { it.name == toneName } ?: ScreenLightTone.AMBER

        val loadedWindMax = prefs.getFloat(KEY_WIND_MAX_DB, 85f).coerceIn(35f, 90f)
        val loadedWindMin = prefs.getFloat(KEY_WIND_MIN_DB, 45f).coerceIn(30f, loadedWindMax - 5f)

        val loadedSolarMax = prefs.getFloat(KEY_SOLAR_MAX_LUX, 600f).coerceIn(10f, 2000f)
        val loadedSolarMin = prefs.getFloat(KEY_SOLAR_MIN_LUX, 20f).coerceIn(0f, loadedSolarMax - 10f)

        val loadedShakeMax = prefs.getFloat(KEY_SHAKE_MAX_G, 24.0f).coerceIn(3.0f, 40.0f)
        val loadedShakeMin = prefs.getFloat(KEY_SHAKE_MIN_G, 6.0f).coerceIn(1.0f, loadedShakeMax - 2.0f)

        return FlashlightUiState(
            selectedMode = mode,
            normalBrightness = prefs.getFloat(KEY_NORMAL_BRIGHTNESS, 1.0f).coerceIn(0.05f, 1.0f),
            dimmingCurve = curve,
            torchOemCompatMode = prefs.getBoolean(KEY_TORCH_OEM_COMPAT_MODE, true),
            keepTorchInBackground = prefs.getBoolean(KEY_KEEP_TORCH_IN_BACKGROUND, false),
            solarMinLux = loadedSolarMin,
            solarMaxLux = loadedSolarMax,
            solarInverted = prefs.getBoolean(KEY_SOLAR_INVERTED, false),
            windMinDb = loadedWindMin,
            windMaxDb = loadedWindMax,
            shakeMinG = loadedShakeMin,
            shakeMaxG = loadedShakeMax,
            pressHoldTimeMs = prefs.getLong(KEY_PRESS_HOLD_TIME, 500L).coerceIn(100L, 3000L),
            pressDecayTimeMs = prefs.getLong(KEY_PRESS_DECAY_TIME, 1500L).coerceIn(300L, 5000L),
            compassTargetAzimuth = prefs.getFloat(KEY_COMPASS_TARGET_AZIMUTH, 0f).coerceIn(0f, 360f),
            morseText = prefs.getString(KEY_MORSE_TEXT, "SOS") ?: "SOS",
            strobeHz = prefs.getFloat(KEY_STROBE_HZ, 10f).coerceIn(1f, 30f),
            isScreenLightEnabled = prefs.getBoolean(KEY_SCREEN_LIGHT_ENABLED, true),
            screenLightTone = tone,
            hasAcknowledgedStrobeWarning = prefs.getBoolean(KEY_STROBE_WARNING_ACK, false)
        )
    }

    /**
     * 读取快捷磁贴所需的目标亮度（归一化 [0.05f, 1.0f]）
     */
    fun loadNormalBrightness(): Float = prefs.getFloat(KEY_NORMAL_BRIGHTNESS, 1.0f).coerceIn(0.05f, 1.0f)

    /**
     * 读取快捷磁贴所需的物理调光曲线
     */
    fun loadDimmingCurve(): DimmingCurve {
        val curveName = prefs.getString(KEY_DIMMING_CURVE, DimmingCurve.ADAPTIVE.name)
        return DimmingCurve.entries.firstOrNull { it.name == curveName } ?: DimmingCurve.ADAPTIVE
    }

    fun saveMode(mode: FlashlightMode) {
        prefs.edit { putString(KEY_MODE, mode.name) }
    }

    fun saveNormalBrightness(brightness: Float) {
        prefs.edit { putFloat(KEY_NORMAL_BRIGHTNESS, brightness.coerceIn(0.05f, 1.0f)) }
    }

    fun saveDimmingCurve(curve: DimmingCurve) {
        prefs.edit { putString(KEY_DIMMING_CURVE, curve.name) }
    }

    fun saveTorchOemCompatMode(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_TORCH_OEM_COMPAT_MODE, enabled) }
    }

    fun saveKeepTorchInBackground(keep: Boolean) {
        prefs.edit { putBoolean(KEY_KEEP_TORCH_IN_BACKGROUND, keep) }
    }

    fun saveSolarRange(minLux: Float, maxLux: Float) {
        prefs.edit {
            putFloat(KEY_SOLAR_MIN_LUX, minLux)
            putFloat(KEY_SOLAR_MAX_LUX, maxLux)
        }
    }

    fun saveSolarInverted(inverted: Boolean) {
        prefs.edit { putBoolean(KEY_SOLAR_INVERTED, inverted) }
    }

    fun saveWindRange(minDb: Float, maxDb: Float) {
        prefs.edit {
            putFloat(KEY_WIND_MIN_DB, minDb)
            putFloat(KEY_WIND_MAX_DB, maxDb)
        }
    }

    fun saveShakeRange(minG: Float, maxG: Float) {
        prefs.edit {
            putFloat(KEY_SHAKE_MIN_G, minG)
            putFloat(KEY_SHAKE_MAX_G, maxG)
        }
    }

    fun savePressTiming(holdTimeMs: Long, decayTimeMs: Long) {
        prefs.edit {
            putLong(KEY_PRESS_HOLD_TIME, holdTimeMs)
            putLong(KEY_PRESS_DECAY_TIME, decayTimeMs)
        }
    }

    fun saveCompassTargetAzimuth(azimuth: Float) {
        prefs.edit { putFloat(KEY_COMPASS_TARGET_AZIMUTH, azimuth) }
    }

    fun saveMorseText(text: String) {
        prefs.edit { putString(KEY_MORSE_TEXT, text) }
    }

    fun saveStrobeHz(hz: Float) {
        prefs.edit { putFloat(KEY_STROBE_HZ, hz) }
    }

    fun saveScreenLightEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SCREEN_LIGHT_ENABLED, enabled) }
    }

    fun saveScreenLightTone(tone: ScreenLightTone) {
        prefs.edit { putString(KEY_SCREEN_LIGHT_TONE, tone.name) }
    }

    fun saveStrobeWarningAcknowledged(acknowledged: Boolean) {
        prefs.edit { putBoolean(KEY_STROBE_WARNING_ACK, acknowledged) }
    }
}
