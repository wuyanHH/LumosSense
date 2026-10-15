package com.example.lumossense.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.viewmodel.FlashlightMode

/**
 * 底部极简模式横向导航指示器与上滑抽屉把手
 *
 * 核心交互：
 * 1. 横向滚动一键切换 9 大模式；
 * 2. 向上拖拽手势触发全量玩法卡片大抽屉；
 * 3. 伴随系统级触觉震动反馈。
 *
 * @param selectedMode 当前选中的玩法模式
 * @param onSelectMode 模式切换回调
 * @param onOpenFullSheet 展开全量工坊抽屉回调
 */
@Composable
fun ModeNavigationBar(
    selectedMode: FlashlightMode,
    onSelectMode: (FlashlightMode) -> Unit,
    onOpenFullSheet: () -> Unit,
    modifier: Modifier = Modifier
) {

    val modes = FlashlightMode.values()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -12f) {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onOpenFullSheet()
                    }
                }
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .clickable {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    onOpenFullSheet()
                }
                .padding(top = 8.dp, bottom = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(NeonGold.copy(alpha = 0.6f))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "▲ 向上拖拉展开全量玩法",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = NeonGold.copy(alpha = 0.85f)
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            items(modes) { mode ->
                val isSelected = (mode == selectedMode)
                val icon = getIconForMode(mode)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isSelected) DarkSurfaceVariant else DarkSurface)
                        .border(
                            width = if (isSelected) 1.5.dp else 0.dp,
                            color = if (isSelected) NeonGold else DarkSurfaceVariant,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            onSelectMode(mode)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.title,
                        tint = if (isSelected) NeonGold else TextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = mode.title,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) TextPrimary else TextMuted
                    )
                }
            }
        }
    }
}


private fun getIconForMode(mode: FlashlightMode): ImageVector {
    return when (mode) {
        FlashlightMode.NORMAL -> AppIcons.FlashlightOn
        FlashlightMode.SOLAR -> AppIcons.Solar
        FlashlightMode.WIND -> AppIcons.Wind
        FlashlightMode.SHAKE -> AppIcons.Shake
        FlashlightMode.PRESS -> AppIcons.Press
        FlashlightMode.PITCH -> AppIcons.Pitch
        FlashlightMode.COMPASS -> AppIcons.Compass
        FlashlightMode.SOS -> AppIcons.SOS
        FlashlightMode.STROBE -> AppIcons.Strobe
    }
}
