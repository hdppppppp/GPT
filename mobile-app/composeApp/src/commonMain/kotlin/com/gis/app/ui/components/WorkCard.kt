package com.gis.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.gis.app.network.TaskDto

// 生成中卡片的渐变占位背景
internal fun generationGradient(): Brush = Brush.linearGradient(
    colors = listOf(Color(0xFF2A1F4D), Color(0xFF471A3A)),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkCard(task: TaskDto) {
    var showDetail by remember { mutableStateOf(false) }

    ElevatedCard(
        onClick = { showDetail = true },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        when (task.status) {
            "SUCCESS" -> {
                val url = task.resultUrls.firstOrNull()
                if (url != null) {
                    AsyncImage(
                        model = url,
                        contentDescription = task.prompt,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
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
                        Text(
                            "生成中 ${task.progress}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { task.progress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp),
                        )
                    }
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f))
                        .padding(16.dp),
                ) {
                    Text(
                        task.errorMessage ?: "生成失败",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                task.prompt,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    buildString {
                        append(task.model)
                        task.aspectRatio?.let { append(" · ").append(it) }
                        task.imageSize?.let { append(" · ").append(it) }
                        task.quality?.let { append(" · ").append(it) }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when (task.status) {
                        "SUCCESS" -> "已完成"
                        "IN_PROGRESS" -> "生成中"
                        else -> "失败"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = when (task.status) {
                        "SUCCESS" -> MaterialTheme.colorScheme.primary
                        "IN_PROGRESS" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.error
                    },
                )
            }
        }
    }

    // 详情浮层：常驻组合，由 visible 控制显隐（保留退场动画）；平台各自实现
    WorkDetailDialog(task = task, visible = showDetail, onDismiss = { showDetail = false })
}

/** 作品详情弹窗：Android 用 COUI Dialog（模糊材质），iOS 用 Material3 AlertDialog */
@Composable
expect fun WorkDetailDialog(task: TaskDto, visible: Boolean, onDismiss: () -> Unit)
