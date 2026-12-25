package com.example.lumossense.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.ui.theme.TextSecondary

/**
 * 统一底部抽屉极简拖动把手
 */
@Composable
fun SheetDragHandle() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(TextMuted.copy(alpha = 0.42f))
        )
    }
}

/**
 * 底部抽屉内部内容弹性入场动画容器
 */
@Composable
fun AnimatedSheetContent(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(tween(200)) + slideInVertically(
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialOffsetY = { it / 14 }
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * 统一弹簧缩放淡入对话框外壳（彻底告别弹窗生硬闪现）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimatedDialogCard(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
            ),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.94f, animationSpec = tween(140))
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(DarkSurface)
                    .border(1.dp, DarkSurfaceVariant, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                content = content
            )
        }
    }
}

/**
 * 弹窗/抽屉统一黑金圆形图标徽章
 */
@Composable
fun SheetIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(NeonGold.copy(alpha = 0.12f))
            .border(1.dp, NeonGold.copy(alpha = 0.3f), CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NeonGold,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * 弹窗/抽屉统一圆形关闭按钮
 */
@Composable
fun SheetCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(DarkSurfaceVariant.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = AppIcons.Close,
            contentDescription = "关闭",
            tint = TextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * 扁平通栏分区（极细分隔线 + 微色差平铺，摒弃多层嵌套边框）
 */
@Composable
fun SettingsFlatSection(
    title: String,
    trailingAction: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    HorizontalDivider(
        color = DarkSurfaceVariant.copy(alpha = 0.55f),
        thickness = 0.75.dp
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBackground.copy(alpha = 0.24f))
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMuted,
                letterSpacing = 0.6.sp,
                modifier = Modifier.weight(1f)
            )
            if (trailingAction != null && onTrailingClick != null) {
                Text(
                    text = trailingAction,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = NeonGold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onTrailingClick() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        content()
    }
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        color = DarkSurfaceVariant.copy(alpha = 0.5f),
        thickness = 0.75.dp,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun defaultGoldSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = DarkBackground,
    checkedTrackColor = NeonGold,
    checkedBorderColor = NeonGold,
    uncheckedThumbColor = TextSecondary,
    uncheckedTrackColor = DarkSurfaceVariant,
    uncheckedBorderColor = Color.Transparent
)

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: () -> Unit,
    switchColors: SwitchColors = defaultGoldSwitchColors(),
    enabled: Boolean = true
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onCheckedChange() }
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = TextMuted,
                lineHeight = 15.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = { onCheckedChange() },
            colors = switchColors
        )
    }
}

/**
 * 统一多选一胶囊预设行
 */
@Composable
fun <T> PresetChipRow(
    items: List<Pair<String, T>>,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (label, value) ->
            val selected = isSelected(value)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (selected) NeonGold.copy(alpha = 0.18f)
                        else DarkSurfaceVariant.copy(alpha = 0.45f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (selected) NeonGold.copy(alpha = 0.7f) else DarkSurfaceVariant,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable { onSelect(value) }
                    .padding(vertical = 7.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) NeonGold else TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
