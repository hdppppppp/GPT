package com.gis.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.gis.app.platform.setupCrashCapture

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 先装崩溃捕获：任何启动期未捕获异常都会写入 crash.txt，下次启动显示在界面上
        setupCrashCapture(filesDir)
        setContent {
            App()
        }
    }
}
