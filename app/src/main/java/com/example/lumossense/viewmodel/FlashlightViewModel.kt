package com.example.lumossense.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lumossense.data.preference.FlashlightPreferences
import com.example.lumossense.data.sensor.AccelerometerManager
import com.example.lumossense.data.sensor.AudioBlowManager
import com.example.lumossense.data.sensor.CompassManager
import com.example.lumossense.data.sensor.FlipSensorManager
import com.example.lumossense.data.sensor.LightSensorManager
import com.example.lumossense.data.sensor.PitchSensorManager
import com.example.lumossense.data.torch.TorchManager
import com.example.lumossense.util.MorseCodeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 手电筒 9 大趣味玩法模式枚举
 *
 * @param title 界面显示的模式标题
 * @param description 模式功能说明
 */
enum class FlashlightMode(val title: String, val description: String) {
    NORMAL("常规手电", "点击开关调节亮度，平滑无缝切换"),
    SOLAR("光能手电", "根据环境光线强弱自动平滑调节亮度"),
    WIND("风能手电", "对着麦克风吹气，吹气越猛手电越亮"),
    SHAKE("手摇手电", "摇晃手机，加速度越大手电越亮"),
    PRESS("按压手电", "按音量键极速亮起，带保持与慢衰减"),
    PITCH("俯仰手电", "抬起抬头变亮，向下俯倾/扣下自动熄灭"),
    COMPASS("指南针手电", "旋转指向设定目标方位角亮起探照光"),
    SOS("SOS求救", "支持自定义任意文本摩斯爆闪电码"),
    STROBE("定格频闪", "1Hz~30Hz高频频闪，定格飞速叶片与水滴")
}

/**
 * 手电筒全量 UI 与业务状态不可变数据类
 */
data class FlashlightUiState(
    val selectedMode: FlashlightMode = FlashlightMode.NORMAL,
    val isPowerOn: Boolean = true,
    val normalBrightness: Float = 1.0f,
    val targetBrightness: Float = 0.0f,
    val smoothBrightness: Float = 0.0f,
    
    // Solar Threshold Range
    val solarLux: Float = 0f,
    val solarMinLux: Float = 20f,
    val solarMaxLux: Float = 600f,
    val solarInverted: Boolean = false,
    
    // Wind Threshold Range
    val windVolume: Float = 0f,
    val windDb: Float = 0f,
    val windMinDb: Float = 45f,
    val windMaxDb: Float = 85f,
    
    // Shake Threshold Range
    val shakeIntensity: Float = 0f,
    val shakeGForce: Float = 0f,
    val shakeMinG: Float = 6.0f,
    val shakeMaxG: Float = 24.0f,
    
    // Press Mode Timing
    val pressHoldTimeMs: Long = 500L,
    val pressDecayTimeMs: Long = 1500L,
    val pressActive: Boolean = false,
    
    // Pitch Angle (-90° to +90°)
    val pitchAngle: Float = 0f,

    // Compass Angle & Custom Target (0° to 360°)
    val azimuthAngle: Float = 0f,
    val compassTargetAzimuth: Float = 0f,

    // Morse Text Code
    val morseText: String = "SOS",

    // Strobe Speed (Hz)
    val strobeHz: Float = 10f,
    
    // Flip State
    val isFlippedDown: Boolean = false,

    // Screen Light Option
    val isScreenLightEnabled: Boolean = true,

    // UI State: Settings Sheet Visibility
    val isSettingsSheetOpen: Boolean = false
)

/**
 * 趣味手电筒核心架构 ViewModel
 *
 * 核心职责：
 * 1. 传感器生命周期管理：根据当前激活模式和电源状态，精细化启停光敏、麦克风、陀螺仪、磁罗盘与加速度计；
 * 2. 60 FPS 平滑插值渲染引擎：在独立协程中进行指数/线性 Lerp 平滑计算，杜绝亮度突变伤眼；
 * 3. 智能低功耗休眠机制：当手电筒处于关闭且亮度完全归零时，自动降低引擎轮询频率并暂停状态发射，彻底消除 CPU 空转与 Compose 无意义重组；
 * 4. 麦克风隐私保护机制：关灯时自动挂起麦克风监听，消除系统录音常驻绿点。
 */
