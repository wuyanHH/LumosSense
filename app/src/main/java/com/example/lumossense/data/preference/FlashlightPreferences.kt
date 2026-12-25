package com.example.lumossense.data.preference

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.lumossense.data.torch.DimmingCurve
import com.example.lumossense.viewmodel.FlashlightMode
import com.example.lumossense.viewmodel.FlashlightUiState
import kotlin.math.roundToInt

/**
 * 手电光束屏幕氛围色调枚举（默认冷月光，对齐 OriginOS 7 电影级冷蓝光影美学）
 */
enum class ScreenLightTone(val title: String) {
    MOONLIGHT("冷月光"),
    AMBER("暖琥珀"),
    RED_NIGHT("护眼红光"),
    OFF("纯黑无光")
}

/**
 * 手电筒用户偏好与状态持久化管理器
 *
 * 所有保存的数值参数均统一为整数口径，杜绝无意义的小数精度。
 */
class FlashlightPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("lumossense_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_MODE = "key_mode"
        private const val KEY_NORMAL_BRIGHTNESS = "key_normal_brightness"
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
        private const val KEY_VISUAL_THEME_V2_MIGRATED = "key_visual_theme_v2_migrated"
        private const val KEY_STROBE_WARNING_ACK = "key_strobe_warning_ack"
    }

    /**
     * 安全加载持久化的 UI 初始配置状态（含旧版开关到色调枚举的向后兼容迁移）
     */
    fun loadUiState(): FlashlightUiState {
        val modeName = prefs.getString(KEY_MODE, FlashlightMode.NORMAL.name)
        val mode = FlashlightMode.entries.firstOrNull { it.name == modeName } ?: FlashlightMode.NORMAL

        val rawTone = prefs.getString(KEY_SCREEN_LIGHT_TONE, null)
        // 一次性视觉升级迁移：确保覆盖安装的旧版本用户首次打开时默认呈现冷月光影主题，
        // 若用户原本明确选择了护眼红光（RED_NIGHT）或纯黑无光（OFF），则完整保留其偏好。
        val isThemeV2Migrated = prefs.getBoolean(KEY_VISUAL_THEME_V2_MIGRATED, false)
        val tone = if (!isThemeV2Migrated) {
            val migratedTone = when (rawTone) {
                "RED_NIGHT" -> ScreenLightTone.RED_NIGHT
                "OFF" -> ScreenLightTone.OFF
                null -> if (prefs.getBoolean(KEY_SCREEN_LIGHT_ENABLED, true)) ScreenLightTone.MOONLIGHT else ScreenLightTone.OFF
                else -> ScreenLightTone.MOONLIGHT // DAYLIGHT 或旧版浑浊 AMBER 自动迁移到冷月光
            }
            prefs.edit {
                putString(KEY_SCREEN_LIGHT_TONE, migratedTone.name)
                putBoolean(KEY_SCREEN_LIGHT_ENABLED, migratedTone != ScreenLightTone.OFF)
                putBoolean(KEY_VISUAL_THEME_V2_MIGRATED, true)
            }
            migratedTone
        } else {
            when {
                rawTone == "DAYLIGHT" -> ScreenLightTone.MOONLIGHT
                rawTone != null -> ScreenLightTone.entries.firstOrNull { it.name == rawTone } ?: ScreenLightTone.MOONLIGHT
                else -> if (prefs.getBoolean(KEY_SCREEN_LIGHT_ENABLED, true)) ScreenLightTone.MOONLIGHT else ScreenLightTone.OFF
            }
        }

        val loadedWindMax = prefs.getFloat(KEY_WIND_MAX_DB, 85f).roundToInt().coerceIn(35, 90).toFloat()
        val loadedWindMin = prefs.getFloat(KEY_WIND_MIN_DB, 45f).roundToInt().coerceIn(30, loadedWindMax.toInt() - 5).toFloat()

        val loadedSolarMax = prefs.getFloat(KEY_SOLAR_MAX_LUX, 600f).roundToInt().coerceIn(10, 2000).toFloat()
        val loadedSolarMin = prefs.getFloat(KEY_SOLAR_MIN_LUX, 20f).roundToInt().coerceIn(0, loadedSolarMax.toInt() - 10).toFloat()

        val loadedShakeMax = prefs.getFloat(KEY_SHAKE_MAX_G, 24f).roundToInt().coerceIn(3, 40).toFloat()
        val loadedShakeMin = prefs.getFloat(KEY_SHAKE_MIN_G, 6f).roundToInt().coerceIn(1, loadedShakeMax.toInt() - 2).toFloat()

        val loadedPercent = (prefs.getFloat(KEY_NORMAL_BRIGHTNESS, 1.0f) * 100f).roundToInt().coerceIn(5, 100)

        return FlashlightUiState(
            selectedMode = mode,
            normalBrightness = loadedPercent / 100f,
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
            compassTargetAzimuth = prefs.getFloat(KEY_COMPASS_TARGET_AZIMUTH, 0f).roundToInt().coerceIn(0, 360).toFloat(),
            morseText = prefs.getString(KEY_MORSE_TEXT, "SOS") ?: "SOS",
            strobeHz = prefs.getFloat(KEY_STROBE_HZ, 10f).roundToInt().coerceIn(1, 30).toFloat(),
            screenLightTone = tone,
            hasAcknowledgedStrobeWarning = prefs.getBoolean(KEY_STROBE_WARNING_ACK, false)
        )
    }

    /**
     * 读取快捷磁贴所需的目标亮度（归一化 [0.05f, 1.0f]）
     */
    fun loadNormalBrightness(): Float {
        val percent = (prefs.getFloat(KEY_NORMAL_BRIGHTNESS, 1.0f) * 100f).roundToInt().coerceIn(5, 100)
        return percent / 100f
    }

    /**
     * 内部固定采用智能自适应调光曲线（低档位线性均匀，高级数柔滑过渡）
     */
    fun loadDimmingCurve(): DimmingCurve = DimmingCurve.ADAPTIVE

    fun saveMode(mode: FlashlightMode) {
        prefs.edit { putString(KEY_MODE, mode.name) }
    }

    fun saveNormalBrightness(brightness: Float) {
        val integerPercent = (brightness * 100f).roundToInt().coerceIn(5, 100)
        prefs.edit { putFloat(KEY_NORMAL_BRIGHTNESS, integerPercent / 100f) }
    }

    fun saveKeepTorchInBackground(keep: Boolean) {
        prefs.edit { putBoolean(KEY_KEEP_TORCH_IN_BACKGROUND, keep) }
    }

    fun saveSolarRange(minLux: Float, maxLux: Float) {
        prefs.edit {
            putFloat(KEY_SOLAR_MIN_LUX, minLux.roundToInt().toFloat())
            putFloat(KEY_SOLAR_MAX_LUX, maxLux.roundToInt().toFloat())
        }
    }

    fun saveSolarInverted(inverted: Boolean) {
        prefs.edit { putBoolean(KEY_SOLAR_INVERTED, inverted) }
    }

    fun saveWindRange(minDb: Float, maxDb: Float) {
        prefs.edit {
            putFloat(KEY_WIND_MIN_DB, minDb.roundToInt().toFloat())
            putFloat(KEY_WIND_MAX_DB, maxDb.roundToInt().toFloat())
        }
    }

    fun saveShakeRange(minG: Float, maxG: Float) {
        prefs.edit {
            putFloat(KEY_SHAKE_MIN_G, minG.roundToInt().toFloat())
            putFloat(KEY_SHAKE_MAX_G, maxG.roundToInt().toFloat())
        }
    }

    fun savePressTiming(holdTimeMs: Long, decayTimeMs: Long) {
        prefs.edit {
            putLong(KEY_PRESS_HOLD_TIME, holdTimeMs)
            putLong(KEY_PRESS_DECAY_TIME, decayTimeMs)
        }
    }

    fun saveCompassTargetAzimuth(azimuth: Float) {
        prefs.edit { putFloat(KEY_COMPASS_TARGET_AZIMUTH, azimuth.roundToInt().toFloat()) }
    }

    fun saveMorseText(text: String) {
        prefs.edit { putString(KEY_MORSE_TEXT, text) }
    }

    fun saveStrobeHz(hz: Float) {
        prefs.edit { putFloat(KEY_STROBE_HZ, hz.roundToInt().toFloat()) }
    }

    fun saveScreenLightTone(tone: ScreenLightTone) {
        prefs.edit {
            putString(KEY_SCREEN_LIGHT_TONE, tone.name)
            putBoolean(KEY_SCREEN_LIGHT_ENABLED, tone != ScreenLightTone.OFF)
        }
    }

    fun saveStrobeWarningAcknowledged(acknowledged: Boolean) {
        prefs.edit { putBoolean(KEY_STROBE_WARNING_ACK, acknowledged) }
    }
}
