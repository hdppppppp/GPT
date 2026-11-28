package com.gis.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.gis.app.network.TaskDto
import com.gis.app.platform.sdkInt
import com.itos.coui.backdrop.rememberCouiWindowBackdrop
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog
import com.itos.coui.theme.CouiTheme

/** 作品详情弹窗：COUI Dialog（API 33+ 模糊材质，需根部窗口源），低版本回退纯色表面 */
@Composable
actual fun WorkDetailDialog(task: TaskDto, visible: Boolean, onDismiss: () -> Unit) {
    // 窗口源 + 材质（API 33+ 且根部挂了 ProvideCouiMenuBackdrop 时启用模糊）
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material =
        if (CouiDialogDefaults.isMaterialSupported() && windowBackdrop != null) {
            CouiDialogDefaults.material(CouiTheme.isDark)
        } else null

    Dialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "作品详情",
        message = task.prompt,
        confirmAction = CouiDialogAction("关闭", onDismiss),
        material = material,
        backdrop = windowBackdrop,
    ) {
        // 正文槽：生成结果图（message 与 content 共用滚动区）
        if (task.status == "SUCCESS") {
            task.resultUrls.forEach { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                )
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 4.dp))
        }
        Text(
            buildString {
                append("模型：").appendLine(task.model)
                task.aspectRatio?.let { append("比例：").appendLine(it) }
                task.imageSize?.let { append("分辨率：").appendLine(it) }
                task.quality?.let { append("质量：").appendLine(it) }
                append("状态：").append(task.status)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
