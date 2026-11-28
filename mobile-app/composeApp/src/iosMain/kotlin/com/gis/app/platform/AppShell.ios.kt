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
    // iOS：无 COUI（COUI 仅 Android），MaterialTheme 深色
    MaterialTheme(colorScheme = GisDarkColors) {
        Box(Modifier.fillMaxSize()) {
            content()
        }
    }
}
