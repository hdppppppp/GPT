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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gis.app.network.ApiException
import com.gis.app.network.GisApi
import com.gis.app.platform.clearCrashLog
import com.gis.app.platform.readCrashLog
import com.gis.app.resources.Res
import com.gis.app.resources.crash_clear
import com.gis.app.resources.crash_hint
import com.gis.app.resources.crash_title
import com.gis.app.resources.tab_create
import com.gis.app.resources.tab_profile
import com.gis.app.resources.tab_works
import com.gis.app.ui.coui.LocalPageBackdrop
import com.gis.app.ui.coui.rememberMaterialBackdropProvider
import com.gis.app.ui.coui.rememberPageBackdrop
import com.gis.app.ui.coui.rememberPopupMaterialBlur
import com.gis.app.ui.icons.AppIcons
import com.gis.app.ui.screens.CreateScreen
import com.gis.app.ui.screens.LoginScreen
import com.gis.app.ui.screens.ProfileScreen
import com.gis.app.ui.screens.WorksScreen
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.CircularProgressIndicator
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ThemeController
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun App() {
    // COUI 主题：固定深色 + 紫色种子 Monet 动态配色（ColorOS 17 观感）
    val controller = remember { ThemeController(ColorSchemeMode.MonetDark, keyColor = Color(0xFFA78BFA)) }
    COUITheme(controller = controller) {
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
            HomeShell(
                tab = tab,
                onTabChange = { tab = it },
                content = {
                    when (tab) {
                    AppTab.Create -> CreateScreen(onCreated = { tab = AppTab.Works })
                    AppTab.Works -> WorksScreen(onGoCreate = { tab = AppTab.Create })
                    AppTab.Profile -> ProfileScreen(username = username, onLogout = { doLogout() })
                    }
                },
            )
        }
    }
}

/** 登录后的主界面：COUI Scaffold + COUI 悬浮胶囊底栏（底栏材质模糊页面内容） */
@Composable
private fun HomeShell(
    tab: AppTab,
    onTabChange: (AppTab) -> Unit,
    content: @Composable () -> Unit,
) {
    val pageBackdrop = rememberPageBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(pageBackdrop)
    val popupBlur = rememberPopupMaterialBlur(pageBackdrop)

    Scaffold(
        containerColor = COUITheme.colorScheme.background,
        bottomBar = {
            // 底栏在页面录制之外，其材质可以模糊页面
            CompositionLocalProvider(
                LocalPageBackdrop provides pageBackdrop,
                LocalMaterialBackdrop provides materialBackdrop,
            ) {
                FloatingNavigationBar {
                    AppTab.entries.forEach { item ->
                        FloatingNavigationBarItem(
                            selected = tab == item,
                            onClick = { onTabChange(item) },
                            icon = item.icon,
                            label = stringResource(item.labelRes),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier),
        ) {
            CompositionLocalProvider(
                LocalPageBackdrop provides pageBackdrop,
                LocalMaterialBackdrop provides materialBackdrop,
                LocalPopupMaterialBlur provides popupBlur,
            ) {
                content()
            }
        }
    }
}

/** 底部导航的三个页签 */
enum class AppTab(val labelRes: StringResource, val icon: ImageVector) {
    Create(Res.string.tab_create, AppIcons.Create),
    Works(Res.string.tab_works, AppIcons.Works),
    Profile(Res.string.tab_profile, AppIcons.Profile),
}

/** 崩溃日志回显页 */
@Composable
private fun CrashLogScreen(log: String, onClear: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        BasicText(
            stringResource(Res.string.crash_title),
            style = COUITheme.textStyles.bodyL.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFFF87171),
        )
        BasicText(
            stringResource(Res.string.crash_hint),
            style = COUITheme.textStyles.bodyS,
            color = COUITheme.colorScheme.labelTertiary,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(COUITheme.colorScheme.cardBackground, RoundedCornerShape(8.dp))
                .padding(10.dp),
        ) {
            BasicText(log, style = COUITheme.textStyles.bodyS, color = COUITheme.colorScheme.labelPrimary)
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onClear,
            modifier = Modifier.fillMaxWidth(),
        ) {
            BasicText(
                stringResource(Res.string.crash_clear),
                style = COUITheme.textStyles.buttonM,
            )
        }
    }
}
