package com.gis.app.platform

// 崩溃日志：启动闪退时把堆栈写到本地文件，下次启动在界面上回显，便于远程排障
expect fun readCrashLog(): String?

expect fun writeCrashLog(stackTrace: String)

expect fun clearCrashLog()
