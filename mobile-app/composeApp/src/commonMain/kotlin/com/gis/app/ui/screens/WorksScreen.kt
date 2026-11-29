package com.gis.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.gis.app.network.GisApi
import com.gis.app.network.TaskDto
import com.gis.app.resources.Res
import com.gis.app.resources.works_close
import com.gis.app.resources.works_detail_title
import com.gis.app.resources.works_empty_action
import com.gis.app.resources.works_empty_subtitle
import com.gis.app.resources.works_empty_title
import com.gis.app.resources.works_err_prefix
import com.gis.app.resources.works_status_done
import com.gis.app.resources.works_status_failed
import com.gis.app.resources.works_status_generating
import com.gis.app.resources.works_title
import com.gis.app.ui.coui.CouiPage
import com.gis.app.ui.coui.panelBlur
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.EmptyState
import io.github.suqi8.coui.kmp.basic.LinearProgressIndicator
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.DialogDefaults
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private fun generationGradient(): Brush = Brush.linearGradient(
    colors = listOf(Color(0xFF2A1F4D), Color(0xFF471A3A)),
)

private val ErrorRed = Color(0xFFF87171) // COUI 无 error 文字槽位，固定错误红

/** 作品页：当前用户最近的任务；存在进行中的任务时每 5 秒轮询刷新进度 */
@Composable
fun WorksScreen(onGoCreate: () -> Unit) {
    var tasks by remember { mutableStateOf<List<TaskDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var detailTask by remember { mutableStateOf<TaskDto?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val list = GisApi.tasks()
                // 有进行中的任务时，逐个触发服务端向上游刷新进度
                val updated = list
                    .filter { it.status == "IN_PROGRESS" && !it.taskId.isNullOrBlank() }
                    .mapNotNull { runCatching { GisApi.taskDetail(it.taskId!!) }.getOrNull() }
                    .associateBy { it.taskId }
                tasks = list.map { updated[it.taskId] ?: it }
                errorMsg = null
            } catch (e: Exception) {
                errorMsg = e.message
            }
            loading = false
            delay(5000)
        }
    }

    val blur = panelBlur(MaterialBlurDefaults::dialog)
    val detailTitle = stringResource(Res.string.works_detail_title)
    val closeText = stringResource(Res.string.works_close)

    CouiPage(
        title = stringResource(Res.string.works_title),
        overlays = {
            val current = detailTask
            if (current != null) {
                OverlayDialog(
                    show = true,
                    title = detailTitle,
                    summary = current.prompt,
                    backgroundModifier = blur?.backgroundModifier ?: Modifier,
                    backgroundColor = blur?.backgroundColor ?: DialogDefaults.backgroundColor(),
                    materialStroke = blur != null,
                    onDismissRequest = { detailTask = null },
                ) {
                    if (current.status == "SUCCESS") {
                        current.resultUrls.forEach { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = null,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    DialogButtonBar(
                        positive = DialogButtonBarAction(closeText, onClick = { detailTask = null }),
                    )
                }
            }
        },
    ) {
        if (loading && tasks.isEmpty()) {
            item(key = "loading") {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (tasks.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(Res.string.works_empty_title),
                    subtitle = stringResource(Res.string.works_empty_subtitle),
                    actionText = stringResource(Res.string.works_empty_action),
                    onActionClick = onGoCreate,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            if (errorMsg != null) {
                item(key = "error") {
                    BasicText(
                        "${stringResource(Res.string.works_err_prefix)}: $errorMsg",
                        style = COUITheme.textStyles.bodyS,
                        color = ErrorRed,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
            items(tasks, key = { "${it.id}-${it.taskId ?: ""}" }) { task ->
                WorkCard(task = task, onOpenDetail = { detailTask = task })
            }
        }
    }
}

@Composable
private fun WorkCard(task: TaskDto, onOpenDetail: () -> Unit) {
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
                            stringResource(Res.string.works_status_generating),
                            style = COUITheme.textStyles.bodyM,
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
                        task.errorMessage ?: stringResource(Res.string.works_status_failed),
                        style = COUITheme.textStyles.bodyM,
                        color = ErrorRed,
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
                val statusText = when (task.status) {
                    "SUCCESS" -> stringResource(Res.string.works_status_done)
                    "IN_PROGRESS" -> stringResource(Res.string.works_status_generating)
                    else -> stringResource(Res.string.works_status_failed)
                }
                val statusColor = when (task.status) {
                    "SUCCESS" -> COUITheme.colorScheme.primary
                    "IN_PROGRESS" -> COUITheme.colorScheme.labelSecondary
                    else -> ErrorRed
                }
                BasicText(
                    statusText,
                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                    color = statusColor,
                )
            }
        }
    }
}
