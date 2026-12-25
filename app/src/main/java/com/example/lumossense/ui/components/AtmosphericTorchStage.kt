package com.example.lumossense.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.data.preference.ScreenLightTone
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.MidnightBottom
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 原创 GPU 像素级 AGSL 体积光束与暮蓝渐层天幕着色器（Android 13+ / API 33+ 启用）
 *
 * 视觉构成：
 * 1. 纯粹单调从上到下淡淡纵向渐变夜空底色（熄灭态静谧干净，无任何悬浮亮斑或分段折角）；
 * 2. 外层广角 V 字光锥（~31.8° 斜射扩张，纵向射程随亮度平滑伸展）；
 * 3. 内层乳冰白柔雾柱（平滑微张 0.88x → 1.15x，向上丝滑消融进天幕，无任何接缝与硬边）；
 * 4. 杯口强烈柔和溢光雾晕；
 * 5. 内置 8-bit 像素抖动（dither），彻底消除大面积平滑渐变色带。
 */
private const val TORCH_BEAM_AGSL = """
    uniform float2 uResolution;
    uniform float2 uLampCenter;
    uniform float uCupHalfW;
    uniform float uVisual;
    uniform float3 uBgTop;
    uniform float3 uBgBot;
    uniform float3 uSkyColor;
    uniform float3 uWideColor;
    uniform float3 uMistColor;
    uniform float uIsOffTone;

    float ditherHash(float2 p) {
        return fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
    }

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / uResolution;
        float h = uResolution.y;

        // 1. 纯粹单调从上到下淡淡渐变夜空底色（彻底消除熄灭态亮暗斑块与分段折角）
        float bgT = pow(clamp(uv.y, 0.0, 1.0), 1.15);
        float3 bg = mix(uBgTop, uBgBot, bgT);

        if (uIsOffTone > 0.5) {
            return half4(half3(bg), 1.0);
        }

        float dx = abs(fragCoord.x - uLampCenter.x);
        float dy = uLampCenter.y - fragCoord.y; // 灯口上方为正
        float3 col = bg;

        if (uVisual > 0.002) {
            float posY = max(dy, 0.0);
            float maxBeamH = uLampCenter.y * 1.05;
            float normY = clamp(posY / max(maxBeamH, 1.0), 0.0, 1.3);

            // 光束射程随亮度伸展：低档短中程柔和铺开，满亮直抵天幕顶端
            float reach = mix(0.46, 1.18, uVisual);
            float vertFade = 1.0 - smoothstep(reach * 0.18, reach, normY);
            // 宽平滑过渡消除灯杯水平线两侧的突兀硬切线
            float bottomSoft = smoothstep(-uCupHalfW * 0.72, uCupHalfW * 0.28, dy);

            // 2. 外层广角 V 字光锥（约 31.8° 斜射扩张，tan ≈ 0.62）
            float wideHalfW = uCupHalfW * 0.96 + posY * 0.62;
            float wideSoft = max(uCupHalfW * 0.28, posY * 0.20 + uCupHalfW * 0.24);
            float wideEdge = 1.0 - smoothstep(wideHalfW - wideSoft * 0.60, wideHalfW + wideSoft * 0.95, dx);
            float wideMask = wideEdge * vertFade * bottomSoft;

            // 上半屏天幕被光锥整体柔和照亮，向灯杯下方平滑消融，左右下角保留深邃暗蓝灰剪影
            float skyVert = smoothstep(-h * 0.14, h * 0.24, dy);
            float skyGlow = (1.0 - smoothstep(0.0, 0.86, uv.y)) * skyVert * 0.56 * uVisual;
            col = mix(col, uSkyColor, clamp(skyGlow + wideMask * 0.52 * uVisual, 0.0, 0.88));
            col += uWideColor * (wideMask * (0.28 + 0.16 * (1.0 - normY)) * uVisual);

            // 3. 内层乳冰白柔雾柱（平滑微张 0.88x → 1.15x，向上丝滑消融）
            float mistHalfW = uCupHalfW * (0.88 + normY * 0.28);
            float mistSoft = max(uCupHalfW * 0.22, uCupHalfW * 0.18 + posY * 0.14);
            float mistEdge = 1.0 - smoothstep(mistHalfW - mistSoft * 0.55, mistHalfW + mistSoft * 0.90, dx);
            float mistReach = mix(0.28, 0.78, uVisual);
            float mistVert = (1.0 - smoothstep(0.08, mistReach, normY)) * smoothstep(-uCupHalfW * 0.36, uCupHalfW * 0.12, dy);
            float mistMask = mistEdge * mistVert;
            col = mix(col, uMistColor, clamp(mistMask * (0.58 * uVisual), 0.0, 0.72));

            // 4. 杯口强烈柔和的乳白溢光雾晕（消除灯杯与光柱接缝，向下平滑衰减）
            float spillDist = length(float2((fragCoord.x - uLampCenter.x) * 0.82, dy * 1.65));
            float spillVert = smoothstep(-uCupHalfW * 0.65, uCupHalfW * 0.15, dy);
            float spill = exp(-(spillDist * spillDist) / (uCupHalfW * uCupHalfW * 0.88)) * spillVert * (0.58 * uVisual);
            col += mix(uMistColor, float3(1.0, 1.0, 1.0), 0.52) * spill;
        }

        // 8-bit 像素抖动消除大面积平滑渐变色带
        col += ditherHash(fragCoord) * (1.5 / 255.0);
        return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
    }
"""

