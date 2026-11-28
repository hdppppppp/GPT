package com.gis.app.ui.screens

import androidx.compose.runtime.Composable

actual fun ProfileScreen(username: String, onLogout: () -> Unit) {
    ProfileScreenFallback(username, onLogout)
}
