package com.gis.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
actual fun CreateParamsSection(
    model: String, onModelChange: (String) -> Unit,
    ratio: String, onRatioChange: (String) -> Unit,
    size: String, onSizeChange: (String) -> Unit,
    quality: String, onQualityChange: (String) -> Unit,
) {
    SectionLabel("模型")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MODELS.forEach { m ->
            FilterChip(selected = model == m, onClick = { onModelChange(m) }, label = { Text(m) })
        }
    }

    SectionLabel("画面比例")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RATIOS.forEach { r ->
            FilterChip(selected = ratio == r, onClick = { onRatioChange(r) }, label = { Text(r) })
        }
    }

    SectionLabel("分辨率（不同分辨率与质量计费不同）")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SIZES.forEach { s ->
            FilterChip(selected = size == s, onClick = { onSizeChange(s) }, label = { Text(s) })
        }
    }

    SectionLabel("质量")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QUALITIES.forEach { q ->
            FilterChip(selected = quality == q, onClick = { onQualityChange(q) }, label = { Text(q) })
        }
    }
}
