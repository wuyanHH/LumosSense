package com.example.lumossense.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.ui.theme.TextSecondary
import com.example.lumossense.viewmodel.FlashlightMode

/**
 * 底部模式横向导航栏与上滑工坊把手
 *
 * 交互细节：
 * 1. 横向边缘到边缘流畅滚动，选中模式变化时自动平滑滚入视口；
 * 2. 上滑把手加入单次触发防抖，避免一次上滑重复震动；
 * 3. 适配底部手势导航栏安全区 ([navigationBarsPadding])。
 */
@Composable
fun ModeNavigationBar(
    selectedMode: FlashlightMode,
    onSelectMode: (FlashlightMode) -> Unit,
    onOpenFullSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = remember { FlashlightMode.entries }
    val listState = rememberLazyListState()
    val view = LocalView.current

    LaunchedEffect(selectedMode) {
        val targetIndex = modes.indexOf(selectedMode)
        if (targetIndex >= 0) {
            listState.animateScrollToItem(index = targetIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .pointerInput(Unit) {
                var accumulatedDrag = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        accumulatedDrag = 0f
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (!triggered && accumulatedDrag < -28f) {
                            triggered = true
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenFullSheet()
                        }
                    }
                )
            }
    ) {
        // 极简上滑把手区（支持点击或上滑展开全部玩法）
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpenFullSheet()
                }
                .padding(top = 8.dp, bottom = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 34.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(TextMuted.copy(alpha = 0.45f))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "上滑查看全部 ${modes.size} 种玩法",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = TextMuted
            )
        }

        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(modes, key = { it.name }) { mode ->
                val isSelected = (mode == selectedMode)
                val icon = AppIcons.forMode(mode)

                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) NeonGold.copy(alpha = 0.14f) else DarkSurface,
                    animationSpec = tween(180),
                    label = "navBg"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) NeonGold.copy(alpha = 0.85f) else DarkSurfaceVariant.copy(alpha = 0.65f),
                    animationSpec = tween(180),
                    label = "navBorder"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) NeonGold else TextSecondary,
                    animationSpec = tween(180),
                    label = "navIcon"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .widthIn(min = 76.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .border(
                            width = if (isSelected) 1.25.dp else 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            if (!isSelected) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectMode(mode)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.title,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = mode.title,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) TextPrimary else TextMuted
                    )
                }
            }
        }
    }
}
