package com.gis.app.platform

/** Android 返回 Build.VERSION.SDK_INT；iOS 返回 Int.MAX_VALUE（始终走高版本分支） */
expect val sdkInt: Int