/**
 * 原创 GPU 像素级零锯齿光学玻璃灯头着色器（Android 13+ / API 33+ 启用）
 *
 * 采用解析型屏幕物理像素椭圆有符号距离场（Analytical Pixel-Exact Ellipse SDF）：
 * 1. 全程无硬分支（无 `if (r >= 0.84)`），所有轮廓均以恒定物理像素宽做 `smoothstep` 混合，彻底消除锯齿；
 * 2. 外圈精密哑光暗金属薄压环（沉稳黑曜石色阶 + 极克制微高光）；
 * 3. 内部纯净光学玻璃灯杯（熄灭态两条极细腻同心折射暗环，点亮态连续高斯白炽核心 + 柔和菲涅尔薄环）；
 * 4. 返回预乘 Alpha（half4(col * alpha, alpha)），保证边缘叠加零黑边。
 */
private const val TORCH_LENS_AGSL = """
    uniform float2 uCenter;
    uniform float2 uRadii;
    uniform float uBezelPx;
    uniform float uVisual;
    uniform float3 uWideColor;
    uniform float3 uMistColor;
    uniform float3 uLensCore;
    uniform float uIsOffTone;

    // 返回点 d 到半轴为 radii 的椭圆边界的近似真实屏幕像素有符号距离（内负外正）
    float ellipseSdfPx(float2 d, float2 radii) {
        float2 q = d / max(radii, float2(1.0));
        float f = dot(q, q) - 1.0;
        float2 grad = 2.0 * q / max(radii, float2(1.0));
        return f / max(length(grad), 1e-4);
    }

    half4 main(float2 fragCoord) {
        float2 d = fragCoord - uCenter;
        float outerSdf = ellipseSdfPx(d, uRadii);
        if (outerSdf > 2.0) {
            return half4(0.0);
        }

        float alpha = 1.0 - smoothstep(-0.6, 0.9, outerSdf);
        float activeLight = (uIsOffTone > 0.5) ? 0.0 : uVisual;
        float horizCenter = clamp(1.0 - abs(d.x) / max(uRadii.x, 1.0), 0.0, 1.0);
        float topBias = clamp(0.5 - 0.5 * (d.y / max(uRadii.y, 1.0)), 0.0, 1.0);

        // 1. 外圈精密哑光暗金属薄压环（零硬分支，水平立体过渡）
        float3 bezelCol = mix(float3(0.078, 0.098, 0.141), float3(0.153, 0.196, 0.282), horizCenter * 0.72 + topBias * 0.28);
        // 外倒角一道 1.2px 极克制的金属微高光
        float outerRimLine = 1.0 - smoothstep(0.0, 1.2, abs(outerSdf + 0.6));
        bezelCol += float3(0.24, 0.30, 0.40) * outerRimLine * (0.30 + 0.50 * horizCenter + 0.20 * topBias);
        bezelCol += uMistColor * (outerRimLine * 0.16 * activeLight * (0.35 + 0.65 * horizCenter));

        // 2. 内部纯净光学玻璃灯杯（恒定像素抗锯齿混合）
        float2 innerRadii = max(uRadii - float2(uBezelPx, uBezelPx * 0.52), float2(4.0));
        float innerSdf = ellipseSdfPx(d, innerRadii);
        float glassMask = 1.0 - smoothstep(-0.7, 0.7, innerSdf);

        // 归一化椭圆距离（连续柔和，彻底无黑斑、无水波纹）
        float er = length(d / innerRadii);

        // 熄灭态：深邃光学暗腔 + 两条极细腻像素级平滑同心折射暗环
        float3 glassCol = mix(float3(0.106, 0.133, 0.212), float3(0.043, 0.059, 0.102), smoothstep(0.0, 1.05, er));
        float r1Sdf = ellipseSdfPx(d, innerRadii * 0.72);
        float r2Sdf = ellipseSdfPx(d, innerRadii * 0.42);
        float ring1 = 1.0 - smoothstep(0.0, 1.2, abs(r1Sdf));
        float ring2 = 1.0 - smoothstep(0.0, 1.2, abs(r2Sdf));
        glassCol += float3(0.75, 0.84, 0.96) * (ring1 * 0.10 + ring2 * 0.06) * (1.0 - 0.65 * activeLight);

        // 点亮态：中心连续高斯白炽核心 + 柔和冰蓝晕染
        float wideGlow = exp(-(er * er) / 0.88);
        float midGlow = exp(-(er * er) / 0.34);
        float coreGlow = exp(-(er * er) / 0.12);
        float3 litGlass = uWideColor * (0.58 + 0.42 * wideGlow)
            + uMistColor * (midGlow * 0.72)
            + uLensCore * (coreGlow * 0.96);
        glassCol = mix(glassCol, litGlass, clamp(activeLight * (0.85 + 0.15 * wideGlow), 0.0, 1.0));

        // 玻璃内缘一道极其清透平滑的菲涅尔折射薄环（1.6px 柔宽，由正中亮白向左右平滑衰减）
        float innerFresnel = 1.0 - smoothstep(0.0, 1.6, abs(innerSdf + 0.8));
        glassCol += mix(float3(0.55, 0.66, 0.82), float3(0.95, 0.98, 1.0), activeLight)
            * innerFresnel * (0.14 + 0.42 * activeLight) * (0.25 + 0.75 * horizCenter);

        float3 col = clamp(mix(bezelCol, glassCol, glassMask), 0.0, 1.0);
        return half4(half3(col * alpha), half(alpha));
    }
"""

/**
 * 电影级冷月水晶光学配色方案
 */
private data class BeamPalette(
    val bgTop: Color,
    val bgBot: Color,
    val skyWash: Color,
    val wideBeam: Color,
    val mistColumn: Color,
    val lensCore: Color,
    val crystalRim: Color,
    val iconActive: Color,
    val dishOffCenter: Color,
    val dishOffEdge: Color
)

