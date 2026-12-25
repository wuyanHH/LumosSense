package com.example.lumossense.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lumossense.data.preference.FlashlightPreferences
import com.example.lumossense.data.preference.ScreenLightTone
import com.example.lumossense.data.sensor.AccelerometerManager
import com.example.lumossense.data.sensor.AudioBlowManager
import com.example.lumossense.data.sensor.CompassManager
import com.example.lumossense.data.sensor.FlipSensorManager
import com.example.lumossense.data.sensor.LightSensorManager
import com.example.lumossense.data.sensor.PitchSensorManager
import com.example.lumossense.data.torch.DimmingCurve
import com.example.lumossense.data.torch.TorchBrightnessMapper
import com.example.lumossense.data.torch.TorchHardwareDiagnostics
import com.example.lumossense.data.torch.TorchManager
import com.example.lumossense.util.MorseCodeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.max

/**
 * 手电筒 9 大趣味玩法模式枚举
 *
 * @param title 界面显示的模式标题
 * @param description 模式功能说明
 */
enum class FlashlightMode(val title: String, val description: String) {
    NORMAL("常规手电", "点击开关或上下滑动，无级平滑调光"),
    SOLAR("光能手电", "根据环境光线强弱自动平滑调节亮度"),
    WIND("风能手电", "对着麦克风吹气，吹气越猛手电越亮"),
    SHAKE("手摇手电", "摇晃手机，加速度越大手电越亮"),
    PRESS("按压手电", "按住音量键或按钮高亮，松手保持并慢衰减"),
    PITCH("俯仰手电", "抬起抬头变亮，向下俯倾/扣下自动熄灭"),
    COMPASS("指南针手电", "旋转指向设定目标方位角亮起探照光"),
    SOS("SOS求救", "支持自定义任意文本摩斯爆闪电码"),
    STROBE("定格频闪", "1Hz~30Hz高频频闪，定格飞速叶片与水滴")
}

/**
 * 低频 UI 与用户配置状态（仅在用户操作、模式切换或设置变更时发射，避免 60FPS 全屏重组）
 */
data class FlashlightUiState(
    val selectedMode: FlashlightMode = FlashlightMode.NORMAL,
    val isPowerOn: Boolean = true,
    val normalBrightness: Float = 1.0f,

    // Solar Threshold Range
    val solarMinLux: Float = 20f,
    val solarMaxLux: Float = 600f,
    val solarInverted: Boolean = false,

    // Wind Threshold Range (PCM 16-bit 物理上限 90 dB)
    val windMinDb: Float = 45f,
    val windMaxDb: Float = 85f,

    // Shake Threshold Range
    val shakeMinG: Float = 6.0f,
    val shakeMaxG: Float = 24.0f,

    // Press Mode Timing
    val pressHoldTimeMs: Long = 500L,
    val pressDecayTimeMs: Long = 1500L,

    // Compass Custom Target (0° to 360°)
    val compassTargetAzimuth: Float = 0f,

    // Morse Text Code
    val morseText: String = "SOS",

    // Strobe Speed (Hz)
    val strobeHz: Float = 10f,

    // Screen Light Option & Tone
    val isScreenLightEnabled: Boolean = true,
    val screenLightTone: ScreenLightTone = ScreenLightTone.AMBER,

    // Hardware Capability, Dimming Curve & Diagnostics
    val isTorchSupported: Boolean = true,
    val maxTorchStrengthLevel: Int = 1,
    val defaultTorchStrengthLevel: Int = 1,
    val dimmingCurve: DimmingCurve = DimmingCurve.ADAPTIVE,
    val torchOemCompatMode: Boolean = true,
    val hardwareDiagnostics: TorchHardwareDiagnostics = TorchHardwareDiagnostics(),

    // Background Keep-Alive (Normal Mode Only)
    val keepTorchInBackground: Boolean = false,

    // Strobe Photosensitive Safety Warning
    val hasAcknowledgedStrobeWarning: Boolean = false,
    val showStrobeWarningDialog: Boolean = false,

    // UI State: 拆分独立弹窗状态——模式微调 vs 全局设置
    val isModeParamsSheetOpen: Boolean = false,
    val isAppSettingsSheetOpen: Boolean = false
)

