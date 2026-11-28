package com.gis.app.network

import io.ktor.client.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.cookies.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.*
import kotlinx.serialization.Serializable

/** 服务器地址：当前指向局域网内的后端主机（Android 模拟器访问宿主机用 http://10.0.2.2:3000） */
var baseUrl: String = "http://192.168.31.10:3000"

class ApiException(message: String, val statusCode: Int) : Exception(message)

/** 会话 Cookie 存储：保留引用以便退出登录时清空 */
val sessionCookies = AcceptAllCookiesStorage()

private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

// 惰性初始化：避免顶层属性在类加载阶段抛错导致 ExceptionInInitializerError 闪退
val apiClient: HttpClient by lazy {
    HttpClient {
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpCookies) {
            storage = sessionCookies
        }
    }
}

@Serializable
data class AuthStatusData(val needsSetup: Boolean = false)

@Serializable
data class TaskListData(val tasks: List<TaskDto> = emptyList())

@Serializable
data class TaskDto(
    val id: Long = 0,
    val taskId: String? = null,
    val model: String = "",
    val prompt: String = "",
    val images: List<String> = emptyList(),
    val aspectRatio: String? = null,
    val imageSize: String? = null,
    val quality: String? = null,
    val status: String = "IN_PROGRESS",
    val progress: Int = 0,
    val resultUrls: List<String> = emptyList(),
    val errorMessage: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class CreateTaskBody(
    val model: String,
    val prompt: String,
    val images: List<String>,
    val aspectRatio: String,
    val imageSize: String,
    val quality: String,
)

/** 后端统一响应 { code, msg, data }；code 为数字 0/200 成功，字符串为业务错误码 */
private suspend fun checkEnvelope(response: HttpResponse): JsonObject? {
    if (!response.status.isSuccess()) throw parseError(response)
    val text = runCatching { response.bodyAsText() }.getOrDefault("{}")
    val root = runCatching { json.parseToJsonElement(text).jsonObject }
        .getOrDefault(JsonObject(emptyMap()))
    val code = root["code"]?.jsonPrimitive?.contentOrNull ?: "0"
    if (code != "0" && code != "200") {
        val msg = root["msg"]?.jsonPrimitive?.contentOrNull ?: "请求失败"
        throw ApiException(msg, response.status.value)
    }
    return root["data"]?.jsonObject
}

private suspend fun parseError(response: HttpResponse): ApiException {
    val body = runCatching { response.bodyAsText() }.getOrDefault("")
    val msg = runCatching {
        json.parseToJsonElement(body).jsonObject["msg"]?.jsonPrimitive?.contentOrNull
    }.getOrNull()
    return ApiException(msg ?: "请求失败（HTTP ${response.status.value}）", response.status.value)
}

object GisApi {

    /** 是否需要初始化管理员（网页端登录页完成初始化） */
    suspend fun authNeedsSetup(): Boolean {
        val res = apiClient.get("$baseUrl/api/auth/status")
        val data = checkEnvelope(res)
        return data?.let { json.decodeFromJsonElement(AuthStatusData.serializer(), it) }?.needsSetup ?: false
    }

    suspend fun login(username: String, password: String) {
        checkEnvelope(apiClient.post("$baseUrl/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("username" to username, "password" to password))
        })
    }

    suspend fun register(username: String, password: String) {
        checkEnvelope(apiClient.post("$baseUrl/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("username" to username, "password" to password))
        })
    }

    suspend fun logout() {
        // 后端会下发 Max-Age=0 的 Set-Cookie 清除会话，本地存储随之失效
        runCatching {
            apiClient.post("$baseUrl/api/auth/logout")
        }
    }

    /** 提交生成任务，返回已入库的任务记录 */
    suspend fun createTask(body: CreateTaskBody): TaskDto {
        val data = checkEnvelope(apiClient.post("$baseUrl/api/generate") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }) ?: throw ApiException("响应缺少数据", 0)
        return json.decodeFromJsonElement(TaskDto.serializer(), data)
    }

    /** 当前用户最近 100 条任务 */
    suspend fun tasks(): List<TaskDto> {
        val data = checkEnvelope(apiClient.get("$baseUrl/api/tasks"))
            ?: return emptyList()
        return json.decodeFromJsonElement(TaskListData.serializer(), data).tasks
    }

    /** 单条任务详情（服务端会顺带向上游刷新进度） */
    suspend fun taskDetail(taskId: String): TaskDto {
        val data = checkEnvelope(apiClient.get("$baseUrl/api/tasks/$taskId"))
            ?: throw ApiException("任务不存在", 404)
        return json.decodeFromJsonElement(TaskDto.serializer(), data)
    }
}
