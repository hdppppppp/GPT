package com.gis.app.update

import android.content.Context
import com.gis.app.platform.PreferenceStore
import com.taotao.music.update.UpdateConfigStore
import com.taotao.music.update.UpdateHost
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private const val KEY_DEVICE_ID = "update_device_id"
private const val KEY_DISMISSED = "update_dismissed_version"
private const val KEY_CONFIG = "update_remote_config"

@Serializable
private data class ConfigSnapshot(val values: Map<String, String> = emptyMap(), val version: Long = 0)

private class PreferenceConfigStore : UpdateConfigStore {
    private val json = Json { ignoreUnknownKeys = true }

    private fun load(): ConfigSnapshot =
        PreferenceStore.get(KEY_CONFIG)?.let { raw ->
            runCatching { json.decodeFromString<ConfigSnapshot>(raw) }.getOrNull()
        } ?: ConfigSnapshot()

    override fun save(values: Map<String, String>, version: Long) {
        PreferenceStore.put(KEY_CONFIG, json.encodeToString(ConfigSnapshot(values, version)))
    }

    override fun text(key: String, default: String): String =
        load().values[key] ?: default

    override fun boolean(key: String, default: Boolean): Boolean =
        load().values[key]?.toBooleanStrictOrNull() ?: default

    override fun int(key: String, default: Int): Int =
        load().values[key]?.toIntOrNull() ?: default

    override fun clear() {
        PreferenceStore.put(KEY_CONFIG, "")
    }
}

/** 热更新宿主契约实现：端点、设备号、划掉记录与远程配置缓存全部落盘 */
class GisUpdateHost(private val context: Context) : UpdateHost {

    /** TODO: 换成你们部署的热更新服务地址（hotupdate-node） */
    override val endpoint: String = "https://hotupdate.example.com"

    override val userAgent: String = "GPTImageStudio/1.0"

    override val config: UpdateConfigStore = PreferenceConfigStore()

    // 会话走 Cookie（HttpCookies 自动携带），热更新检查不使用令牌
    override fun currentToken(): String? = null

    private val deviceIdCache: String by lazy {
        PreferenceStore.get(KEY_DEVICE_ID)
            ?: UUID.randomUUID().toString().also { PreferenceStore.put(KEY_DEVICE_ID, it) }
    }

    // 灰度分桶用的匿名设备号，首次生成后必须保持稳定
    override fun deviceId(): String = deviceIdCache

    override fun dismissedVersionCode(): Long =
        PreferenceStore.get(KEY_DISMISSED)?.toLongOrNull() ?: 0L

    override fun commitDismissed(versionCode: Long) {
        PreferenceStore.put(KEY_DISMISSED, versionCode.toString())
    }
}
