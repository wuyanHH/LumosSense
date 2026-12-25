package com.example.lumossense.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.lumossense.BuildConfig
import com.example.lumossense.data.preference.ScreenLightTone
import com.example.lumossense.data.update.UpdateCheckResult
import com.example.lumossense.data.update.UpdateRepository
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.MoonlightCore
import com.example.lumossense.ui.theme.MoonlightGlow
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.viewmodel.FlashlightUiState
import com.example.lumossense.viewmodel.FlashlightViewModel
import kotlinx.coroutines.launch

/**
 * 极简全局应用设置抽屉 (AppSettingsSheet)
 *
 * 复用 [LumosBottomSheet] 统一壳与底部小白条无缝适配，精简收敛为 2 个清爽分区：
 * 1. 照明与氛围：光束色调（4 选 1，含“纯黑无光”）+ 锁屏/后台保持亮灯；
 * 2. 设备与关于：第 1 行呈现真实硬件调光档数与镜头通道；第 2 行合并版本信息、更新日志入口与检查更新按钮。
 */
@Composable
fun AppSettingsSheet(
    state: FlashlightUiState,
    viewModel: FlashlightViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showChangelog by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var hasCheckedOnce by remember { mutableStateOf(false) }
    var pendingUpdateDialog by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            context.startActivity(intent)
        }
    }

    LumosBottomSheet(
        title = "设置",
        subtitle = "光束色调与设备关于",
        leadingIcon = AppIcons.Settings,
        onDismiss = onDismiss
    ) {
        // 1. 照明与氛围
        SettingsFlatSection(title = "照明与氛围") {
            Text(
                text = if (state.isTorchSupported) "手电光束色调" else "屏幕补光色调",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (state.isTorchSupported) {
                    "随物理亮度投射至屏幕光锥，选「纯黑无光」可仅使用闪光灯"
                } else {
                    "当前设备无后置闪光灯，将由屏幕以所选色调高亮度照明"
                },
                fontSize = 11.sp,
                color = TextMuted,
                lineHeight = 15.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            val availableTones = if (state.isTorchSupported) {
                ScreenLightTone.entries
            } else {
                ScreenLightTone.entries.filter { it != ScreenLightTone.OFF }
            }
            PresetChipRow(
                items = availableTones.map { it.title to it },
                isSelected = { it == state.screenLightTone },
                onSelect = { viewModel.setScreenLightTone(it) }
            )

            if (state.isTorchSupported) {
                SettingsDivider()
                SettingsSwitchRow(
                    title = "锁屏与切后台保持亮灯",
                    subtitle = "仅常规模式生效；关闭时退后台自动熄灭省电",
                    checked = state.keepTorchInBackground,
                    onCheckedChange = { viewModel.toggleKeepTorchInBackground() }
                )
            }
        }

        // 2. 设备与关于（合并硬件能力、版本日志入口与检查更新，显著降低抽屉高度）
        SettingsFlatSection(title = "设备与关于") {
            val diag = state.hardwareDiagnostics
            val levelLabel = when {
                !state.isTorchSupported -> "屏幕补光模式"
                state.maxTorchStrengthLevel > 8 -> "${state.maxTorchStrengthLevel} 级无级调光"
                state.maxTorchStrengthLevel in 2..8 -> "${state.maxTorchStrengthLevel} 档物理调光"
                else -> "标准单级开关"
            }
            val detailLine = if (!state.isTorchSupported) {
                "未检测到后置闪光灯，已自动启用屏幕高亮度补光"
            } else {
                "镜头 ID ${diag.cameraId.orEmpty().ifBlank { "未知" }} · 默认档位 ${state.defaultTorchStrengthLevel} / 最大档位 ${state.maxTorchStrengthLevel}"
            }

            // 第 1 行：硬件物理调光能力
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "闪光灯物理调光",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = detailLine,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MoonlightGlow.copy(alpha = 0.16f))
                        .border(0.75.dp, MoonlightGlow.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = levelLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MoonlightCore
                    )
                }
            }

            SettingsDivider()

            // 第 2 行：版本信息（左侧点击打开更新日志）+ 右侧检查更新胶囊按钮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showChangelog = true }
                        .padding(vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "趣味手电筒",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MoonlightGlow.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoonlightCore
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Build ${BuildConfig.VERSION_CODE} · 点击查看更新日志",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // 紧凑「检查更新」胶囊按钮
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(MoonlightGlow.copy(alpha = 0.16f))
                        .border(0.75.dp, MoonlightGlow.copy(alpha = 0.42f), RoundedCornerShape(9.dp))
                        .clickable(enabled = !isCheckingUpdate) {
                            isCheckingUpdate = true
                            scope.launch {
                                val res = UpdateRepository.checkLatestVersionFromGitHub(
                                    currentVersion = BuildConfig.VERSION_NAME,
                                    forceRefresh = hasCheckedOnce
                                )
                                hasCheckedOnce = true
                                isCheckingUpdate = false
                                when (res) {
                                    is UpdateCheckResult.UpToDate -> {
                                        Toast.makeText(
                                            context,
                                            "当前已是最新版本 (${res.latestVersion})",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    is UpdateCheckResult.UpdateAvailable -> {
                                        pendingUpdateDialog = res
                                    }
                                    is UpdateCheckResult.Error -> {
                                        Toast.makeText(
                                            context,
                                            res.message,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                color = MoonlightCore,
                                strokeWidth = 1.6.dp,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "检查中…",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MoonlightCore
                            )
                        } else {
                            Text(
                                text = if (!hasCheckedOnce) "检查更新" else "重新检查",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MoonlightCore
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (showChangelog) {
            ChangelogDialog(onDismiss = { showChangelog = false })
        }

        pendingUpdateDialog?.let { update ->
            UpdateAvailableDialog(
                currentVersion = BuildConfig.VERSION_NAME,
                update = update,
                onDownload = {
                    val targetUrl = update.apkDownloadUrl ?: update.htmlUrl
                    openExternalUrl(targetUrl)
                    pendingUpdateDialog = null
                },
                onDismiss = { pendingUpdateDialog = null }
            )
        }
    }
}
