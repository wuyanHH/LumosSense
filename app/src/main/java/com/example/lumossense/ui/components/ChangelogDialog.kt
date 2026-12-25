package com.example.lumossense.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.lumossense.data.update.ReleaseNote
import com.example.lumossense.data.update.UpdateCheckResult
import com.example.lumossense.data.update.UpdateRepository
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.MidnightBottom
import com.example.lumossense.ui.theme.MoonlightCore
import com.example.lumossense.ui.theme.MoonlightGlow
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.ui.theme.TextSecondary

/**
 * 统一冷月光学风格版本更新记录弹窗 (Changelog Dialog)
 */
@Composable
fun ChangelogDialog(
    onDismiss: () -> Unit,
    releaseNotes: List<ReleaseNote> = UpdateRepository.getReleaseNotes()
) {
    val context = LocalContext.current
    AnimatedDialogCard(onDismissRequest = onDismiss) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            SheetIconBadge(icon = AppIcons.History)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "版本更新记录",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "功能演进与版本迭代历程",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
            SheetCloseButton(onClick = onDismiss)
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
        ) {
            items(releaseNotes, key = { "${it.version}_${it.buildCode}" }) { note ->
                ReleaseNoteItem(note)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 底部极克制的 GitHub 发布页轻量文字入口
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, UpdateRepository.RELEASES_PAGE_URL.toUri())
                        context.startActivity(intent)
                    }
                }
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = "前往 GitHub 发布页",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MoonlightCore.copy(alpha = 0.88f)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = MoonlightCore.copy(alpha = 0.82f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * 发现新版本弹簧详情弹窗（展示版本对比、更新摘要与一键跳转下载）
 */
@Composable
fun UpdateAvailableDialog(
    currentVersion: String,
    update: UpdateCheckResult.UpdateAvailable,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()
    AnimatedDialogCard(onDismissRequest = onDismiss) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            SheetIconBadge(icon = AppIcons.History)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "发现新版本",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "v$currentVersion  →  ${update.latestVersion}" +
                        (update.publishedDate?.let { " · $it" } ?: ""),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MoonlightCore
                )
            }
            SheetCloseButton(onClick = onDismiss)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(DarkBackground.copy(alpha = 0.65f))
                .border(0.75.dp, DarkSurfaceVariant.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                .padding(14.dp)
                .verticalScroll(scrollState)
        ) {
            Text(
                text = update.releaseNotes.ifBlank { "GitHub 仓库已发布新版本，点击下方前往下载页查看。" },
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, DarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "稍后再说", color = TextMuted)
            }
            Button(
                onClick = onDownload,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoonlightGlow,
                    contentColor = MidnightBottom
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (update.apkDownloadUrl != null) "下载安装包" else "前往发布页",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ReleaseNoteItem(note: ReleaseNote) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkBackground.copy(alpha = 0.65f))
            .border(1.dp, DarkSurfaceVariant.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${note.version} (Build ${note.buildCode})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MoonlightCore
            )
            if (note.isCurrent) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MoonlightGlow.copy(alpha = 0.16f))
                        .border(0.75.dp, MoonlightGlow.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "当前版本",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MoonlightCore
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = note.releaseDate,
                fontSize = 11.sp,
                color = TextMuted
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = note.tagline,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            lineHeight = 17.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        note.categories.forEach { category ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp, bottom = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 2.5.dp, height = 11.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MoonlightGlow)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = category.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            category.items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp, end = 7.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(MoonlightGlow.copy(alpha = 0.78f))
                    )
                    Text(
                        text = item,
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}