/**
 * 高频实时传感器与平滑亮度输出状态（独立 StateFlow，仅由需要的局部 Composable 订阅）
 */
data class FlashlightRealtimeState(
    val targetBrightness: Float = 0.0f,
    val smoothBrightness: Float = 0.0f,
    val currentTorchLevel: Int = 0,
    val solarLux: Float = 0f,
    val windDb: Float = 0f,
    val shakeGForce: Float = 0f,
    val pitchAngle: Float = 0f,
    val azimuthAngle: Float = 0f,
    val isFlippedDown: Boolean = false,
    val activeMorseTimingIndex: Int = -1
)

/**
 * 趣味手电筒核心架构 ViewModel
 *
 * 核心职责：
 * 1. 前后台生命周期严格闭环：所有传感器仅在 [onAppResume] 开启、[onAppPause] 停止，杜绝冷启动重复注册；
 *    切后台时自动挂起调光循环（除非用户开启常规模式后台保持亮灯），彻底根治 16ms 后手电重亮 Bug。
 * 2. 高低频状态彻底分层：[uiState]（配置）与 [realtimeState]（60FPS 输出与传感器读数）分离，大幅降低重组开销。
 * 3. OriginOS 7 / Android 13+ 无级调光深化：支持多档物理曲线切换、外部控制中心亮度档位双向同步与一滑到底熄灭。
 * 4. 按压模式零延迟唤醒：通过 [engineWakeChannel] 立即唤醒休眠引擎，并统一物理音量键与屏幕按钮长按保持手感。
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

    private val _uiState = MutableStateFlow(
        preferences.loadUiState().let { loaded ->
            val supported = torchManager.isSupported()
            val maxLevel = torchManager.getMaxStrengthLevel()
            val defaultLevel = torchManager.getDefaultStrengthLevel()
            // 冷启动隐私与安全防护：上次在风能/SOS/频闪退出时默认熄灭，避免启动即弹录音权限或突然爆闪
            val safeInitialPowerOn = when (loaded.selectedMode) {
                FlashlightMode.WIND,
                FlashlightMode.SOS,
                FlashlightMode.STROBE -> false
                else -> true
            }
            loaded.copy(
                isPowerOn = safeInitialPowerOn,
                isTorchSupported = supported,
                maxTorchStrengthLevel = maxLevel,
                defaultTorchStrengthLevel = defaultLevel,
                hardwareDiagnostics = torchManager.queryDiagnostics(),
                isScreenLightEnabled = if (!supported) true else loaded.isScreenLightEnabled
            )
        }
    )
    val uiState: StateFlow<FlashlightUiState> = _uiState.asStateFlow()

    private val _realtimeState = MutableStateFlow(FlashlightRealtimeState())
    val realtimeState: StateFlow<FlashlightRealtimeState> = _realtimeState.asStateFlow()

    @Volatile
    private var isAppInForeground = false

    @Volatile
    private var isKeepingTorchInBackground = false

    @Volatile
    private var pressTriggerElapsedMs: Long = 0L

    private var previousModeBeforeStrobe: FlashlightMode = FlashlightMode.NORMAL

    // 用于在休眠态（按压触发、切回前台、打开开关）零延迟唤醒调光引擎
    private val engineWakeChannel = Channel<Unit>(Channel.CONFLATED)

    init {
        val initial = _uiState.value
        torchManager.setDimmingCurve(initial.dimmingCurve)
        torchManager.setOemCompatMode(initial.torchOemCompatMode)
        torchManager.setHighFrequencyMode(
            initial.selectedMode == FlashlightMode.SOS || initial.selectedMode == FlashlightMode.STROBE
        )

        torchManager.onExternalTorchOff = {
            val current = _uiState.value
            if (current.isPowerOn) {
                _uiState.update { it.copy(isPowerOn = false) }
                if (current.selectedMode == FlashlightMode.WIND) {
                    audioBlowManager.stopListening()
                }
                _realtimeState.update {
                    it.copy(
                        targetBrightness = 0f,
                        smoothBrightness = 0f,
                        currentTorchLevel = 0,
                        activeMorseTimingIndex = -1
                    )
                }
                wakeEngine()
            }
        }

        // 响应 OriginOS 7 等系统控制中心无级滑块调整物理档位，保持 App 内百分比同步
        torchManager.onExternalStrengthChanged = { newLevel ->
            val current = _uiState.value
            val syncedBrightness = TorchBrightnessMapper.levelToBrightness(
                level = newLevel,
                maxStrengthLevel = current.maxTorchStrengthLevel,
                curve = current.dimmingCurve
            )
            _uiState.update {
                it.copy(
                    normalBrightness = syncedBrightness,
                    isPowerOn = true
                )
            }
            _realtimeState.update {
                it.copy(currentTorchLevel = newLevel)
            }
            preferences.saveNormalBrightness(syncedBrightness)
            wakeEngine()
        }

        observeSensors()
        startSmoothEngine()
    }

    private fun wakeEngine() {
        engineWakeChannel.trySend(Unit)
    }

    private fun observeSensors() {
        viewModelScope.launch {
            lightSensorManager.luxFlow.collect { lux ->
                _realtimeState.update { it.copy(solarLux = lux) }
            }
        }

        viewModelScope.launch {
            audioBlowManager.dbFlow.collect { db ->
                _realtimeState.update { it.copy(windDb = db) }
            }
        }

        viewModelScope.launch {
            accelerometerManager.rawGForceFlow.collect { gForce ->
                _realtimeState.update { it.copy(shakeGForce = gForce) }
            }
        }

        viewModelScope.launch {
            flipSensorManager.isFlippedDownFlow.collect { isFlipped ->
                _realtimeState.update { it.copy(isFlippedDown = isFlipped) }
                wakeEngine()
            }
        }

        viewModelScope.launch {
            pitchSensorManager.pitchAngleFlow.collect { pitch ->
                _realtimeState.update { it.copy(pitchAngle = pitch) }
            }
        }

        viewModelScope.launch {
            compassManager.azimuthFlow.collect { azimuth ->
                _realtimeState.update { it.copy(azimuthAngle = azimuth) }
            }
        }
    }

    /**
     * 切换玩法模式
     */
    fun selectMode(mode: FlashlightMode) {
        val current = _uiState.value
        if (current.selectedMode == mode) return

        if (mode == FlashlightMode.STROBE && !current.hasAcknowledgedStrobeWarning) {
            previousModeBeforeStrobe = current.selectedMode
        }

        // 切换模式时清理按压状态与高频标记
        clearPressState()
        stopAllSensors()

        val isHighFreq = (mode == FlashlightMode.SOS || mode == FlashlightMode.STROBE)
        torchManager.setHighFrequencyMode(isHighFreq)

        val needsStrobeWarning = (mode == FlashlightMode.STROBE && !current.hasAcknowledgedStrobeWarning)
        _uiState.update {
            it.copy(
                selectedMode = mode,
                showStrobeWarningDialog = needsStrobeWarning
            )
        }
        _realtimeState.update {
            it.copy(activeMorseTimingIndex = -1)
        }
        preferences.saveMode(mode)

        if (isAppInForeground) {
            flipSensorManager.startListening()
            startSensorsForCurrentMode()
        }
        wakeEngine()
    }

    fun confirmStrobeWarning() {
        _uiState.update {
            it.copy(
                hasAcknowledgedStrobeWarning = true,
                showStrobeWarningDialog = false
            )
        }
        preferences.saveStrobeWarningAcknowledged(true)
        wakeEngine()
    }

    fun dismissStrobeWarning() {
        _uiState.update { it.copy(showStrobeWarningDialog = false) }
        if (_uiState.value.selectedMode == FlashlightMode.STROBE && !_uiState.value.hasAcknowledgedStrobeWarning) {
            selectMode(previousModeBeforeStrobe)
        }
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
     * 应用回到前台时恢复传感器监听并唤醒调光引擎
     */
    fun onAppResume() {
        isAppInForeground = true
        isKeepingTorchInBackground = false
        flipSensorManager.startListening()
        startSensorsForCurrentMode()
        wakeEngine()
    }

    /**
     * 应用切后台或锁屏时停止所有传感器；
     * 若未开启常规模式后台常亮保活，则同步将 [FlashlightUiState.isPowerOn] 置为 false 并熄灭硬件，
     * 彻底杜绝切回前台时突然重亮或自动重开麦克风录音。
     */
    fun onAppPause() {
        isAppInForeground = false
        clearPressState()
        stopAllSensors()

        val state = _uiState.value
        val keepAlive = state.keepTorchInBackground &&
            state.selectedMode == FlashlightMode.NORMAL &&
            state.isPowerOn &&
            !_realtimeState.value.isFlippedDown

        if (keepAlive) {
            isKeepingTorchInBackground = true
        } else {
            isKeepingTorchInBackground = false
            torchManager.turnOff()
            _uiState.update { it.copy(isPowerOn = false) }
            _realtimeState.update {
                it.copy(
                    targetBrightness = 0f,
                    smoothBrightness = 0f,
                    currentTorchLevel = 0,
                    activeMorseTimingIndex = -1
                )
            }
        }
        wakeEngine()
    }

    /**
     * 切换电源开/关
     */
    fun togglePower() {
        val newPower = !_uiState.value.isPowerOn
        _uiState.update { it.copy(isPowerOn = newPower) }

        if (!newPower && _uiState.value.selectedMode == FlashlightMode.WIND) {
            audioBlowManager.stopListening()
        } else if (newPower && _uiState.value.selectedMode == FlashlightMode.WIND && isAppInForeground) {
            audioBlowManager.startListening()
        }
        if (!newPower) {
            _realtimeState.update { it.copy(activeMorseTimingIndex = -1) }
        }
        wakeEngine()
    }

    /**
     * 由主屏上下滑调光“一滑到底”触发的柔和熄灭
     */
    fun turnOffFromDimmer() {
        val current = _uiState.value
        if (current.isPowerOn) {
            _uiState.update { it.copy(isPowerOn = false) }
            if (current.selectedMode == FlashlightMode.WIND) {
                audioBlowManager.stopListening()
            }
            wakeEngine()
        }
    }

    fun openModeParamsSheet() {
        _uiState.update { it.copy(isModeParamsSheetOpen = true, isAppSettingsSheetOpen = false) }
    }

    fun closeModeParamsSheet() {
        _uiState.update { it.copy(isModeParamsSheetOpen = false) }
    }

    fun openAppSettingsSheet() {
        _uiState.update {
            it.copy(
                isAppSettingsSheetOpen = true,
                isModeParamsSheetOpen = false,
                hardwareDiagnostics = torchManager.queryDiagnostics()
            )
        }
    }

    fun closeAppSettingsSheet() {
        _uiState.update { it.copy(isAppSettingsSheetOpen = false) }
    }

    fun refreshHardwareDiagnostics() {
        _uiState.update { it.copy(hardwareDiagnostics = torchManager.queryDiagnostics()) }
    }

    fun toggleOemCompatMode() {
        val next = !_uiState.value.torchOemCompatMode
        torchManager.setOemCompatMode(next)
        _uiState.update { it.copy(torchOemCompatMode = next) }
        preferences.saveTorchOemCompatMode(next)
    }

    fun setNormalBrightness(brightness: Float, persist: Boolean = true) {
        val b = brightness.coerceIn(0.05f, 1.0f)
        _uiState.update { it.copy(normalBrightness = b) }
        if (persist) {
            preferences.saveNormalBrightness(b)
        }
        wakeEngine()
    }

    fun persistNormalBrightness() {
        preferences.saveNormalBrightness(_uiState.value.normalBrightness)
    }

    fun ensurePowerOnForNormalDimming() {
        val current = _uiState.value
        if (current.selectedMode == FlashlightMode.NORMAL && !current.isPowerOn) {
            _uiState.update { it.copy(isPowerOn = true) }
            wakeEngine()
        }
    }

    fun setDimmingCurve(curve: DimmingCurve) {
        torchManager.setDimmingCurve(curve)
        _uiState.update { it.copy(dimmingCurve = curve) }
        preferences.saveDimmingCurve(curve)
        wakeEngine()
    }

    fun toggleKeepTorchInBackground() {
        val next = !_uiState.value.keepTorchInBackground
        _uiState.update { it.copy(keepTorchInBackground = next) }
        preferences.saveKeepTorchInBackground(next)
    }

    fun setScreenLightTone(tone: ScreenLightTone) {
        _uiState.update { it.copy(screenLightTone = tone) }
        preferences.saveScreenLightTone(tone)
    }

    fun setCompassTargetAzimuth(azimuth: Float) {
        val a = azimuth.coerceIn(0f, 360f)
        _uiState.update { it.copy(compassTargetAzimuth = a) }
        preferences.saveCompassTargetAzimuth(a)
        wakeEngine()
    }

    fun setMorseText(text: String) {
        val clean = text.take(20)
        _uiState.update { it.copy(morseText = clean) }
        preferences.saveMorseText(clean)
        wakeEngine()
    }

    fun setStrobeHz(hz: Float) {
        val clamped = hz.coerceIn(1f, 30f)
        _uiState.update { it.copy(strobeHz = clamped) }
        preferences.saveStrobeHz(clamped)
        wakeEngine()
    }

    // 原子区间更新：避免同时拖动双滑块端点时出现中间状态互相钳位抖动
    fun setSolarRange(minLux: Float, maxLux: Float) {
        val safeMax = maxLux.coerceIn(10f, 2000f)
        val safeMin = minLux.coerceIn(0f, safeMax - 10f)
        _uiState.update { it.copy(solarMinLux = safeMin, solarMaxLux = safeMax) }
        preferences.saveSolarRange(safeMin, safeMax)
    }

    fun toggleSolarInverted() {
        val newInverted = !_uiState.value.solarInverted
        _uiState.update { it.copy(solarInverted = newInverted) }
        preferences.saveSolarInverted(newInverted)
    }

    fun setWindRange(minDb: Float, maxDb: Float) {
        val safeMax = maxDb.coerceIn(35f, 90f)
        val safeMin = minDb.coerceIn(30f, safeMax - 5f)
        _uiState.update { it.copy(windMinDb = safeMin, windMaxDb = safeMax) }
        preferences.saveWindRange(safeMin, safeMax)
    }

    fun setShakeRange(minG: Float, maxG: Float) {
        val safeMax = maxG.coerceIn(3.0f, 40.0f)
        val safeMin = minG.coerceIn(1.0f, safeMax - 2.0f)
        _uiState.update { it.copy(shakeMinG = safeMin, shakeMaxG = safeMax) }
        preferences.saveShakeRange(safeMin, safeMax)
    }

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
        // 无闪光灯设备锁定屏幕补光作为唯一光源
        if (!_uiState.value.isTorchSupported) return
        val newEnabled = !_uiState.value.isScreenLightEnabled
        _uiState.update { it.copy(isScreenLightEnabled = newEnabled) }
        preferences.saveScreenLightEnabled(newEnabled)
    }

    /**
     * 一键恢复当前模式的默认参数
     */
    fun resetCurrentModeSettings() {
        when (_uiState.value.selectedMode) {
            FlashlightMode.SOLAR -> {
                setSolarRange(20f, 600f)
                if (_uiState.value.solarInverted) toggleSolarInverted()
            }
            FlashlightMode.WIND -> setWindRange(45f, 85f)
            FlashlightMode.SHAKE -> setShakeRange(6.0f, 24.0f)
            FlashlightMode.PRESS -> {
                _uiState.update { it.copy(pressHoldTimeMs = 500L, pressDecayTimeMs = 1500L) }
                preferences.savePressTiming(500L, 1500L)
            }
            FlashlightMode.COMPASS -> setCompassTargetAzimuth(0f)
            FlashlightMode.SOS -> setMorseText("SOS")
            FlashlightMode.STROBE -> setStrobeHz(10f)
            FlashlightMode.NORMAL, FlashlightMode.PITCH -> {
                setNormalBrightness(1.0f)
                setDimmingCurve(DimmingCurve.ADAPTIVE)
            }
        }
    }

    /**
     * 原味按压手电触发：每次按压（或按住连发续充）立即刷新时间戳，
     * 触发 50ms 极速冲高 → 高亮保持 → 平方曲线慢衰减，衰减归零后自动休眠。
     */
    fun triggerPress() {
        pressTriggerElapsedMs = SystemClock.elapsedRealtime()
        wakeEngine()
    }

    private fun clearPressState() {
        pressTriggerElapsedMs = 0L
    }

    fun startAudioListeningIfPermitted() {
        if (isAppInForeground && _uiState.value.selectedMode == FlashlightMode.WIND && _uiState.value.isPowerOn) {
            audioBlowManager.startListening()
        }
    }

    /**
     * 核心平滑插值调光引擎
     *
     * 运行在 [Dispatchers.Default] 协程中。
     * - 后台休眠态：严格不调用任何闪光灯硬件接口，零耗电且绝不误重亮；
     * - 前台静止态：使用 [withTimeoutOrNull] 监听 [engineWakeChannel]，兼顾低功耗与按压零延迟唤醒。
     */
    private fun startSmoothEngine() {
        viewModelScope.launch(Dispatchers.Default) {
            var currentSmooth = 0.0f
            var morseIndex = 0
            var windInertia = 0.0f
            var shakeFlywheel = 0.0f

            while (isActive) {
                // 后台挂起保护：保活时保留 currentSmooth 实现回前台无缝衔接零闪灭
                if (!isAppInForeground) {
                    if (!isKeepingTorchInBackground) {
                        currentSmooth = 0.0f
                    }
                    windInertia = 0.0f
                    shakeFlywheel = 0.0f
                    morseIndex = 0
                    withTimeoutOrNull(250L) { engineWakeChannel.receive() }
                    continue
                }

                val state = _uiState.value
                val rt = _realtimeState.value

                // 1. SOS 自定义摩斯密码文本转换引擎
                if (state.selectedMode == FlashlightMode.SOS) {
                    windInertia = 0f
                    shakeFlywheel = 0f
                    if (!state.isPowerOn || rt.isFlippedDown) {
                        val level = torchManager.setTorchBrightness(0.0f)
                        currentSmooth = 0f
                        morseIndex = 0
                        if (rt.smoothBrightness > 0f || rt.targetBrightness > 0f || rt.activeMorseTimingIndex != -1 || rt.currentTorchLevel != level) {
                            _realtimeState.update {
                                it.copy(
                                    targetBrightness = 0f,
                                    smoothBrightness = 0f,
                                    currentTorchLevel = level,
                                    activeMorseTimingIndex = -1
                                )
                            }
                        }
                        withTimeoutOrNull(120L) { engineWakeChannel.receive() }
                        continue
                    }

                    val morseSequence = MorseCodeUtil.textToMorseSequence(state.morseText)
                    val timings = morseSequence.timings
                    val safeIndex = morseIndex % timings.size
                    val isLightOn = (safeIndex % 2 == 0)
                    val target = if (isLightOn) state.normalBrightness else 0.0f
                    val level = torchManager.setTorchBrightness(target)
                    currentSmooth = target
                    _realtimeState.update {
                        it.copy(
                            targetBrightness = target,
                            smoothBrightness = target,
                            currentTorchLevel = level,
                            activeMorseTimingIndex = if (isLightOn) safeIndex else -1
                        )
                    }

                    val duration = timings[safeIndex]
                    // 在当前码元剩余时间内等待；若用户调节亮度唤醒引擎则实时更新输出但不跳码元
                    val stepEndMs = SystemClock.elapsedRealtime() + duration
                    var interruptedByStateChange = false
                    while (isActive && isAppInForeground) {
                        val liveState = _uiState.value
                        val liveRt = _realtimeState.value
                        if (liveState.selectedMode != FlashlightMode.SOS || !liveState.isPowerOn || liveRt.isFlippedDown) {
                            interruptedByStateChange = true
                            break
                        }
                        if (isLightOn) {
                            val updatedTarget = liveState.normalBrightness
                            val updatedLevel = torchManager.setTorchBrightness(updatedTarget)
                            currentSmooth = updatedTarget
                            if (abs(liveRt.smoothBrightness - updatedTarget) > 0.002f || liveRt.currentTorchLevel != updatedLevel) {
                                _realtimeState.update {
                                    it.copy(
                                        targetBrightness = updatedTarget,
                                        smoothBrightness = updatedTarget,
                                        currentTorchLevel = updatedLevel
                                    )
                                }
                            }
                        }
                        val remaining = stepEndMs - SystemClock.elapsedRealtime()
                        if (remaining <= 0L) break
                        withTimeoutOrNull(remaining) { engineWakeChannel.receive() }
                    }
                    if (!interruptedByStateChange && isAppInForeground) {
                        morseIndex++
                    }
                    continue
                } else {
                    morseIndex = 0
                }

                // 2. 定格高频频闪引擎（必须先确认光敏安全提示才允许输出频闪）
                if (state.selectedMode == FlashlightMode.STROBE) {
                    windInertia = 0f
                    shakeFlywheel = 0f
                    val canStrobe = state.isPowerOn && !rt.isFlippedDown && state.hasAcknowledgedStrobeWarning && !state.showStrobeWarningDialog
                    if (!canStrobe) {
                        val level = torchManager.setTorchBrightness(0.0f)
                        currentSmooth = 0f
                        if (rt.smoothBrightness > 0f || rt.targetBrightness > 0f || rt.currentTorchLevel != level) {
                            _realtimeState.update {
                                it.copy(
                                    targetBrightness = 0.0f,
                                    smoothBrightness = 0.0f,
                                    currentTorchLevel = level
                                )
                            }
                        }
                        withTimeoutOrNull(120L) { engineWakeChannel.receive() }
                        continue
                    }

                    val hz = state.strobeHz.coerceIn(1f, 30f)
                    val halfPeriodMs = (500f / hz).toLong().coerceAtLeast(12L)
                    val targetOn = state.normalBrightness

                    val onLevel = torchManager.setTorchBrightness(targetOn)
                    currentSmooth = targetOn
                    _realtimeState.update {
                        it.copy(targetBrightness = targetOn, smoothBrightness = targetOn, currentTorchLevel = onLevel)
                    }
                    delay(halfPeriodMs)

                    if (!isAppInForeground) continue

                    val offLevel = torchManager.setTorchBrightness(0.0f)
                    currentSmooth = 0f
                    _realtimeState.update {
                        it.copy(targetBrightness = 0.0f, smoothBrightness = 0.0f, currentTorchLevel = offLevel)
                    }
                    delay(halfPeriodMs)
                    continue
                }

                // 3. 更新风能气流惯性与手摇飞轮惯性（100% 尊重用户自定义上下限阈值）
                if (state.selectedMode == FlashlightMode.WIND && state.isPowerOn && !rt.isFlippedDown) {
                    val windInput = BrightnessCalculator.calculateWindInput(
                        db = rt.windDb,
                        minDb = state.windMinDb,
                        maxDb = state.windMaxDb
                    )
                    windInertia = if (windInput > windInertia) {
                        windInertia * 0.35f + windInput * 0.65f
                    } else {
                        max(0f, windInertia - 0.025f)
                    }
                } else {
                    windInertia = 0f
                }

                if (state.selectedMode == FlashlightMode.SHAKE && state.isPowerOn && !rt.isFlippedDown) {
                    val shakeInput = BrightnessCalculator.calculateShakeInput(
                        gForce = rt.shakeGForce,
                        minG = state.shakeMinG,
                        maxG = state.shakeMaxG
                    )
                    shakeFlywheel = if (shakeInput > shakeFlywheel) {
                        shakeFlywheel * 0.4f + shakeInput * 0.6f
                    } else {
                        max(0f, shakeFlywheel - 0.012f)
                    }
                } else {
                    shakeFlywheel = 0f
                }

                // 4. 常规与传感器模式平滑插值引擎
                val rawTarget = calculateTargetBrightness(state, rt, windInertia, shakeFlywheel)

                // 按压模式衰减归零后立即复位时间戳，恢复低功耗休眠
                if (state.selectedMode == FlashlightMode.PRESS &&
                    pressTriggerElapsedMs > 0L &&
                    rawTarget <= 0.001f &&
                    currentSmooth <= 0.001f
                ) {
                    clearPressState()
                }

                // 低功耗休眠：仅当亮度完全归零且无待响应输入时进入事件可唤醒休眠
                val isIdle = currentSmooth <= 0.001f && rawTarget <= 0.001f &&
                    (!state.isPowerOn || (state.selectedMode == FlashlightMode.PRESS && pressTriggerElapsedMs == 0L) || rt.isFlippedDown)
                if (isIdle) {
                    if (rt.smoothBrightness > 0f || rt.targetBrightness > 0f || rt.currentTorchLevel != 0) {
                        currentSmooth = 0f
                        torchManager.setTorchBrightness(0f, forceImmediate = true)
                        _realtimeState.update {
                            it.copy(
                                targetBrightness = 0f,
                                smoothBrightness = 0f,
                                currentTorchLevel = 0,
                                activeMorseTimingIndex = -1
                            )
                        }
                    }
                    withTimeoutOrNull(120L) { engineWakeChannel.receive() }
                    continue
                }

                // 常规模式手动调光使用更快追踪系数，其他模式保留柔和过渡
                val lerpFactor = when {
                    state.selectedMode == FlashlightMode.NORMAL -> 0.65f
                    rawTarget > currentSmooth -> 0.35f
                    else -> 0.15f
                }
                val isSettled = abs(rawTarget - currentSmooth) < 0.004f
                currentSmooth = if (isSettled) rawTarget else currentSmooth + (rawTarget - currentSmooth) * lerpFactor

                val clampedSmooth = currentSmooth.coerceIn(0.0f, 1.0f)
                val appliedLevel = torchManager.setTorchBrightness(clampedSmooth, forceImmediate = isSettled)

                // 仅在视觉或物理档位产生实质变化时发射 realtimeState
                if (abs(rt.smoothBrightness - clampedSmooth) > 0.002f ||
                    abs(rt.targetBrightness - rawTarget) > 0.002f ||
                    rt.currentTorchLevel != appliedLevel ||
                    rt.activeMorseTimingIndex != -1
                ) {
                    _realtimeState.update {
                        it.copy(
                            targetBrightness = rawTarget,
                            smoothBrightness = clampedSmooth,
                            currentTorchLevel = appliedLevel,
                            activeMorseTimingIndex = -1
                        )
                    }
                }

                delay(16)
            }
        }
    }

    private fun calculateTargetBrightness(
        state: FlashlightUiState,
        rt: FlashlightRealtimeState,
        windInertia: Float,
        shakeFlywheel: Float
    ): Float {
        // 手机屏幕朝下盖放时：全模式自动平滑熄灭保护
        if (rt.isFlippedDown) {
            return 0.0f
        }

        return when (state.selectedMode) {
            FlashlightMode.NORMAL -> {
                if (state.isPowerOn) state.normalBrightness else 0.0f
            }
            FlashlightMode.SOLAR -> {
                if (!state.isPowerOn) return 0.0f
                BrightnessCalculator.calculateSolarTarget(
                    lux = rt.solarLux,
                    minLux = state.solarMinLux,
                    maxLux = state.solarMaxLux,
                    inverted = state.solarInverted,
                    cap = state.normalBrightness
                )
            }
            FlashlightMode.WIND -> {
                if (!state.isPowerOn) return 0.0f
                windInertia.coerceIn(0.0f, 1.0f) * state.normalBrightness
            }
            FlashlightMode.SHAKE -> {
                if (!state.isPowerOn) return 0.0f
                shakeFlywheel.coerceIn(0.0f, 1.0f) * state.normalBrightness
            }
            FlashlightMode.PRESS -> {
                if (pressTriggerElapsedMs == 0L) return 0.0f
                val elapsed = (SystemClock.elapsedRealtime() - pressTriggerElapsedMs).coerceAtLeast(0L)
                val factor = BrightnessCalculator.calculatePressPulseFactor(
                    elapsedSinceTriggerMs = elapsed,
                    holdTimeMs = state.pressHoldTimeMs,
                    decayTimeMs = state.pressDecayTimeMs
                )
                factor * state.normalBrightness
            }
            FlashlightMode.PITCH -> {
                if (!state.isPowerOn) return 0.0f
                BrightnessCalculator.calculatePitchTarget(
                    pitchAngle = rt.pitchAngle,
                    cap = state.normalBrightness
                )
            }
            FlashlightMode.COMPASS -> {
                if (!state.isPowerOn) return 0.0f
                BrightnessCalculator.calculateCompassTarget(
                    currentAzimuth = rt.azimuthAngle,
                    targetAzimuth = state.compassTargetAzimuth,
                    cap = state.normalBrightness
                )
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
        isAppInForeground = false
        stopAllSensors()
        audioBlowManager.release()
        val state = _uiState.value
        val keepAlive = state.keepTorchInBackground &&
            state.selectedMode == FlashlightMode.NORMAL &&
            state.isPowerOn &&
            !_realtimeState.value.isFlippedDown
        if (!keepAlive) {
            torchManager.turnOff()
        }
        torchManager.release()
    }
}
