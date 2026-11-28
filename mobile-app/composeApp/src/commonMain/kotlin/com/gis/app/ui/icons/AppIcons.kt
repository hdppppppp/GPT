package com.gis.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// 自绘 Material 图标（material-icons 库在新工具链中已被移除，用官方 path 数据自建，保证可用）
private fun materialIcon(name: String, pathData: String): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    addPath(
        pathData = addPathNodes(pathData),
        fill = SolidColor(Color.Black),
    )
}.build()

object AppIcons {
    /** 创作（画笔） */
    val Create: ImageVector = materialIcon(
        "Create",
        "M14.06 9.02l.92.92L5.92 19H5v-.92l9.06-9.06M17.66 3c-.25 0-.51.1-.7.29l-1.83 " +
            "1.83 3.75 3.75 1.83-1.83c.39-.39.39-1.02 0-1.41l-2.34-2.34c-.2-.2-.45-.29-.71-.29z" +
            "m-3.6 3.19L3 17.25V21h3.75L17.81 9.94l-3.75-3.75z",
    )

    /** 作品（图片） */
    val Works: ImageVector = materialIcon(
        "Works",
        "M21 19V5c0-1.1-.9-2-2-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2z" +
            "M8.5 13.5l2.5 3.01L14.5 12l4.5 6H5l3.5-4.5z",
    )

    /** 我的（人像） */
    val Profile: ImageVector = materialIcon(
        "Profile",
        "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 " +
            "1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z",
    )
}