private fun paletteForTone(tone: ScreenLightTone): BeamPalette = when (tone) {
    ScreenLightTone.MOONLIGHT -> BeamPalette(
        bgTop = Color(0xFF2E3552),
        bgBot = Color(0xFF080B12),
        skyWash = Color(0xFF627AD0),
        wideBeam = Color(0xFF7B98F0),
        mistColumn = Color(0xFFC8DDFF),
        lensCore = Color(0xFFFFFFFF),
        crystalRim = Color(0xFFEAF4FF),
        iconActive = Color(0xFFD6E8FF),
        dishOffCenter = Color(0xFF1B2236),
        dishOffEdge = Color(0xFF0B0F1A)
    )
    ScreenLightTone.AMBER -> BeamPalette(
        bgTop = Color(0xFF382B1D),
        bgBot = Color(0xFF0A0806),
        skyWash = Color(0xFFB57A2E),
        wideBeam = Color(0xFFEBA84B),
        mistColumn = Color(0xFFFFE7BE),
        lensCore = Color(0xFFFFFDF7),
        crystalRim = Color(0xFFFFF0D4),
        iconActive = Color(0xFFFFE6BA),
        dishOffCenter = Color(0xFF2D2216),
        dishOffEdge = Color(0xFF100B07)
    )
    ScreenLightTone.RED_NIGHT -> BeamPalette(
        bgTop = Color(0xFF36191D),
        bgBot = Color(0xFF0A0607),
        skyWash = Color(0xFF9E2828),
        wideBeam = Color(0xFFE04848),
        mistColumn = Color(0xFFFFB8B8),
        lensCore = Color(0xFFFFECEC),
        crystalRim = Color(0xFFFFCCCC),
        iconActive = Color(0xFFFFC2C2),
        dishOffCenter = Color(0xFF301417),
        dishOffEdge = Color(0xFF100607)
    )
    ScreenLightTone.OFF -> BeamPalette(
        bgTop = Color(0xFF06080E),
        bgBot = Color(0xFF06080E),
        skyWash = Color.Transparent,
        wideBeam = Color.Transparent,
        mistColumn = Color.Transparent,
        lensCore = Color(0xFF566076),
        crystalRim = Color(0xFF7A87A3),
        iconActive = Color(0xFFE6EEFF),
        dishOffCenter = Color(0xFF1E2538),
        dishOffEdge = Color(0xFF0A0D16)
    )
}

/**
 * 悬浮光尘粒子数据（固定伪随机种子，零 GC）
 */
private data class DustMote(
    val xFactor: Float,
    val baseY: Float,
    val radiusDp: Float,
    val speed: Float,
    val alpha: Float
)

private val DUST_MOTES = listOf(
    DustMote(-0.10f, 0.22f, 1.0f, 0.35f, 0.28f),
    DustMote(0.05f, 0.33f, 0.9f, 0.48f, 0.24f),
    DustMote(-0.04f, 0.45f, 1.2f, 0.28f, 0.30f),
    DustMote(0.14f, 0.54f, 1.0f, 0.42f, 0.20f),
    DustMote(-0.15f, 0.62f, 0.9f, 0.46f, 0.18f),
    DustMote(0.08f, 0.70f, 1.1f, 0.31f, 0.25f),
    DustMote(-0.07f, 0.79f, 0.9f, 0.38f, 0.22f),
    DustMote(0.02f, 0.87f, 1.1f, 0.26f, 0.20f)
)

/**
 * 电影级全屏 3D 手电筒舞台（Android 13+ GPU AGSL 着色器 + 立体三环水晶灯杯 + 优雅开关动效）
 *
 * 100% 原创代码绘制，针对 Android 13+ 使用 [RuntimeShader] 单 Pass 渲染无色带体积光束与暮蓝渐层天幕；
 * Android 7~12 自动回退至优化后的双光锥 `BlurMaskFilter` 渲染管线。
 */
