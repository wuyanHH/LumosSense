package com.example.lumossense.ui.components

import android.os.Build
import android.view.WindowManager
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.MoonlightCore
import com.example.lumossense.ui.theme.MoonlightGlow
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * 统一底部抽屉容器 [LumosBottomSheet]
 *
 * 集中收敛 3 个业务抽屉的公共样板与系统栏适配：
 * 1. 自动设置 [skipPartiallyExpanded] 为 true，展开即完整呈现；
 * 2. 通过 [ConfigureEdgeToEdgeSheetWindow] 与 `WindowInsets(0)` 强制将系统导航栏底色
 *    与抽屉表面色 [DarkSurface] 像素级对齐，彻底根除底部小白条区域的异色断层；
 * 3. 统一顶部拖动把手、标题栏、平滑收起动画与底部安全区留白。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumosBottomSheet(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    leadingIcon: ImageVector? = null,
    badgeText: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    val dismissSmoothly: () -> Unit = {
        coroutineScope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onDismiss()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = { SheetDragHandle() }
    ) {
        ConfigureEdgeToEdgeSheetWindow(barColor = DarkSurface)

        AnimatedSheetContent {
            // 统一抽屉顶部标题栏
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp)
            ) {
                if (leadingIcon != null) {
                    SheetIconBadge(icon = leadingIcon)
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        if (badgeText != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MoonlightGlow.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MoonlightCore
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
                SheetCloseButton(onClick = dismissSmoothly)
            }

            content()

            // 底色无缝延伸至底部系统小白条下方，杜绝异色截断
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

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
 * 强制底部抽屉的 DialogWindow 导航栏与抽屉表面色 [barColor] 像素级一致，
 * 并关闭 Android 10+ 的强制对比度遮罩，彻底根除 OriginOS / Android 底部小白条异色条。
 */
@Composable
fun ConfigureEdgeToEdgeSheetWindow(barColor: Color = DarkSurface) {
    val view = LocalView.current
    SideEffect {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
        @Suppress("DEPRECATION")
        dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        @Suppress("DEPRECATION")
        dialogWindow.navigationBarColor = barColor.toArgb()
        @Suppress("DEPRECATION")
        dialogWindow.statusBarColor = Color.Transparent.toArgb()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            dialogWindow.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(dialogWindow, view).isAppearanceLightNavigationBars = false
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
 * 弹窗/抽屉统一圆形图标徽章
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
 * 扁平通栏分区（极细分隔线 + 留白自然分区，与抽屉底色 [DarkSurface] 100% 统一无色差）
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

/**
 * 可横向流畅滑动的多选一胶囊行（适用于 4～8 档等可变数量选项，杜绝单行等宽挤压）
 */
@Composable
fun <T> ScrollablePresetChipRow(
    items: List<Pair<String, T>>,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val selectedIndex = items.indexOfFirst { (_, value) -> isSelected(value) }

    // 切换选中档位时自动平滑滚动到舒适视野位置
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) {
            listState.animateScrollToItem(index = (selectedIndex - 1).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(items) { _, (label, value) ->
            val selected = isSelected(value)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 68.dp)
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
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) NeonGold else TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
