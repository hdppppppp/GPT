package com.gis.app.platform

// iOS 侧暂未接入崩溃捕获（接入后写 NSDocumentDirectory 即可），先提供空实现保证编译
actual fun readCrashLog(): String? = null

actual fun writeCrashLog(stackTrace: String) {
}

actual fun clearCrashLog() {
}