@Composable
fun AtmosphericTorchStage(
    isPowerOn: Boolean,
    smoothBrightness: Float,
    tone: ScreenLightTone,
    isFallbackScreenMode: Boolean,
    isPressMode: Boolean,
    pressEnergyRatio: Float = 0f,
    onTogglePower: () -> Unit,
    onPressTrigger: () -> Unit,
    lampYFraction: Float = 0.675f,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var isPressed by remember { mutableStateOf(false) }

    val palette = remember(tone) { paletteForTone(tone) }
    val showBeam = (tone != ScreenLightTone.OFF || isFallbackScreenMode) && smoothBrightness > 0.01f
    val beamIntensity = smoothBrightness.coerceIn(0f, 1f)
    // 感知亮度曲线：确保低档位清晰通透，同时完整保留 5%~100% 的细腻层次
    val visualIntensity = if (beamIntensity <= 0.01f) {
        0f
    } else {
        (0.30f + 0.70f * beamIntensity.pow(0.72f)).coerceIn(0f, 1f)
    }

    var dustProgress by remember { mutableFloatStateOf(0f) }
    val needsFrameClock = showBeam && beamIntensity > 0.02f && !isFallbackScreenMode
    LaunchedEffect(needsFrameClock) {
        if (!needsFrameClock) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    dustProgress = (dustProgress + dt / 12f) % 1f
                }
                lastNanos = now
            }
        }
    }

    val isSwitchLit = showBeam || (isPowerOn && !isPressMode)
    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "torchButtonScale"
    )
    // 按压模式充能圆环平滑弹簧过渡（消除点击瞬间突兀跳变，与松手衰减同样丝滑）
    val animatedPressProgress by animateFloatAsState(
        targetValue = pressEnergyRatio.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pressEnergyRingProgress"
    )

    // Android 13+ (API 33+) 启用原生 GPU AGSL RuntimeShader（天幕光束 + 3D 光学玻璃透镜）
    val agslHolder = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(TORCH_BEAM_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val lensAgslHolder = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(TORCH_LENS_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val agslPaint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }
    val lensAgslPaint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }
    val wideBlurPaint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }
    val mistBlurPaint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }
    val lensGlowPaint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }
    val beamNativePath = remember { AndroidPath() }
    val mistNativePath = remember { AndroidPath() }
    val bodyPath = remember { Path() }
    val cupWallPath = remember { Path() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val stageW = constraints.maxWidth.toFloat()
        val stageH = constraints.maxHeight.toFloat()
        val lampY = stageH * lampYFraction
        // 优雅修长的低俯角手电筒比例
        val cupW = stageW * 0.370f
        val cupH = cupW * 0.155f
        val buttonCenterY = lampY + cupW * 0.45f
        val hitSizeDp = if (isPressMode) 140.dp else 108.dp
        val hitSizePx = with(density) { hitSizeDp.toPx() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cupHalfW = cupW / 2f

            // 1. 天幕背景与体积光束
            if (isFallbackScreenMode && smoothBrightness > 0.01f) {
                val baseColor = if (tone == ScreenLightTone.OFF) Color(0xFFDDEBFF) else palette.mistColumn
                drawRect(color = baseColor.copy(alpha = (smoothBrightness * 0.88f).coerceIn(0f, 0.92f)))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslHolder != null) {
                agslHolder.setFloatUniform("uResolution", w, h)
                agslHolder.setFloatUniform("uLampCenter", cx, lampY)
                agslHolder.setFloatUniform("uCupHalfW", cupHalfW)
                agslHolder.setFloatUniform("uVisual", if (showBeam) visualIntensity else 0f)
                agslHolder.setFloatUniform("uBgTop", palette.bgTop.red, palette.bgTop.green, palette.bgTop.blue)
                agslHolder.setFloatUniform("uBgBot", palette.bgBot.red, palette.bgBot.green, palette.bgBot.blue)
                agslHolder.setFloatUniform("uSkyColor", palette.skyWash.red, palette.skyWash.green, palette.skyWash.blue)
                agslHolder.setFloatUniform("uWideColor", palette.wideBeam.red, palette.wideBeam.green, palette.wideBeam.blue)
                agslHolder.setFloatUniform("uMistColor", palette.mistColumn.red, palette.mistColumn.green, palette.mistColumn.blue)
                agslHolder.setFloatUniform("uIsOffTone", if (tone == ScreenLightTone.OFF) 1f else 0f)
                agslPaint.shader = agslHolder
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawRect(0f, 0f, w, h, agslPaint)
                }
            } else {
                // Android 7~12 平滑回退管线
                drawFallbackBackgroundAndBeam(
                    cx = cx,
                    lampY = lampY,
                    cupW = cupW,
                    w = w,
                    h = h,
                    showBeam = showBeam,
                    visualIntensity = visualIntensity,
                    palette = palette,
                    wideBlurPaint = wideBlurPaint,
                    mistBlurPaint = mistBlurPaint,
                    beamNativePath = beamNativePath,
                    mistNativePath = mistNativePath
                )
            }

            // 2. 光束内极细克制悬浮微星尘（固定高度区间，与亮度解耦消除调光闪烁）
            if (showBeam && !isFallbackScreenMode && visualIntensity > 0.08f) {
                val fixedTopY = (lampY - h * 0.42f).coerceAtLeast(0f)
                val fixedBottomY = (lampY - h * 0.06f).coerceAtLeast(fixedTopY + 1f)
                val fixedSpan = fixedBottomY - fixedTopY
                for (mote in DUST_MOTES) {
                    val yNorm = (mote.baseY - dustProgress * mote.speed + 2f) % 1f
                    val py = fixedTopY + yNorm * fixedSpan
                    val spreadW = cupW * (0.56f + (1f - yNorm) * 0.42f)
                    val sway = sin((dustProgress * 2.0 * Math.PI + mote.baseY * 6.0)).toFloat() * 4.dp.toPx()
                    val px = cx + mote.xFactor * spreadW + sway
                    val edgeFade = sin(yNorm * Math.PI).toFloat().coerceIn(0f, 1f)
                    val moteAlpha = (mote.alpha * visualIntensity * edgeFade).coerceIn(0f, 1f)
                    val coreRadius = mote.radiusDp.dp.toPx()
                    // 双层柔和星光点：外层柔晕 + 中心微亮核心
                    drawCircle(
                        color = palette.lensCore.copy(alpha = moteAlpha * 0.25f),
                        radius = coreRadius * 2.2f,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = palette.lensCore.copy(alpha = moteAlpha),
                        radius = coreRadius,
                        center = Offset(px, py)
                    )
                }
            }

            // 3. 丝绒暗蓝黑流线微收筒身 + CNC 暗金属灯头外壁 + AGSL 3D 光学微凸透镜 + 精致开关与平滑按压环
            drawCrystalTorchAssembly(
                cx = cx,
                lampY = lampY,
                cupW = cupW,
                cupH = cupH,
                bottomY = h,
                buttonCenterY = buttonCenterY,
                buttonScale = buttonScale,
                pressEnergyRatio = animatedPressProgress,
                visualIntensity = visualIntensity,
                showBeam = showBeam,
                isSwitchLit = isSwitchLit,
                isPressMode = isPressMode,
                isOffTone = (tone == ScreenLightTone.OFF),
                palette = palette,
                bodyPath = bodyPath,
                cupWallPath = cupWallPath,
                lensGlowPaint = lensGlowPaint,
                lensAgslHolder = lensAgslHolder,
                lensAgslPaint = lensAgslPaint
            )
        }

        // 中央克制精致电源 / 按压图标（熄灭态静谧暗灰白，点亮态清澈冰蓝白）
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = ((stageW - with(density) { 40.dp.toPx() }) / 2f).roundToInt(),
                        y = (buttonCenterY - with(density) { 20.dp.toPx() }).roundToInt()
                    )
                }
                .size(40.dp)
        ) {
            Icon(
                imageVector = if (isPressMode) AppIcons.Press else AppIcons.Power,
                contentDescription = if (isPressMode) "按压充能" else "手电开关",
                tint = if (isSwitchLit) palette.iconActive else Color.White.copy(alpha = 0.30f),
                modifier = Modifier
                    .size(20.dp)
                    .scale(buttonScale)
            )
        }

        // 盲操触控热区
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = ((stageW - hitSizePx) / 2f).roundToInt(),
                        y = (buttonCenterY - hitSizePx / 2f).roundToInt()
                    )
                }
                .size(hitSizeDp)
                .pointerInput(isPressMode) {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            if (isPressMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPressTrigger()
                            }
                            try {
                                tryAwaitRelease()
                            } finally {
                                isPressed = false
                            }
                        },
                        onTap = {
                            if (!isPressMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTogglePower()
                            }
                        }
                    )
                }
        )
    }
}