class FlashlightViewModel(application: Application) : AndroidViewModel(application) {
    private val torchManager = TorchManager(application)
    private val lightSensorManager = LightSensorManager(application)
    private val audioBlowManager = AudioBlowManager(application)
    private val accelerometerManager = AccelerometerManager(application)
    private val flipSensorManager = FlipSensorManager(application)
    private val pitchSensorManager = PitchSensorManager(application)
    private val compassManager = CompassManager(application)

    private val preferences = FlashlightPreferences(application)

    private val _uiState = MutableStateFlow(preferences.loadUiState())
    val uiState: StateFlow<FlashlightUiState> = _uiState.asStateFlow()

    private var pressTriggerTimestamp: Long = 0L

    init {
        observeSensors()
        startSmoothEngine()
        selectMode(_uiState.value.selectedMode, isInitialSetup = true)
    }

    private fun observeSensors() {
        viewModelScope.launch {
            lightSensorManager.luxFlow.collect { lux ->
                _uiState.update { it.copy(solarLux = lux) }
            }
        }

        viewModelScope.launch {
            audioBlowManager.volumeFlow.collect { vol ->
                _uiState.update { it.copy(windVolume = vol) }
            }
        }

        viewModelScope.launch {
            audioBlowManager.dbFlow.collect { db ->
                _uiState.update { it.copy(windDb = db) }
            }
        }

        viewModelScope.launch {
            accelerometerManager.shakeIntensityFlow.collect { shake ->
                _uiState.update { it.copy(shakeIntensity = shake) }
            }
        }

        viewModelScope.launch {
            accelerometerManager.rawGForceFlow.collect { gForce ->
                _uiState.update { it.copy(shakeGForce = gForce) }
            }
        }

        viewModelScope.launch {
            flipSensorManager.isFlippedDownFlow.collect { isFlipped ->
                _uiState.update { it.copy(isFlippedDown = isFlipped) }
            }
        }

        viewModelScope.launch {
            pitchSensorManager.pitchAngleFlow.collect { pitch ->
                _uiState.update { it.copy(pitchAngle = pitch) }
            }
        }

        viewModelScope.launch {
            compassManager.azimuthFlow.collect { azimuth ->
                _uiState.update { it.copy(azimuthAngle = azimuth) }
            }
        }
    }

    /**
     * 切换玩法模式
     *
     * @param mode 目标手电筒模式
     * @param isInitialSetup 是否是首次启动初始化
     */
    fun selectMode(mode: FlashlightMode, isInitialSetup: Boolean = false) {
        if (_uiState.value.selectedMode == mode && !isInitialSetup) return

        stopAllSensors()
        _uiState.update { it.copy(selectedMode = mode) }
        preferences.saveMode(mode)

        // 全局开启手机翻转/盖下熄灭感知
        flipSensorManager.startListening()

        // 仅在手电筒电源开启或特定可视化模式下激活对应传感器
        startSensorsForCurrentMode()
    }

    private fun startSensorsForCurrentMode() {
        val state = _uiState.value
        when (state.selectedMode) {
            FlashlightMode.SOLAR -> lightSensorManager.startListening()
            FlashlightMode.WIND -> {
                // 仅在电源开启时开启麦克风监听，保障隐私并消除录音绿点
                if (state.isPowerOn) {
                    audioBlowManager.startListening()
                }
            }
            FlashlightMode.SHAKE -> accelerometerManager.startListening()
            FlashlightMode.PITCH -> pitchSensorManager.startListening()
            FlashlightMode.COMPASS -> compassManager.startListening()
            else -> {}
        }
    }

    /**
     * 应用回到前台时恢复传感器监听
     */
    fun onAppResume() {
        flipSensorManager.startListening()
        startSensorsForCurrentMode()
    }

    /**
     * 应用切后台或离开时停止所有传感器并彻底熄灭手电筒
     */
    fun onAppPause() {
        stopAllSensors()
        torchManager.turnOff()
    }

