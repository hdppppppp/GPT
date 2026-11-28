package com.gis.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gis.app.network.ApiException
import com.gis.app.network.GisApi
import com.gis.app.platform.AppShell
import com.gis.app.platform.clearCrashLog
import com.gis.app.platform.readCrashLog
import com.gis.app.ui.screens.CreateScreen
import com.gis.app.ui.screens.LoginScreen
import com.gis.app.ui.screens.ProfileScreen
import com.gis.app.ui.screens.WorksScreen
import kotlinx.coroutines.launch

/** 底部导航的三个页签 */
enum class AppTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Create("创作", androidx.compose.material.icons.Icons.Filled.Edit),
    Works("作品", androidx.compose.material.icons.Icons.Filled.Image),
    Profile("我的", androidx.compose.material.icons.Icons.Filled.Person),
}

@Composable
fun App() {
    AppShell {
        // 上次启动如果崩溃了，先把堆栈显示出来（供远程排障）
        var crashLog by remember { mutableStateOf(readCrashLog()) }
        if (crashLog != null) {
            CrashLogScreen(
                log = crashLog!!,
                onClear = {
                    clearCrashLog()
                    crashLog = null
                },
            )
        } else {
            MainContent()
        }
    }
}

@Composable
private fun MainContent() {
    // null = 启动探测中：调一次任务接口判断本地会话 Cookie 是否仍有效
    var loggedIn by remember { mutableStateOf<Boolean?>(null) }
    var username by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    // 退出登录：先清空服务端会话 Cookie，再回到登录页
    fun doLogout() {
        scope.launch {
            runCatching { GisApi.logout() }
            username = ""
            loggedIn = false
        }
    }

    LaunchedEffect(Unit) {
        loggedIn = try {
            GisApi.tasks()
            true
        } catch (e: ApiException) {
            // 401 未登录；其他业务错误也先回登录页重新建立会话
            false
        } catch (e: Exception) {
            false // 网络不可用等，先回登录页
        }
    }

    when (val state = loggedIn) {
        null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        false -> LoginScreen(onLoggedIn = { name ->
            username = name
            loggedIn = true
        })
        true -> {
            var tab by remember { mutableStateOf(AppTab.Create) }
            com.gis.app.ui.screens.PlatformHomeScaffold(
                tab = tab,
                onTabChange = { tab = it },
            ) {
                when (tab) {
                    AppTab.Create -> CreateScreen(onCreated = { tab = AppTab.Works })
                    AppTab.Works -> WorksScreen()
                    AppTab.Profile -> ProfileScreen(username = username, onLogout = { doLogout() })
                }
            }
        }
    }
}

/** 崩溃日志回显页 */
@Composable
private fun CrashLogScreen(log: String, onClear: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Text(
            "App 上次启动时崩溃了",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error,
        )
        Text(
            "请把下面的报错完整截图/复制发给开发者：",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        Text(
            log,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(10.dp),
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = onClear, modifier = Modifier.fillMaxWidth()) {
            Text("清除日志并继续启动")
        }
    }
}
