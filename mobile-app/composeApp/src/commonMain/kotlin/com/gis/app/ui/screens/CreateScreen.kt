package com.gis.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gis.app.network.ApiException
import com.gis.app.network.CreateTaskBody
import com.gis.app.network.GisApi
import kotlinx.coroutines.launch

private val MODELS = listOf("gpt-image-2", "gpt-image-2.5-flare", "gpt-image-2.5-sunburst")
private val RATIOS = listOf("1:1", "4:3", "3:4", "16:9", "9:16", "3:2", "2:3", "2:1", "1:2")
private val SIZES = listOf("1K", "2K", "4K")
private val QUALITIES = listOf("low", "medium", "high")

/** 创作页：提示词 + 参数 + 参考图 URL，提交后跳转到作品页看进度 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateScreen(onCreated: () -> Unit) {
    var prompt by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(MODELS.first()) }
    var ratio by remember { mutableStateOf("1:1") }
    var size by remember { mutableStateOf("1K") }
    var quality by remember { mutableStateOf("high") }
    var refUrls by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun submit() {
        if (submitting) return
        val text = prompt.trim()
        if (text.isEmpty()) {
            scope.launch { snackbar.showSnackbar("请先输入图片描述") }
            return
        }
        val images = refUrls.lines()
            .map { it.trim() }
            .filter { it.startsWith("http://") || it.startsWith("https://") }

        scope.launch {
            submitting = true
            try {
                GisApi.createTask(
                    CreateTaskBody(
                        model = model,
                        prompt = text,
                        images = images,
                        aspectRatio = ratio,
                        imageSize = size,
                        quality = quality,
                    )
                )
                snackbar.showSnackbar("任务已提交，正在生成…")
                prompt = ""
                refUrls = ""
                onCreated()
            } catch (e: ApiException) {
                snackbar.showSnackbar(e.message ?: "提交失败")
            } catch (e: Exception) {
                snackbar.showSnackbar("网络请求失败，请检查网络与服务器地址")
            } finally {
                submitting = false
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
        ) {
            Text(
                "AI 图片生成",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "输入描述，生成属于你的图片",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("图片描述 prompt") },
                        placeholder = { Text("例如：一只可爱的猫咪在草地上玩耍") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    SectionLabel("模型")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MODELS.forEach { m ->
                            FilterChip(
                                selected = model == m,
                                onClick = { model = m },
                                label = { Text(m) },
                            )
                        }
                    }

                    SectionLabel("画面比例")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RATIOS.forEach { r ->
                            FilterChip(
                                selected = ratio == r,
                                onClick = { ratio = r },
                                label = { Text(r) },
                            )
                        }
                    }

                    SectionLabel("分辨率（不同分辨率与质量计费不同）")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SIZES.forEach { s ->
                            FilterChip(selected = size == s, onClick = { size = s }, label = { Text(s) })
                        }
                    }

                    SectionLabel("质量")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QUALITIES.forEach { q ->
                            FilterChip(selected = quality == q, onClick = { quality = q }, label = { Text(q) })
                        }
                    }

                    SectionLabel("参考图 URL（可选，每行一个，仅支持 http/https）")
                    OutlinedTextField(
                        value = refUrls,
                        onValueChange = { refUrls = it },
                        placeholder = { Text("https://example.com/image-1.png") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { submit() },
                        enabled = !submitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        if (submitting) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text("生成图片", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

// 渐变占位背景（生成中卡片用）
internal fun generationGradient(): Brush = Brush.linearGradient(
    colors = listOf(
        androidx.compose.ui.graphics.Color(0xFF2A1F4D),
        androidx.compose.ui.graphics.Color(0xFF471A3A),
    ),
)