    /**
     * 切换电源开/关
     */
    fun togglePower() {
        val newPower = !_uiState.value.isPowerOn
        _uiState.update { it.copy(isPowerOn = newPower) }
        
        // 当关闭电源时，若在吹气模式立即停止麦克风录音保护隐私
        if (!newPower && _uiState.value.selectedMode == FlashlightMode.WIND) {
            audioBlowManager.stopListening()
        } else if (newPower && _uiState.value.selectedMode == FlashlightMode.WIND) {
            audioBlowManager.startListening()
        }
    }

    fun openSettingsSheet() {
        _uiState.update { it.copy(isSettingsSheetOpen = true) }
    }

    fun closeSettingsSheet() {
        _uiState.update { it.copy(isSettingsSheetOpen = false) }
    }

    fun setNormalBrightness(brightness: Float) {
        val b = brightness.coerceIn(0.05f, 1.0f)
        _uiState.update { it.copy(normalBrightness = b) }
        preferences.saveNormalBrightness(b)
    }

    fun setCompassTargetAzimuth(azimuth: Float) {
        val a = azimuth.coerceIn(0f, 360f)
        _uiState.update { it.copy(compassTargetAzimuth = a) }
        preferences.saveCompassTargetAzimuth(a)
    }

    fun setMorseText(text: String) {
        val clean = text.take(20)
        _uiState.update { it.copy(morseText = clean) }
        preferences.saveMorseText(clean)
    }

    fun setStrobeHz(hz: Float) {
        val clamped = hz.coerceIn(1f, 30f)
        _uiState.update { it.copy(strobeHz = clamped) }
        preferences.saveStrobeHz(clamped)
    }

    // Solar Range Settings
    fun setSolarMinLux(minLux: Float) {
        val newMin = minLux.coerceIn(0f, _uiState.value.solarMaxLux - 10f)
        _uiState.update { it.copy(solarMinLux = newMin) }
        preferences.saveSolarRange(newMin, _uiState.value.solarMaxLux)
    }

    fun setSolarMaxLux(maxLux: Float) {
        val newMax = maxLux.coerceIn(_uiState.value.solarMinLux + 10f, 2000f)
        _uiState.update { it.copy(solarMaxLux = newMax) }
        preferences.saveSolarRange(_uiState.value.solarMinLux, newMax)
    }

    fun toggleSolarInverted() {
        val newInverted = !_uiState.value.solarInverted
        _uiState.update { it.copy(solarInverted = newInverted) }
        preferences.saveSolarInverted(newInverted)
    }

    // Wind Range Settings
    fun setWindMinDb(minDb: Float) {
        val newMin = minDb.coerceIn(30f, _uiState.value.windMaxDb - 5f)
        _uiState.update { it.copy(windMinDb = newMin) }
        preferences.saveWindRange(newMin, _uiState.value.windMaxDb)
    }

    fun setWindMaxDb(maxDb: Float) {
        val newMax = maxDb.coerceIn(_uiState.value.windMinDb + 5f, 100f)
        _uiState.update { it.copy(windMaxDb = newMax) }
        preferences.saveWindRange(_uiState.value.windMinDb, newMax)
    }

    // Shake Range Settings
    fun setShakeMinG(minG: Float) {
        val newMin = minG.coerceIn(1.0f, _uiState.value.shakeMaxG - 2.0f)
        _uiState.update { it.copy(shakeMinG = newMin) }
        preferences.saveShakeRange(newMin, _uiState.value.shakeMaxG)
    }

    fun setShakeMaxG(maxG: Float) {
        val newMax = maxG.coerceIn(_uiState.value.shakeMinG + 2.0f, 40.0f)
        _uiState.update { it.copy(shakeMaxG = newMax) }
        preferences.saveShakeRange(_uiState.value.shakeMinG, newMax)
    }

    // Press Timing Settings
    fun setPressHoldTimeMs(holdTimeMs: Long) {
        val newHold = holdTimeMs.coerceIn(100L, 3000L)
        _uiState.update { it.copy(pressHoldTimeMs = newHold) }
        preferences.savePressTiming(newHold, _uiState.value.pressDecayTimeMs)
    }

    fun setPressDecayTimeMs(decayTimeMs: Long) {
        val newDecay = decayTimeMs.coerceIn(300L, 5000L)
        _uiState.update { it.copy(pressDecayTimeMs = newDecay) }
        preferences.savePressTiming(_uiState.value.pressHoldTimeMs, newDecay)
    }

