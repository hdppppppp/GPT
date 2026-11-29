package com.gis.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gis.app.resources.Res
import com.gis.app.resources.profile_about
import com.gis.app.resources.profile_about_footer
import com.gis.app.resources.profile_appearance
import com.gis.app.resources.profile_category_account
import com.gis.app.resources.profile_theme_mode
import com.gis.app.resources.profile_logout
import com.gis.app.resources.profile_logout_footer
import com.gis.app.resources.profile_title
import com.gis.app.resources.profile_version
import com.gis.app.resources.theme_dark
import com.gis.app.resources.theme_follow_system
import com.gis.app.resources.theme_light
import com.gis.app.ui.coui.CouiPage
import com.gis.app.ui.coui.couiTextStyle
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.preference.OverlayDropdownPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.theme.COUITheme
import org.jetbrains.compose.resources.stringResource

/** 「我的」页：COUI 设置页风格（分组卡片 + 偏好行）+ 外观设置 */
@Composable
fun ProfileScreen(
    username: String,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    onLogout: () -> Unit,
) {
    val modeKeys = listOf("system", "light", "dark")
    val themeOptions = listOf(
        stringResource(Res.string.theme_follow_system),
        stringResource(Res.string.theme_light),
        stringResource(Res.string.theme_dark),
    )

    CouiPage(title = stringResource(Res.string.profile_title)) {
        item(key = "appearance-title") {
            PreferenceCategory(stringResource(Res.string.profile_appearance))
        }
        item(key = "appearance-card") {
            Card(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
            ) {
                CardListGroup {
                    item {
                        OverlayDropdownPreference(
                            title = stringResource(Res.string.profile_theme_mode),
                            items = themeOptions,
                            selectedIndex = modeKeys.indexOf(themeMode).coerceAtLeast(0),
                            onSelectedIndexChange = { onThemeModeChange(modeKeys[it]) },
                        )
                    }
                }
            }
        }
        item(key = "account-title") {
            PreferenceCategory(stringResource(Res.string.profile_category_account))
        }
        item(key = "account-card") {
            Card(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 4.dp),
            ) {
                CardListGroup {
                    item { BasicComponent(title = username) }
                    item {
                        BasicComponent(
                            title = stringResource(Res.string.profile_logout),
                            onClick = onLogout,
                        )
                    }
                }
            }
            BasicText(
                stringResource(Res.string.profile_logout_footer),
                style = couiTextStyle(COUITheme.textStyles.bodyS, COUITheme.colorScheme.labelTertiary),
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .padding(top = 4.dp),
            )
        }
        item(key = "about-title") {
            PreferenceCategory(stringResource(Res.string.profile_about))
        }
        item(key = "about-card") {
            Card(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
            ) {
                CardListGroup {
                    item {
                        BasicComponent(
                            title = stringResource(Res.string.profile_version),
                            summary = stringResource(Res.string.profile_about_footer),
                            endActions = {
                                BasicText(
                                    "1.0",
                                    style = couiTextStyle(COUITheme.textStyles.bodyM, COUITheme.colorScheme.labelTertiary),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
