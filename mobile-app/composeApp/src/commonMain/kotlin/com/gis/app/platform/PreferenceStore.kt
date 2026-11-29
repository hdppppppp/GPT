package com.gis.app.platform

/** 极简键值存储：Android 写应用私有目录文件，iOS 写 NSUserDefaults */
expect object PreferenceStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
}
