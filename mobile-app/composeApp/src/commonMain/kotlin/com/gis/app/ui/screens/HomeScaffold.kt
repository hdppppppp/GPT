package com.gis.app.ui.screens

import androidx.compose.runtime.Composable
import com.gis.app.AppTab

/**
 * 登录后的主界面脚手架：
 * - Android：COUI Scaffold + COUI TopAppBar + COUI NavigationBar（API 34+，31–33 回退 M3 底栏）
 * - iOS：Material3 Scaffold + 底部导航
 */
@Composable
expect fun PlatformHomeScaffold(
    tab: AppTab,
    onTabChange: (AppTab) -> Unit,
    content: @Composable () -> Unit,
)
