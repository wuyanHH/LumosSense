package com.example.lumossense.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumossense.data.update.ReleaseNote
import com.example.lumossense.data.update.UpdateRepository
import com.example.lumossense.ui.theme.AppIcons
import com.example.lumossense.ui.theme.DarkBackground
import com.example.lumossense.ui.theme.DarkSurface
import com.example.lumossense.ui.theme.DarkSurfaceVariant
import com.example.lumossense.ui.theme.NeonGold
import com.example.lumossense.ui.theme.TextMuted
import com.example.lumossense.ui.theme.TextPrimary
import com.example.lumossense.ui.theme.TextSecondary

/**
 * 统一黑金精密风格版本更新记录弹窗 (Changelog Dialog)
 */
@Composable
fun ChangelogDialog(
    onDismiss: () -> Unit,
    releaseNotes: List<ReleaseNote> = UpdateRepository.getReleaseNotes()
) {
    AnimatedDialogCard(onDismissRequest = onDismiss) {
            // 顶部标题栏（与设置页和玩法抽屉视觉一致）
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
                    .heightIn(max = 420.dp)
            ) {
                items(releaseNotes, key = { "${it.version}_${it.buildCode}" }) { note ->
                    ReleaseNoteItem(note)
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
                color = NeonGold
            )
            if (note.isCurrent) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(NeonGold.copy(alpha = 0.14f))
                        .border(0.75.dp, NeonGold.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "当前版本",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NeonGold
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
                        .background(NeonGold)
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
                            .background(NeonGold.copy(alpha = 0.75f))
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
