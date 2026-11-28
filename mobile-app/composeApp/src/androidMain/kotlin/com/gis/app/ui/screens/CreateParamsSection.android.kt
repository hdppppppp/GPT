package com.gis.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gis.app.platform.sdkInt
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.chip.ChipTabRow
import com.itos.coui.chip.CouiChipTabItem
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Group
import com.itos.coui.segmentbutton.SegmentedControl

/** 参数选择区：模型/比例用 COUI ChipTabRow（API 34+），分辨率/质量用 COUI SegmentedControl；低版本回退 Material3 FilterChip */
@OptIn(ExperimentalLayoutApi::class)
@Composable
actual fun CreateParamsSection(
    model: String, onModelChange: (String) -> Unit,
    ratio: String, onRatioChange: (String) -> Unit,
    size: String, onSizeChange: (String) -> Unit,
    quality: String, onQualityChange: (String) -> Unit,
) {
    SectionLabel("模型")
    PlatformChipSelector(items = MODELS, selected = model, onSelect = onModelChange)

    SectionLabel("画面比例")
    PlatformChipSelector(items = RATIOS, selected = ratio, onSelect = onRatioChange)

    SectionLabel("分辨率（不同分辨率与质量计费不同）")
    Group {
        SegmentedControl(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            labels = SIZES,
            selectedIndex = SIZES.indexOf(size),
            onSelected = { onSizeChange(SIZES[it]) },
        )
    }

    SectionLabel("质量")
    Group {
        SegmentedControl(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            labels = QUALITIES,
            selectedIndex = QUALITIES.indexOf(quality),
            onSelected = { onQualityChange(QUALITIES[it]) },
        )
    }
}

/** 单行分类选择：API 34+ 用 COUI ChipTabRow（悬浮胶囊材质），低版本回退 FilterChip */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlatformChipSelector(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    if (sdkInt >= 34) {
        // ChipTabRow 需要 backdrop：兄弟背景节点自采样（禁止消费者进入自身源子树）
        val backdrop = rememberCouiBackdrop()
        val pageColor = CouiPageDefaults.themeColors().background
        Box {
            Box(
                Modifier
                    .matchParentSize()
                    .couiBackdrop(backdrop)
                    .background(pageColor),
            )
            ChipTabRow(
                items = items.map { CouiChipTabItem(key = it, label = it) },
                selectedKey = selected,
                onSelectedKeyChange = { onSelect(it as String) },
                backdrop = backdrop,
            )
        }
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { item ->
                FilterChip(
                    selected = selected == item,
                    onClick = { onSelect(item) },
                    label = { Text(item) },
                )
            }
        }
    }
}
