package com.gis.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gis.app.AppTab
import com.gis.app.platform.sdkInt
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.itos.coui.navigation.NavigationBar as CouiNavigationBar
import com.itos.coui.topappbar.TopAppBar

@Composable
actual fun PlatformHomeScaffold(
    tab: AppTab,
    onTabChange: (AppTab) -> Unit,
    content: @Composable () -> Unit,
) {
    val items = AppTab.entries.map { com.itos.coui.navigation.CouiNavigationItem(title = it.label, icon = it.icon) }

    CouiScaffold(
        containerColor = CouiPageDefaults.themeColors().background,
        topBar = {
            // title 槽继承 COUI 槽位样式，用 BasicText + LocalCouiTextStyle
            TopAppBar(
                title = {
                    androidx.compose.foundation.text.BasicText(
                        tab.label,
                        style = com.itos.coui.theme.LocalCouiTextStyle.current
                            .copy(fontWeight = FontWeight.Bold),
                    )
                },
            )
        },
        bottomBar = {
            if (sdkInt >= 34) {
                // API 34+：COUI 悬浮胶囊底栏（自动模糊采样）
                CouiNavigationBar(
                    items = items,
                    selectedIndex = tab.ordinal,
                    onSelection = { onTabChange(AppTab.entries[it]) },
                )
            } else {
                // API 31–33：回退宿主 Material3 底栏
                NavigationBar {
                    AppTab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { onTabChange(item) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            content()
        }
    }
}
