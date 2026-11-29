package com.gis.app.platform

import platform.Foundation.NSUserDefaults

actual object PreferenceStore {
    actual fun get(key: String): String? =
        NSUserDefaults.standardUserDefaults.stringForKey(key)

    actual fun put(key: String, value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, key)
    }
}
