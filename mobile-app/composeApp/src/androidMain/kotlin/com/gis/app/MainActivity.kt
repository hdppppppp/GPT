package com.gis.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.gis.app.platform.initPreferenceStore
import com.gis.app.platform.setupCrashCapture

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 先初始化持久化与崩溃捕获：任何启动期未捕获异常都会写入 crash.txt，下次启动显示在界面上
        initPreferenceStore(filesDir)
        setupCrashCapture(filesDir)
        setContent {
            App()
        }
    }
}
