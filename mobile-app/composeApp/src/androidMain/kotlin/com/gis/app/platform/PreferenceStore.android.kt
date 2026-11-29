package com.gis.app.platform

import java.io.File
import java.util.Properties

private lateinit var prefsFile: File

/** 由 MainActivity 在启动时调用 */
fun initPreferenceStore(filesDir: File) {
    prefsFile = File(filesDir, "app_prefs.properties")
}

actual object PreferenceStore {
    private val cached = Properties()

    private fun load(): Properties {
        val f = prefsFile
        if (f != null && f.exists() && cached.isEmpty) {
            runCatching { f.inputStream().use { cached.load(it) } }
        }
        return cached
    }

    private fun save() {
        val f = prefsFile ?: return
        runCatching { f.outputStream().use { cached.store(it, null) } }
    }

    actual fun get(key: String): String? = load().getProperty(key)

    actual fun put(key: String, value: String) {
        load().setProperty(key, value)
        save()
    }
}
