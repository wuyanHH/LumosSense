package com.example.lumossense.data.preference

import android.content.Context
import android.content.SharedPreferences
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightUiState

/**
 * 手电筒全量用户定制偏好与状态持久化管理器
 *
 * 保证应用重启后完整恢复用户选择的玩法模式、灵敏度阈值、频闪频率、摩斯码文本及屏幕补光开关。
 */
class FlashlightPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("lumossense_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_MODE = "key_mode"
        private const val KEY_NORMAL_BRIGHTNESS = "key_normal_brightness"
        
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
    }

    /**
     * 加载持久化的 UI 初始配置状态
     */
    fun loadUiState(): FlashlightUiState {
        val modeName = prefs.getString(KEY_MODE, FlashlightMode.NORMAL.name) ?: FlashlightMode.NORMAL.name
        val mode = try {
            FlashlightMode.valueOf(modeName)
        } catch (e: Exception) {
            FlashlightMode.NORMAL
        }

        return FlashlightUiState(
            selectedMode = mode,
            normalBrightness = prefs.getFloat(KEY_NORMAL_BRIGHTNESS, 1.0f),
            solarMinLux = prefs.getFloat(KEY_SOLAR_MIN_LUX, 20f),
            solarMaxLux = prefs.getFloat(KEY_SOLAR_MAX_LUX, 600f),
            solarInverted = prefs.getBoolean(KEY_SOLAR_INVERTED, false),
            windMinDb = prefs.getFloat(KEY_WIND_MIN_DB, 45f),
            windMaxDb = prefs.getFloat(KEY_WIND_MAX_DB, 85f),
            shakeMinG = prefs.getFloat(KEY_SHAKE_MIN_G, 6.0f),
            shakeMaxG = prefs.getFloat(KEY_SHAKE_MAX_G, 24.0f),
            pressHoldTimeMs = prefs.getLong(KEY_PRESS_HOLD_TIME, 500L),
            pressDecayTimeMs = prefs.getLong(KEY_PRESS_DECAY_TIME, 1500L),
            compassTargetAzimuth = prefs.getFloat(KEY_COMPASS_TARGET_AZIMUTH, 0f),
            morseText = prefs.getString(KEY_MORSE_TEXT, "SOS") ?: "SOS",
            strobeHz = prefs.getFloat(KEY_STROBE_HZ, 10f),
            isScreenLightEnabled = prefs.getBoolean(KEY_SCREEN_LIGHT_ENABLED, true)
        )
    }


    fun saveMode(mode: FlashlightMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
    }

    fun saveNormalBrightness(brightness: Float) {
        prefs.edit().putFloat(KEY_NORMAL_BRIGHTNESS, brightness).apply()
    }

    fun saveSolarRange(minLux: Float, maxLux: Float) {
        prefs.edit()
            .putFloat(KEY_SOLAR_MIN_LUX, minLux)
            .putFloat(KEY_SOLAR_MAX_LUX, maxLux)
            .apply()
    }

    fun saveSolarInverted(inverted: Boolean) {
        prefs.edit().putBoolean(KEY_SOLAR_INVERTED, inverted).apply()
    }

    fun saveWindRange(minDb: Float, maxDb: Float) {
        prefs.edit()
            .putFloat(KEY_WIND_MIN_DB, minDb)
            .putFloat(KEY_WIND_MAX_DB, maxDb)
            .apply()
    }

    fun saveShakeRange(minG: Float, maxG: Float) {
        prefs.edit()
            .putFloat(KEY_SHAKE_MIN_G, minG)
            .putFloat(KEY_SHAKE_MAX_G, maxG)
            .apply()
    }

    fun savePressTiming(holdTimeMs: Long, decayTimeMs: Long) {
        prefs.edit()
            .putLong(KEY_PRESS_HOLD_TIME, holdTimeMs)
            .putLong(KEY_PRESS_DECAY_TIME, decayTimeMs)
            .apply()
    }

    fun saveCompassTargetAzimuth(azimuth: Float) {
        prefs.edit().putFloat(KEY_COMPASS_TARGET_AZIMUTH, azimuth).apply()
    }

    fun saveMorseText(text: String) {
        prefs.edit().putString(KEY_MORSE_TEXT, text).apply()
    }

    fun saveStrobeHz(hz: Float) {
        prefs.edit().putFloat(KEY_STROBE_HZ, hz).apply()
    }

    fun saveScreenLightEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCREEN_LIGHT_ENABLED, enabled).apply()
    }
}

