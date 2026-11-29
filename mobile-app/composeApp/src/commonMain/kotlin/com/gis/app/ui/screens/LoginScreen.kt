package com.gis.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.rememberTextFieldState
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
import androidx.compose.ui.unit.sp
import com.gis.app.network.ApiException
import com.gis.app.network.GisApi
import com.gis.app.resources.*
import com.gis.app.ui.coui.couiTextStyle
import com.gis.app.ui.icons.AppIcons
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CircularProgressIndicator
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.TextField
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** 登录 / 注册页（COUI 组件） */
@Composable
fun LoginScreen(onLoggedIn: (String) -> Unit) {
    var mode by remember { mutableStateOf("login") } // login | register
    val username = rememberTextFieldState()
    val password = rememberTextFieldState()
    val confirm = rememberTextFieldState()
    var needsSetup by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        needsSetup = runCatching { GisApi.authNeedsSetup() }.getOrDefault(false)
    }

    fun submit() {
        if (busy) return
        val name = username.text.toString().trim()
        val pass = password.text.toString()
        scope.launch {
            busy = true
            try {
                if (name.length < 2) {
                    error = getString(Res.string.login_err_username)
                    return@launch
                }
                if (pass.length < 6) {
                    error = getString(Res.string.login_err_password)
                    return@launch
                }
                if (mode == "register" && confirm.text.toString() != pass) {
                    error = getString(Res.string.login_err_confirm)
                    return@launch
                }
                error = null
                if (mode == "register") {
                    GisApi.register(name, pass)
                } else {
                    GisApi.login(name, pass)
                }
                onLoggedIn(name)
            } catch (e: ApiException) {
                error = e.message
            } catch (e: Exception) {
                error = getString(Res.string.err_network)
            } finally {
                busy = false
            }
        }
    }

    Scaffold(containerColor = COUITheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = AppIcons.Works,
                contentDescription = null,
                tint = COUITheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(12.dp))
            BasicText(
                stringResource(Res.string.app_title),
                style = couiTextStyle(COUITheme.textStyles.bodyL.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold), COUITheme.colorScheme.primary),
            )
            BasicText(
                stringResource(
                    when {
                        needsSetup -> Res.string.login_subtitle_setup
                        mode == "register" -> Res.string.login_subtitle_register
                        else -> Res.string.login_subtitle_login
                    }
                ),
                style = couiTextStyle(COUITheme.textStyles.bodyM, COUITheme.colorScheme.labelSecondary),
                modifier = Modifier.padding(top = 6.dp, bottom = 24.dp),
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    TextField(
                        state = username,
                        label = stringResource(Res.string.login_username),
                        enabled = !needsSetup,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    TextField(
                        state = password,
                        label = stringResource(Res.string.login_password),
                        enabled = !needsSetup,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (mode == "register") {
                        Spacer(Modifier.height(12.dp))
                        TextField(
                            state = confirm,
                            label = stringResource(Res.string.login_confirm_password),
                            enabled = !needsSetup,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    error?.let {
                        Spacer(Modifier.height(10.dp))
                        BasicText(
                            it,
                            style = couiTextStyle(COUITheme.textStyles.bodyS, Color(0xFFF87171)),
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { submit() },
                        enabled = !busy && !needsSetup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        } else {
                            BasicText(
                                stringResource(if (mode == "register") Res.string.login_submit_register else Res.string.login_submit),
                                style = couiTextStyle(COUITheme.textStyles.buttonM),
                            )
                        }
                    }

                    if (!needsSetup) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                                .clickable {
                                    error = null
                                    mode = if (mode == "login") "register" else "login"
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                stringResource(if (mode == "login") Res.string.login_switch_register else Res.string.login_switch_login),
                                style = couiTextStyle(COUITheme.textStyles.bodyM, COUITheme.colorScheme.primary),
                                modifier = Modifier.padding(6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
