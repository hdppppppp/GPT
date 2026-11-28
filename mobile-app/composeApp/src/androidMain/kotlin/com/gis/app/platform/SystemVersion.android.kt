package com.gis.app.platform

import android.os.Build

actual val sdkInt: Int
    get() = Build.VERSION.SDK_INT