    fun toggleScreenLight() {
        val newEnabled = !_uiState.value.isScreenLightEnabled
        _uiState.update { it.copy(isScreenLightEnabled = newEnabled) }
        preferences.saveScreenLightEnabled(newEnabled)
    }

    fun triggerPress() {
        pressTriggerTimestamp = System.currentTimeMillis()
        _uiState.update { it.copy(pressActive = true) }
    }

    fun startAudioListeningIfPermitted() {
        if (_uiState.value.selectedMode == FlashlightMode.WIND && _uiState.value.isPowerOn) {
            audioBlowManager.startListening()
        }
    }

    /**
     * 核心平滑插值调光引擎
     *
     * 运行在 [Dispatchers.Default] 协程中，每帧执行线性插值 (Lerp)。
     * 优化特性：当手电处于熄灭静止态时自动降频休眠，杜绝无意义的 CPU 空转与 Compose 重组。
     */
    private fun startSmoothEngine() {
        viewModelScope.launch(Dispatchers.Default) {
            var currentSmooth = 0.0f
            var morseIndex = 0

            while (isActive) {
                val state = _uiState.value

                // 1. SOS 自定义摩斯密码文本转换引擎
                if (state.selectedMode == FlashlightMode.SOS) {
                    val morseTiming = MorseCodeUtil.textToTimingPattern(state.morseText)
                    val safeIndex = morseIndex % morseTiming.size
                    val isLightOn = (safeIndex % 2 == 0) && state.isPowerOn && !state.isFlippedDown
                    val target = if (isLightOn) state.normalBrightness else 0.0f
                    torchManager.setTorchBrightness(target)
                    _uiState.update { it.copy(targetBrightness = target, smoothBrightness = target) }
                    
                    val duration = morseTiming[safeIndex]
                    delay(duration)
                    morseIndex++
                    continue
                } else {
                    morseIndex = 0
                }

                // 2. 定格高频频闪引擎
                if (state.selectedMode == FlashlightMode.STROBE) {
                    val hz = state.strobeHz.coerceIn(1f, 30f)
                    val halfPeriodMs = (500f / hz).toLong().coerceAtLeast(12L)
                    val isLightOn = state.isPowerOn && !state.isFlippedDown
                    val targetOn = if (isLightOn) state.normalBrightness else 0.0f
                    
                    // 高电平导通
                    torchManager.setTorchBrightness(targetOn)
                    _uiState.update { it.copy(targetBrightness = targetOn, smoothBrightness = targetOn) }
                    delay(halfPeriodMs)

                    // 低电平熄灭
                    torchManager.setTorchBrightness(0.0f)
                    _uiState.update { it.copy(targetBrightness = 0.0f, smoothBrightness = 0.0f) }
                    delay(halfPeriodMs)
                    continue
                }

                // 3. 常规与传感器模式平滑插值引擎
                val rawTarget = calculateTargetBrightness(state)

                // 性能与功耗优化：静置熄灭状态降频休眠
                if (!state.isPowerOn && currentSmooth <= 0.001f && rawTarget <= 0.001f) {
                    if (state.smoothBrightness > 0f || state.targetBrightness > 0f) {
                        currentSmooth = 0f
                        torchManager.setTorchBrightness(0f)
                        _uiState.update { it.copy(targetBrightness = 0f, smoothBrightness = 0f) }
                    }
                    delay(100) // 低功耗休眠，避免 60FPS 空转消耗
                    continue
                }

                val lerpFactor = if (rawTarget > currentSmooth) 0.35f else 0.15f
                if (abs(rawTarget - currentSmooth) < 0.003f) {
                    currentSmooth = rawTarget
                } else {
                    currentSmooth += (rawTarget - currentSmooth) * lerpFactor
                }

                val clampedSmooth = currentSmooth.coerceIn(0.0f, 1.0f)
                torchManager.setTorchBrightness(clampedSmooth)

                // 仅在数值产生明显视觉差异时更新 UI State，避免微小波动触发全量重组
                if (abs(state.smoothBrightness - clampedSmooth) > 0.002f || abs(state.targetBrightness - rawTarget) > 0.002f) {
                    _uiState.update {
                        it.copy(
                            targetBrightness = rawTarget,
                            smoothBrightness = clampedSmooth
                        )
                    }
                }

                delay(16)
            }
        }
    }

