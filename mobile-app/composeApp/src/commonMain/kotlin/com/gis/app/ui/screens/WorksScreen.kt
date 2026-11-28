package com.gis.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gis.app.network.GisApi
import com.gis.app.network.TaskDto
import com.gis.app.ui.components.WorkCard
import kotlinx.coroutines.delay

/** 作品页：当前用户最近的任务；存在进行中的任务时每 5 秒轮询刷新进度 */
@Composable
fun WorksScreen() {
    var tasks by remember { mutableStateOf<List<TaskDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
                errorMsg = e.message ?: "加载失败"
            }
            loading = false
            delay(5000)
        }
    }

    if (loading && tasks.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            "我的作品",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        errorMsg?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        if (tasks.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "还没有作品\n去「创作」页生成你的第一张图片吧",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(tasks, key = { "${it.id}-${it.taskId ?: ""}" }) { task ->
                    WorkCard(task)
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