/**
 * Android 7~12 兼容性回退管线（暮蓝渐层背景 + 双光锥 BlurMaskFilter）
 */
private fun DrawScope.drawFallbackBackgroundAndBeam(
    cx: Float,
    lampY: Float,
    cupW: Float,
    w: Float,
    h: Float,
    showBeam: Boolean,
    visualIntensity: Float,
    palette: BeamPalette,
    wideBlurPaint: AndroidPaint,
    mistBlurPaint: AndroidPaint,
    beamNativePath: AndroidPath,
    mistNativePath: AndroidPath
) {
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to palette.bgTop,
            0.92f to palette.bgBot,
            1.0f to MidnightBottom
        )
    )
    if (!showBeam) return

    val cupHalfW = cupW / 2f
    val reachTopY = (lampY * (1f - (0.58f + 0.48f * visualIntensity))).coerceAtLeast(-50f)

    wideBlurPaint.maskFilter = BlurMaskFilter(38.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
    wideBlurPaint.shader = LinearGradient(
        cx, lampY, cx, reachTopY,
        intArrayOf(
            palette.wideBeam.copy(alpha = (visualIntensity * 0.78f).coerceIn(0f, 0.84f)).toArgb(),
            palette.skyWash.copy(alpha = (visualIntensity * 0.62f).coerceIn(0f, 0.68f)).toArgb(),
            palette.skyWash.copy(alpha = (visualIntensity * 0.30f).coerceIn(0f, 0.38f)).toArgb()
        ),
        floatArrayOf(0f, 0.45f, 1f),
        Shader.TileMode.CLAMP
    )
    val wingTopY = (lampY - w * 0.68f).coerceAtLeast(reachTopY)
    beamNativePath.reset()
    beamNativePath.moveTo(cx - cupHalfW * 0.92f, lampY - 2.dp.toPx())
    beamNativePath.lineTo(-w * 0.08f, wingTopY)
    beamNativePath.lineTo(-w * 0.08f, reachTopY)
    beamNativePath.lineTo(w * 1.08f, reachTopY)
    beamNativePath.lineTo(w * 1.08f, wingTopY)
    beamNativePath.lineTo(cx + cupHalfW * 0.92f, lampY - 2.dp.toPx())
    beamNativePath.close()

    val mistTopY = (lampY - h * (0.34f + 0.24f * visualIntensity)).coerceAtLeast(0f)
    mistBlurPaint.maskFilter = BlurMaskFilter(24.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
    mistBlurPaint.shader = LinearGradient(
        cx, lampY, cx, mistTopY,
        intArrayOf(
            palette.mistColumn.copy(alpha = (visualIntensity * 0.86f).coerceIn(0f, 0.90f)).toArgb(),
            palette.mistColumn.copy(alpha = (visualIntensity * 0.50f).coerceIn(0f, 0.56f)).toArgb(),
            Color.Transparent.toArgb()
        ),
        floatArrayOf(0f, 0.45f, 1f),
        Shader.TileMode.CLAMP
    )
    mistNativePath.reset()
    mistNativePath.moveTo(cx - cupHalfW * 0.86f, lampY - 1.dp.toPx())
    mistNativePath.lineTo(cx - cupHalfW * 1.38f, mistTopY)
    mistNativePath.lineTo(cx + cupHalfW * 1.38f, mistTopY)
    mistNativePath.lineTo(cx + cupHalfW * 0.86f, lampY - 1.dp.toPx())
    mistNativePath.close()

    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.drawPath(beamNativePath, wideBlurPaint)
        canvas.nativeCanvas.drawPath(mistNativePath, mistBlurPaint)
    }
}

/**
 * 3D 光学玻璃微凸透镜 + CNC 哑光暗金属灯头 + 丝绒微收筒身 + 精致开关与平滑按压储能外环
 */
