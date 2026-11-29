package com.gis.app.platform

import android.util.Log
import java.io.File

private var crashFile: File? = null

/** 由 MainActivity 在启动时调用：设置崩溃捕获（写入应用私有目录 crash.txt） */
fun setupCrashCapture(filesDir: File) {
    crashFile = File(filesDir, "crash.txt")
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        runCatching {
            writeCrashLog(Log.getStackTraceString(throwable))
        }
        previous?.uncaughtException(thread, throwable)
    }
}

actual fun readCrashLog(): String? =
    crashFile?.takeIf { it.exists() && it.length() > 0 }?.readText()

actual fun writeCrashLog(stackTrace: String) {
    crashFile?.writeText(stackTrace)
}

actual fun clearCrashLog() {
    crashFile?.delete()
}