    private fun calculateTargetBrightness(state: FlashlightUiState): Float {
        // 手机屏幕朝下盖放时：全模式自动平滑熄灭保护
        if (state.isFlippedDown) {
            return 0.0f
        }

        return when (state.selectedMode) {
            FlashlightMode.NORMAL -> {
                if (state.isPowerOn) state.normalBrightness else 0.0f
            }
            FlashlightMode.SOLAR -> {
                if (!state.isPowerOn) return 0.0f
                val lux = state.solarLux
                val minL = state.solarMinLux
                val maxL = state.solarMaxLux
                
                if (state.solarInverted) {
                    (1.0f - ((lux - minL) / (maxL - minL))).coerceIn(0f, 1f) * state.normalBrightness
                } else {
                    if (lux < minL) 0.0f
                    else {
                        ((lux - minL) / (maxL - minL)).coerceIn(0.0f, 1.0f) * state.normalBrightness
                    }
                }
            }
            FlashlightMode.WIND -> {
                if (!state.isPowerOn) return 0.0f
                val db = state.windDb
                val minD = state.windMinDb
                val maxD = state.windMaxDb

                if (db < minD) 0.0f
                else {
                    ((db - minD) / (maxD - minD)).coerceIn(0.0f, 1.0f) * state.normalBrightness
                }
            }
            FlashlightMode.SHAKE -> {
                if (!state.isPowerOn) return 0.0f
                val g = state.shakeGForce
                val minG = state.shakeMinG
                val maxG = state.shakeMaxG

                if (g < minG) 0.0f
                else {
                    ((g - minG) / (maxG - minG)).coerceIn(0.0f, 1.0f) * state.normalBrightness
                }
            }
            FlashlightMode.PRESS -> {
                if (pressTriggerTimestamp == 0L) return 0.0f
                val elapsed = System.currentTimeMillis() - pressTriggerTimestamp
                val attackTime = 50L
                val holdTime = state.pressHoldTimeMs
                val decayTotal = state.pressDecayTimeMs.toFloat()

                val decayFactor = when {
                    elapsed < attackTime -> (elapsed.toFloat() / attackTime).coerceIn(0f, 1f)
                    elapsed < (attackTime + holdTime) -> 1.0f
                    else -> {
                        val decayElapsed = (elapsed - (attackTime + holdTime)).toFloat()
                        val ratio = (1.0f - (decayElapsed / decayTotal)).coerceIn(0f, 1f)
                        ratio * ratio
                    }
                }
                decayFactor * state.normalBrightness
            }
            FlashlightMode.PITCH -> {
                if (!state.isPowerOn) return 0.0f
                val pitch = state.pitchAngle
                // Pitch: <-10° (俯倾/扣下 => 0% 熄灭) -> >45° (仰角 => 100% 满亮)
                if (pitch <= -10f) 0.0f
                else {
                    ((pitch + 10f) / 55f).coerceIn(0.0f, 1.0f) * state.normalBrightness
                }
            }
            FlashlightMode.COMPASS -> {
                if (!state.isPowerOn) return 0.0f
                val current = state.azimuthAngle
                val target = state.compassTargetAzimuth
                // 计算与目标方位角的角度差
                var diff = abs(current - target)
                if (diff > 180f) diff = 360f - diff
                
                // 角度偏差在 45° 范围内线性过渡
                val ratio = (1.0f - (diff / 45f)).coerceIn(0.0f, 1.0f)
                ratio * state.normalBrightness
            }
            FlashlightMode.SOS, FlashlightMode.STROBE -> state.normalBrightness
        }
    }

    private fun stopAllSensors() {
        lightSensorManager.stopListening()
        audioBlowManager.stopListening()
        accelerometerManager.stopListening()
        flipSensorManager.stopListening()
        pitchSensorManager.stopListening()
        compassManager.stopListening()
    }

    override fun onCleared() {
        super.onCleared()
        stopAllSensors()
        torchManager.turnOff()
    }
}

