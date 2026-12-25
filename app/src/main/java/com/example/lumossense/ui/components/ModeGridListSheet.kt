package com.example.lumossense.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.MoonlightCore
import com.example.lumossense.ui.theme.MoonlightGlow
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.ui.theme.TextSecondary
import com.example.lumossense.viewmodel.FlashlightMode

/**
 * 全量玩法模式通栏列表抽屉 (Mode List Sheet)
 *
 * 视觉与交互特性：
 * 1. 统一复用 [LumosBottomSheet] 容器，底部无缝融合系统导航小白条；
 * 2. 一体通栏单列流式列表，100% 完整无截断展示每项玩法描述；
 * 3. 对 [FlashlightMode.NORMAL] 根据当前设备真实硬件能力动态展示诚实说明，避免误导用户。
 */
@Composable
fun ModeGridListSheet(
    isVisible: Boolean,
    currentMode: FlashlightMode,
    isTorchSupported: Boolean,
    maxTorchStrengthLevel: Int,
    onModeSelect: (FlashlightMode) -> Unit,
    onDismiss: () -> Unit
) {
    if (!isVisible) return

    val modes = remember { FlashlightMode.entries }
    val view = LocalView.current

    LumosBottomSheet(
        title = "全部玩法模式",
        subtitle = "点选任意模式即可切换",
        badgeText = "${modes.size} 种",
        onDismiss = onDismiss
    ) {
        HorizontalDivider(
            color = DarkSurfaceVariant.copy(alpha = 0.5f),
            thickness = 0.75.dp
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
        ) {
            itemsIndexed(modes, key = { _, mode -> mode.name }) { index, mode ->
                val isSelected = (mode == currentMode)
                val icon = AppIcons.forMode(mode)
                val description = if (mode == FlashlightMode.NORMAL) {
                    when {
                        !isTorchSupported -> "点击开关或上下滑动，屏幕高亮度无级平滑补光"
                        maxTorchStrengthLevel > 8 -> "点击开关或上下滑动，支持 $maxTorchStrengthLevel 级无级平滑调光"
                        maxTorchStrengthLevel in 2..8 -> "点击开关或上下滑动，支持 $maxTorchStrengthLevel 档物理亮度调节"
                        else -> "点击开关快速启停，支持屏幕光影氛围补光"
                    }
                } else {
                    mode.description
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) MoonlightGlow.copy(alpha = 0.11f)
                            else Color.Transparent
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onModeSelect(mode)
                            onDismiss()
                        }
                        .padding(horizontal = 20.dp, vertical = 13.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MoonlightGlow.copy(alpha = 0.22f)
                                else DarkSurfaceVariant.copy(alpha = 0.50f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) MoonlightGlow.copy(alpha = 0.56f) else Color.Transparent,
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.title,
                            tint = if (isSelected) MoonlightCore else TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mode.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) MoonlightCore else TextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = description,
                            fontSize = 12.sp,
                            color = if (isSelected) TextSecondary else TextMuted,
                            lineHeight = 16.sp
                        )
                    }
                }

                if (index < modes.lastIndex) {
                    HorizontalDivider(
                        color = DarkSurfaceVariant.copy(alpha = 0.42f),
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(start = 72.dp, end = 20.dp)
                    )
                }
            }
        }
    }
}
