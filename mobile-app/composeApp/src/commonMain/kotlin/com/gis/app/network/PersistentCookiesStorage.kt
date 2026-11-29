package com.gis.app.network

import com.gis.app.platform.PreferenceStore
import io.ktor.client.plugins.cookies.CookieStorage
import io.ktor.http.Cookie
import io.ktor.http.CookieEncoding
import io.ktor.http.Url
import io.ktor.util.date.GMTDate
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 持久化 Cookie 存储：会话 Cookie 写入 PreferenceStore，
 * 冷启动后自动恢复，避免每次打开 App 都要重新登录。
 */
class PersistentCookiesStorage(
    private val store: PreferenceStore,
    private val storageKey: String = "http_cookies",
) : CookieStorage {

    private val mutex = Mutex()
    private val cookies = mutableListOf<Cookie>()
    private var loaded = false

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        store.get(storageKey)?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching {
                raw.split("\n").forEach { line ->
                    val parts = line.split('\t')
                    if (parts.size >= 5) {
                        cookies += Cookie(
                            name = parts[0],
                            value = parts[1],
                            domain = parts[2],
                            path = parts[3],
                            encoding = CookieEncoding.Raw,
                            expires = GMTDate(parts[4].toLongOrNull() ?: Long.MAX_VALUE),
                        )
                    }
                }
            }
        }
    }

    private fun persist() {
        val raw = cookies.joinToString("\n") { c ->
            listOf(
                c.name,
                c.value,
                c.domain,
                c.path,
                (c.expires?.timestamp ?: Long.MAX_VALUE).toString(),
            ).joinToString("\t")
        }
        store.put(storageKey, raw)
    }

    override suspend fun get(requestUrl: Url): List<Cookie> = mutex.withLock {
        ensureLoaded()
        val now = GMTDate().timestamp
        cookies.filter { c ->
            val exp = c.expires?.timestamp
            (exp == null || exp > now) &&
                requestUrl.host.endsWith(c.domain.removePrefix(".")) &&
                requestUrl.encodedPath.startsWith(c.path.ifEmpty { "/" })
        }
    }

    override suspend fun addCookie(requestUrl: Url, cookie: Cookie) = mutex.withLock {
        ensureLoaded()
        val effective = cookie.copy(
            domain = cookie.domain.ifEmpty { requestUrl.host },
            path = cookie.path.ifEmpty { "/" },
        )
        cookies.removeAll { it.name == effective.name }
        cookies.add(effective)
        persist()
    }

    override fun close() {
        // 无需释放
    }
}