private fun DrawScope.drawCrystalTorchAssembly(
    cx: Float,
    lampY: Float,
    cupW: Float,
    cupH: Float,
    bottomY: Float,
    buttonCenterY: Float,
    buttonScale: Float,
    pressEnergyRatio: Float,
    visualIntensity: Float,
    showBeam: Boolean,
    isSwitchLit: Boolean,
    isPressMode: Boolean,
    isOffTone: Boolean,
    palette: BeamPalette,
    bodyPath: Path,
    cupWallPath: Path,
    lensGlowPaint: AndroidPaint,
    lensAgslHolder: RuntimeShader?,
    lensAgslPaint: AndroidPaint
) {
    val cupHalfW = cupW / 2f
    val cupHalfH = cupH / 2f
    // 精致暗金属黑曜石短台阶外壳
    val glassWallH = 6.0.dp.toPx()
    // 筒身上缘自然内嵌在灯头圆柱底弧之后，彻底消除水平硬切缝与空隙
    val bodyTopY = lampY + glassWallH * 0.50f
    val meltEndY = (buttonCenterY + 86.dp.toPx()).coerceAtMost(bottomY)
    val bodyTopHalfW = cupHalfW * 0.985f
    val bodyBotHalfW = cupHalfW * 0.72f

    // 1. 丝绒暗蓝黑流线微收筒身（上段平直微弧承接灯头，中下段柔和收窄融进深空底色）
    bodyPath.reset()
    bodyPath.moveTo(cx - bodyTopHalfW, bodyTopY)
    bodyPath.lineTo(cx + bodyTopHalfW, bodyTopY)
    bodyPath.cubicTo(
        cx + bodyTopHalfW, bodyTopY + (meltEndY - bodyTopY) * 0.30f,
        cx + bodyBotHalfW, bodyTopY + (meltEndY - bodyTopY) * 0.68f,
        cx + bodyBotHalfW * 0.90f, meltEndY
    )
    bodyPath.lineTo(cx - bodyBotHalfW * 0.90f, meltEndY)
    bodyPath.cubicTo(
        cx - bodyBotHalfW, bodyTopY + (meltEndY - bodyTopY) * 0.68f,
        cx - bodyTopHalfW, bodyTopY + (meltEndY - bodyTopY) * 0.30f,
        cx - bodyTopHalfW, bodyTopY
    )
    bodyPath.close()

    drawPath(
        path = bodyPath,
        brush = Brush.horizontalGradient(
            0.0f to Color(0xFF0A0D16),
            0.22f to Color(0xFF131826),
            0.48f to if (showBeam) Color(0xFF1E263A) else Color(0xFF171D2D),
            0.78f to Color(0xFF101421),
            1.0f to Color(0xFF080A12),
            startX = cx - cupHalfW,
            endX = cx + cupHalfW
        )
    )

    clipPath(bodyPath) {
        if (showBeam) {
            // 灯头下沿向筒身颈部投射柔和径向倒影溢光，使灯头与筒身真实一体
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.wideBeam.copy(alpha = visualIntensity * 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(cx, lampY + glassWallH + cupHalfH * 0.6f),
                    radius = cupHalfW * 1.18f
                ),
                radius = cupHalfW * 1.18f,
                center = Offset(cx, lampY + glassWallH + cupHalfH * 0.6f)
            )
        }
        // 灯头正下方 2 道极淡暗微纹
        val grooveStartY = lampY + glassWallH + cupHalfH * 0.85f
        for (i in 0..1) {
            val ry = grooveStartY + 3.dp.toPx() + i * 4.5.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    0.5f to Color.Black.copy(alpha = 0.36f),
                    1.0f to Color.Transparent,
                    startX = cx - cupHalfW,
                    endX = cx + cupHalfW
                ),
                start = Offset(cx - cupHalfW, ry),
                end = Offset(cx + cupHalfW, ry),
                strokeWidth = 0.85.dp.toPx()
            )
        }
    }

    // 深沉暗金属黑曜石水平渐变（绝不通体发蓝白，将亮光聚焦回内部凹腔）
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.34f to Color(0xFF0A0D16).copy(alpha = 0.24f),
            0.72f to palette.bgBot.copy(alpha = 0.86f),
            1.0f to palette.bgBot,
            startY = bodyTopY,
            endY = meltEndY
        )
    )

    // 2. 完整闭合的暗金属立体圆柱灯头侧壁（弧形底缘自然向下凸出包住筒身上沿）
    cupWallPath.reset()
    cupWallPath.moveTo(cx - cupHalfW, lampY)
    cupWallPath.lineTo(cx - cupHalfW, lampY + glassWallH)
    cupWallPath.arcTo(
        rect = Rect(
            left = cx - cupHalfW,
            top = lampY + glassWallH - cupHalfH,
            right = cx + cupHalfW,
            bottom = lampY + glassWallH + cupHalfH
        ),
        startAngleDegrees = 180f,
        sweepAngleDegrees = -180f,
        forceMoveTo = false
    )
    cupWallPath.lineTo(cx + cupHalfW, lampY)
    cupWallPath.close()

    drawPath(
        path = cupWallPath,
        brush = Brush.horizontalGradient(
            0.0f to (if (showBeam) Color(0xFF101522) else Color(0xFF0C101A)),
            0.22f to (if (showBeam) Color(0xFF202B42) else Color(0xFF192032)),
            0.50f to (if (showBeam) Color(0xFF334466) else Color(0xFF252F47)),
            0.78f to (if (showBeam) Color(0xFF202B42) else Color(0xFF192032)),
            1.0f to (if (showBeam) Color(0xFF0E131F) else Color(0xFF0B0E17)),
            startX = cx - cupHalfW,
            endX = cx + cupHalfW
        )
    )

    // 在圆柱侧壁内：底部平滑压暗融进筒身，保持机身极致简洁流畅
    clipPath(cupWallPath) {
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.55f to Color(0xFF090C14).copy(alpha = 0.45f),
                1.0f to Color(0xFF090C14).copy(alpha = 0.92f),
                startY = lampY,
                endY = lampY + glassWallH + cupHalfH
            ),
            topLeft = Offset(cx - cupHalfW, lampY),
            size = Size(cupW, glassWallH + cupHalfH)
        )
    }

    // 3. 零锯齿物理像素 SDF 光学玻璃灯头 + 哑光暗金属薄压环
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensAgslHolder != null) {
        lensAgslHolder.setFloatUniform("uCenter", cx, lampY)
        lensAgslHolder.setFloatUniform("uRadii", cupHalfW, cupHalfH)
        lensAgslHolder.setFloatUniform("uBezelPx", 3.2.dp.toPx())
        lensAgslHolder.setFloatUniform("uVisual", if (showBeam) visualIntensity else 0f)
        lensAgslHolder.setFloatUniform("uWideColor", palette.wideBeam.red, palette.wideBeam.green, palette.wideBeam.blue)
        lensAgslHolder.setFloatUniform("uMistColor", palette.mistColumn.red, palette.mistColumn.green, palette.mistColumn.blue)
        lensAgslHolder.setFloatUniform("uLensCore", palette.lensCore.red, palette.lensCore.green, palette.lensCore.blue)
        lensAgslHolder.setFloatUniform("uIsOffTone", if (isOffTone) 1f else 0f)
        lensAgslPaint.shader = lensAgslHolder
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawRect(
                cx - cupHalfW - 3f,
                lampY - cupHalfH - 3f,
                cx + cupHalfW + 3f,
                lampY + cupHalfH + 3f,
                lensAgslPaint
            )
        }
    } else {
        // Android 7~12 兼容性回退：低俯角暗金属薄压环 + 纯净无黑斑光学玻璃光核
        drawOval(
            brush = Brush.horizontalGradient(
                0.0f to Color(0xFF141924),
                0.50f to Color(0xFF273248),
                1.0f to Color(0xFF141924),
                startX = cx - cupHalfW,
                endX = cx + cupHalfW
            ),
            topLeft = Offset(cx - cupHalfW, lampY - cupHalfH),
            size = Size(cupW, cupH)
        )

        val bezelPx = 3.2.dp.toPx()
        val innerHalfW = (cupHalfW - bezelPx).coerceAtLeast(4f)
        val innerHalfH = (cupHalfH - bezelPx * 0.52f).coerceAtLeast(2f)
        val innerW = innerHalfW * 2f
        val innerH = innerHalfH * 2f
        val ovalAspectY = (innerH / innerW).coerceAtLeast(0.05f)

        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            nc.save()
            nc.scale(1f, ovalAspectY, cx, lampY)
            lensGlowPaint.maskFilter = null
            lensGlowPaint.shader = RadialGradient(
                cx, lampY,
                innerHalfW,
                if (showBeam) {
                    intArrayOf(
                        palette.lensCore.toArgb(),
                        palette.mistColumn.toArgb(),
                        palette.wideBeam.toArgb()
                    )
                } else {
                    intArrayOf(
                        palette.dishOffCenter.toArgb(),
                        palette.dishOffEdge.toArgb()
                    )
                },
                if (showBeam) floatArrayOf(0f, 0.52f, 1f) else floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            nc.drawCircle(cx, lampY, innerHalfW, lensGlowPaint)
            nc.restore()
        }

        if (!showBeam) {
            drawOval(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = Offset(cx - innerHalfW * 0.72f, lampY - innerHalfH * 0.72f),
                size = Size(innerW * 0.72f, innerH * 0.72f),
                style = Stroke(width = 0.75.dp.toPx())
            )
            drawOval(
                color = Color.White.copy(alpha = 0.06f),
                topLeft = Offset(cx - innerHalfW * 0.42f, lampY - innerHalfH * 0.42f),
                size = Size(innerW * 0.42f, innerH * 0.42f),
                style = Stroke(width = 0.7.dp.toPx())
            )
        }
        drawOval(
            brush = Brush.horizontalGradient(
                0.0f to Color.White.copy(alpha = 0.12f),
                0.5f to Color.White.copy(alpha = if (showBeam) 0.56f else 0.24f),
                1.0f to Color.White.copy(alpha = 0.12f),
                startX = cx - innerHalfW,
                endX = cx + innerHalfW
            ),
            topLeft = Offset(cx - innerHalfW, lampY - innerHalfH),
            size = Size(innerW, innerH),
            style = Stroke(width = 0.85.dp.toPx())
        )
    }

    // 5. 精致开关底座与按压模式完整储能轨道圆环
    val btnR = 18.dp.toPx() * buttonScale
    if (isSwitchLit) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.wideBeam.copy(alpha = (0.36f * visualIntensity + 0.14f).coerceIn(0f, 0.50f)),
                    Color.Transparent
                ),
                center = Offset(cx, buttonCenterY),
                radius = btnR * 1.9f
            ),
            radius = btnR * 1.9f,
            center = Offset(cx, buttonCenterY)
        )
    }

    if (isSwitchLit || isPressMode) {
        drawCircle(
            color = Color(0xFF0A0F1B).copy(alpha = 0.86f),
            radius = btnR,
            center = Offset(cx, buttonCenterY)
        )
    }

    if (isPressMode) {
        val ringR = btnR + 3.5.dp.toPx()
        // 完整闭合的极淡暗底轨道圆环（熄灭与点亮态均保持形态完整清晰）
        drawCircle(
            color = Color.White.copy(alpha = if (isSwitchLit) 0.16f else 0.11f),
            radius = ringR,
            center = Offset(cx, buttonCenterY),
            style = Stroke(width = 1.6.dp.toPx())
        )
        // 使用独立满量程 pressEnergyRatio 驱动储能进度弧（按 1 下 130°、2 下 260°、3 下满圈 360°）
        val pressProgress = pressEnergyRatio.coerceIn(0f, 1f)
        if (pressProgress > 0.005f) {
            val ringAlpha = (pressProgress * 3.5f).coerceIn(0f, 0.94f)
            val sweep = 360f * pressProgress
            val arcTopLeft = Offset(cx - ringR, buttonCenterY - ringR)
            val arcSize = Size(ringR * 2f, ringR * 2f)
            drawArc(
                color = palette.wideBeam.copy(alpha = ringAlpha * 0.28f),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = palette.crystalRim.copy(alpha = ringAlpha),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * 随亮度高低上下移动的双弧光波亮度指示器（默认 100% 隐藏，仅在滑动调光时淡入）
 *
 * - **上限虚线弧**：当亮度 < 96% 时于 100% 天花板位置柔和显示一条纯白虚线弧；
 * - **实线升降弧**：随亮度高低平滑上下移动并舒展弧宽，右端附纤细太阳图标；
 * - **双行语义微标**：清晰提示「调节亮度 · 第 x/y 档」或「设置最大亮度上限」与百分比。
 */
@Composable
fun BeamWaveArcIndicator(
    visible: Boolean,
    valueRatio: Float,
    hintLabel: String,
    displayText: String,
    lampYFraction: Float = 0.675f,
    modifier: Modifier = Modifier
) {
    val animatedRatio by animateFloatAsState(
        targetValue = valueRatio.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "waveArcRatio"
    )
    val density = LocalDensity.current
    val arcPath = remember { Path() }
    val maxArcPath = remember { Path() }
    val dashEffect = remember(density) {
        with(density) {
            PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 4.5.dp.toPx()), 0f)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(320)),
        modifier = modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val stageW = constraints.maxWidth.toFloat()
            val stageH = constraints.maxHeight.toFloat()
            val lampY = stageH * lampYFraction
            val minY = lampY - with(density) { 58.dp.toPx() }
            val maxY = stageH * 0.21f
            val arcBaseY = minY + (maxY - minY) * animatedRatio
            val arcWidthFraction = 0.44f + animatedRatio * 0.30f
            val arcWidthPx = stageW * arcWidthFraction
            val startX = (stageW - arcWidthPx) / 2f
            val endX = startX + arcWidthPx
            val archHeight = with(density) { 26.dp.toPx() }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val steps = 40

                // 1. 100% 满亮上限虚线弧（未满亮时提供直觉标尺参照）
                if (animatedRatio < 0.96f) {
                    val maxWidthPx = stageW * 0.74f
                    val mStartX = (stageW - maxWidthPx) / 2f
                    val mEndX = mStartX + maxWidthPx
                    maxArcPath.reset()
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val x = mStartX + (mEndX - mStartX) * t
                        val y = maxY - sin(t * Math.PI).toFloat() * archHeight
                        if (i == 0) maxArcPath.moveTo(x, y) else maxArcPath.lineTo(x, y)
                    }
                    drawPath(
                        path = maxArcPath,
                        color = Color.White.copy(alpha = 0.38f),
                        style = Stroke(
                            width = 1.0.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = dashEffect
                        )
                    )
                }

                // 2. 当前亮度实线升降光波弧
                fun pointOnArc(t: Float): Offset {
                    val x = startX + (endX - startX) * t
                    val y = arcBaseY - sin(t * Math.PI).toFloat() * archHeight
                    return Offset(x, y)
                }

                arcPath.reset()
                for (i in 0..steps) {
                    val p = pointOnArc(i / steps.toFloat())
                    if (i == 0) arcPath.moveTo(p.x, p.y) else arcPath.lineTo(p.x, p.y)
                }
                drawPath(
                    path = arcPath,
                    brush = Brush.horizontalGradient(
                        0.0f to Color.White.copy(alpha = 0.22f),
                        0.18f to Color.White.copy(alpha = 0.78f),
                        0.5f to Color.White.copy(alpha = 0.94f),
                        0.82f to Color.White.copy(alpha = 0.78f),
                        1.0f to Color.White.copy(alpha = 0.36f),
                        startX = startX,
                        endX = endX
                    ),
                    style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
                )

                // 3. 右端延续切线方向的纤细太阳图标
                val sunCenter = Offset(endX + 12.dp.toPx(), arcBaseY + 3.dp.toPx())
                val sunR = 3.3.dp.toPx()
                val sunColor = Color.White.copy(alpha = if (animatedRatio > 0.05f) 0.92f else 0.45f)
                drawCircle(
                    color = sunColor,
                    radius = sunR,
                    center = sunCenter,
                    style = Stroke(width = 1.05.dp.toPx())
                )
                for (k in 0 until 8) {
                    val rad = Math.toRadians((k * 45).toDouble())
                    val cosR = cos(rad).toFloat()
                    val sinR = sin(rad).toFloat()
                    drawLine(
                        color = sunColor,
                        start = Offset(
                            sunCenter.x + (sunR + 1.8.dp.toPx()) * cosR,
                            sunCenter.y + (sunR + 1.8.dp.toPx()) * sinR
                        ),
                        end = Offset(
                            sunCenter.x + (sunR + 3.8.dp.toPx()) * cosR,
                            sunCenter.y + (sunR + 3.8.dp.toPx()) * sinR
                        ),
                        strokeWidth = 1.05.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 双行极简语义提示微标
            val badgeY = (arcBaseY - archHeight + with(density) { 14.dp.toPx() }).roundToInt()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(x = 0, y = badgeY) }
                    .size(width = maxWidth, height = 42.dp)
            ) {
                Text(
                    text = hintLabel,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.74f),
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.4.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = displayText,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.96f),
                        fontFeatureSettings = "tnum",
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.6.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
