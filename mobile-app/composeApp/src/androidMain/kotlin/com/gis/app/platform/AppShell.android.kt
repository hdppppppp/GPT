package com.gis.app.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gis.app.ui.theme.GisDarkColors
import com.itos.coui.backdrop.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiTheme

@Composable
actual fun AppShell(content: @Composable () -> Unit) {
    // COUI 主题（深色）嵌套 MaterialTheme 深色：COUI 组件读 COUI 主题，M3 组件读 M3 主题
    CouiTheme(darkTheme = true) {
        MaterialTheme(colorScheme = GisDarkColors) {
            // 根部窗口源：Dialog/Menu 的模糊材质采样（Scaffold 不提供窗口源）
            ProvideCouiMenuBackdrop { windowSource ->
                Box(Modifier.fillMaxSize().then(windowSource)) {
                    content()
                }
            }
        }
    }
}
