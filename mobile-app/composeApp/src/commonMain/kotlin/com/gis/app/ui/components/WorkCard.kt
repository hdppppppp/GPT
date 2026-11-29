package com.gis.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.gis.app.network.TaskDto
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.LinearProgressIndicator
import io.github.suqi8.coui.kmp.theme.COUITheme

// 生成中卡片的渐变占位背景
internal fun generationGradient(): Brush = Brush.linearGradient(
    colors = listOf(Color(0xFF2A1F4D), Color(0xFF471A3A)),
)

@Composable
fun WorkCard(task: TaskDto, onOpenDetail: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onOpenDetail),
    ) {
        when (task.status) {
            "SUCCESS" -> {
                val url = task.resultUrls.firstOrNull()
                if (url != null) {
                    AsyncImage(
                        model = url,
                        contentDescription = task.prompt,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            "IN_PROGRESS" -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.4f)
                        .background(generationGradient()),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText(
                            "${task.progress}%",
                            style = COUITheme.textStyles.bodyL.copy(fontWeight = FontWeight.Bold),
                            color = COUITheme.colorScheme.labelPrimary,
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp),
                            progress = task.progress / 100f,
                        )
                    }
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    BasicText(
                        task.errorMessage ?: "…",
                        style = COUITheme.textStyles.bodyM,
                        color = COUITheme.colorScheme.labelSecondary,
                    )
                }
            }
        }

        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            BasicText(
                task.prompt,
                style = COUITheme.textStyles.bodyM,
                color = COUITheme.colorScheme.labelPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicText(
                    buildString {
                        append(task.model)
                        task.aspectRatio?.let { append(" · ").append(it) }
                        task.imageSize?.let { append(" · ").append(it) }
                        task.quality?.let { append(" · ").append(it) }
                    },
                    style = COUITheme.textStyles.bodyS,
                    color = COUITheme.colorScheme.labelTertiary,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val statusColor = when (task.status) {
                    "SUCCESS" -> COUITheme.colorScheme.primary
                    "IN_PROGRESS" -> COUITheme.colorScheme.labelSecondary
                    else -> COUITheme.colorScheme.labelTertiary
                }
                BasicText(
                    task.status,
                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                    color = statusColor,
                )
            }
        }
    }
}
