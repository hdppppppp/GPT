package com.gis.app.platform

import androidx.compose.runtime.Composable

/**
 * 应用外壳：
 * - Android：CouiTheme（深色）+ MaterialTheme + 根部窗口背景源（供 Dialog/Menu 模糊采样）
 * - iOS：MaterialTheme 深色
 */
@Composable
expect fun AppShell(content: @Composable () -> Unit)
