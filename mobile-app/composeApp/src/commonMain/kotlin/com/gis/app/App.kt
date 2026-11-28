package com.gis.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.gis.app.network.ApiException
import com.gis.app.network.GisApi
import com.gis.app.ui.screens.CreateScreen
import com.gis.app.ui.screens.LoginScreen
import com.gis.app.ui.screens.ProfileScreen
import com.gis.app.ui.screens.WorksScreen
import com.gis.app.ui.theme.GisTheme

/** 底部导航的三个页签 */
enum class AppTab(val label: String, val icon: ImageVector) {
    Create("创作", Icons.Filled.Edit),
    Works("作品", Icons.Filled.Image),
    Profile("我的", Icons.Filled.Person),
}

@Composable
fun App() {
    GisTheme {
        // null = 启动探测中：调一次任务接口判断本地会话 Cookie 是否仍有效
        var loggedIn by remember { mutableStateOf<Boolean?>(null) }
        var username by remember { mutableStateOf("") }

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
            true -> MainScaffold(
                username = username,
                onLogout = {
                    username = ""
                    loggedIn = false
                },
            )
        }
    }
}

@Composable
private fun MainScaffold(
    username: String,
    onLogout: () -> Unit,
) {
    var tab by remember { mutableStateOf(AppTab.Create) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                AppTab.Create -> CreateScreen(onCreated = { tab = AppTab.Works })
                AppTab.Works -> WorksScreen()
                AppTab.Profile -> ProfileScreen(username = username, onLogout = onLogout)
            }
        }
    }
}
