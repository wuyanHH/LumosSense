package com.example.lumossense.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.viewmodel.FlashlightMode

/**
 * 玩法全量工坊卡片大抽屉 (Mode Grid & List Sheet)
 *
 * 核心特性：
 * 1. 2 列全屏双排战术卡片矩阵布局；
 * 2. 选中状态弹性阻尼微缩放动画与高光金边；
 * 3. 伴随触觉反馈快速点选切换玩法模式。
 *
 * @param isVisible 是否展开底部抽屉
 * @param currentMode 当前激活的模式
 * @param onModeSelect 选中模式回调
 * @param onDismiss 关闭抽屉回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeGridListSheet(
    isVisible: Boolean,
    currentMode: FlashlightMode,
    onModeSelect: (FlashlightMode) -> Unit,
    onDismiss: () -> Unit
) {

    if (!isVisible) return

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = false
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkBackground,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        dragHandle = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(NeonGold.copy(alpha = 0.7f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🔦 全能手电筒玩法工坊",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonGold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "向上拖拉一览所有手电筒模式，随时切换使用",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(NeonGold.copy(alpha = 0.15f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "共 9 大玩法",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(FlashlightMode.values()) { mode ->
                    val isSelected = (mode == currentMode)
                    val icon = getIconForMode(mode)

                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.03f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "cardScale"
                    )

                    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                    Box(
                        modifier = Modifier
                            .scale(scale)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            NeonGold.copy(alpha = 0.22f),
                                            DarkSurface
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            DarkSurface,
                                            DarkSurfaceVariant.copy(alpha = 0.4f)
                                        )
                                    )
                                }
                            )
                            .border(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) NeonGold else DarkSurfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                onModeSelect(mode)
                                onDismiss()
                            }
                            .padding(14.dp)
                    ) {

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) NeonGold.copy(alpha = 0.25f)
                                        else DarkBackground
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) NeonGold else Color.Transparent,
                                        shape = CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = mode.title,
                                    tint = if (isSelected) NeonGold else TextMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) NeonGold else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = mode.description,
                                    fontSize = 10.sp,
                                    color = TextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 12.sp
                                )
                            }
                        }
                    }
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
