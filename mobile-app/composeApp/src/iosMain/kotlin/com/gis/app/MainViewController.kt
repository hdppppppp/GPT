package com.gis.app

import androidx.compose.ui.window.ComposeUIViewController

// iOS 入口：Xcode 壳工程（KMP 向导生成 iosApp）中调用此函数挂载 Compose UI
fun MainViewController() = ComposeUIViewController {
    App()
}
