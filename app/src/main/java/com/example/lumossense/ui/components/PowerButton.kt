package com.example.lumossense.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.AmberOrange
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import kotlin.math.roundToInt

/**
 * 紧凑型仪器控制台电源开关胶囊
 *
 * 专用于 [COMPASS] 与 [PITCH] 模式置于仪表盘下方，彻底解除中心遮挡。
 */
@Composable
fun CompactInstrumentPowerButton(
    isPowerOn: Boolean,
    smoothBrightness: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLit = smoothBrightness > 0.05f
    val percent = (smoothBrightness * 100f).roundToInt()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(
                if (isLit) {
                    Brush.horizontalGradient(listOf(NeonGold, AmberOrange))
                } else {
                    Brush.horizontalGradient(listOf(DarkSurfaceVariant, DarkSurface))
                }
            )
            .border(
                width = 1.dp,
                color = if (isLit) NeonGold else DarkSurfaceVariant,
                shape = CircleShape
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 24.dp, vertical = 11.dp)
    ) {
        Icon(
            imageVector = AppIcons.Power,
            contentDescription = "电源开关",
            tint = if (isLit) DarkBackground else if (isPowerOn) NeonGold else TextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = when {
                isLit -> "照明中 · $percent%"
                isPowerOn -> "待机等待触发"
                else -> "点击开启手电"
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isLit) DarkBackground else TextPrimary
        )
    }
}
