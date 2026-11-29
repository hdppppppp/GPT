package com.gis.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gis.app.network.ApiException
import com.gis.app.network.CreateTaskBody
import com.gis.app.network.GisApi
import com.gis.app.resources.*
import com.gis.app.ui.coui.CouiPage
import com.gis.app.ui.coui.couiTextStyle
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.TextField
import io.github.suqi8.coui.kmp.preference.OverlayDropdownPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.stringResource

private val MODELS = listOf("gpt-image-2", "gpt-image-2.5-flare", "gpt-image-2.5-sunburst")
private val RATIOS = listOf("1:1", "4:3", "3:4", "16:9", "9:16", "3:2", "2:3", "2:1", "1:2")
private val SIZES = listOf("1K", "2K", "4K")
private val QUALITIES = listOf("low", "medium", "high")

/** 创作页：提示词 + 参数（COUI 下拉偏好行）+ 参考图 + 提交 */
@Composable
fun CreateScreen(onCreated: () -> Unit) {
    val prompt = rememberTextFieldState()
    val refUrl = rememberTextFieldState()
    var model by remember { mutableStateOf(MODELS.first()) }
    var ratio by remember { mutableStateOf(RATIOS.first()) }
    var size by remember { mutableStateOf(SIZES.first()) }
    var quality by remember { mutableStateOf(QUALITIES.first()) }
    var submitting by remember { mutableStateOf(false) }
    val snackbarHostState = remember { io.github.suqi8.coui.kmp.basic.SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val titleText = stringResource(Res.string.create_title)
    val subtitleText = stringResource(Res.string.create_subtitle)
    val promptLabel = stringResource(Res.string.create_prompt_label)
    val promptPlaceholder = stringResource(Res.string.create_prompt_placeholder)
    val paramCategory = stringResource(Res.string.create_param_category)
    val modelLabel = stringResource(Res.string.create_param_model)
    val ratioLabel = stringResource(Res.string.create_param_ratio)
    val sizeLabel = stringResource(Res.string.create_param_size)
    val qualityLabel = stringResource(Res.string.create_param_quality)
    val noteText = stringResource(Res.string.create_param_note)
    val refCategory = stringResource(Res.string.create_ref_category)
    val refLabel = stringResource(Res.string.create_ref_label)
    val refPlaceholder = "https://example.com/image-1.png"
    val submitText = stringResource(Res.string.create_submit)
    val submittedText = stringResource(Res.string.create_submitted)
    val errPrompt = stringResource(Res.string.create_err_prompt)
    val errNetwork = stringResource(Res.string.err_network)
    val submittingText = stringResource(Res.string.create_submitting)

    fun submit() {
        if (submitting) return
        val text = prompt.text.toString().trim()
        if (text.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar(errPrompt) }
            return
        }
        val images = refUrl.text.toString().trim().takeIf { it.startsWith("http") }?.let { listOf(it) } ?: emptyList()

        scope.launch {
            submitting = true
            try {
                GisApi.createTask(
                    CreateTaskBody(
                        model = model,
                        prompt = text,
                        images = images,
                        aspectRatio = ratio,
                        imageSize = size,
                        quality = quality,
                    )
                )
                snackbarHostState.showSnackbar(submittedText)
                prompt.edit { replace(0, prompt.text.length, "") }
                refUrl.edit { replace(0, refUrl.text.length, "") }
                onCreated()
            } catch (e: ApiException) {
                snackbarHostState.showSnackbar(e.message ?: submittedText)
            } catch (e: Exception) {
                snackbarHostState.showSnackbar(errNetwork)
            } finally {
                submitting = false
            }
        }
    }

    CouiPage(
        title = titleText,
        snackbarHostState = snackbarHostState,
        modifier = Modifier.imePadding(),
    ) {
        item(key = "subtitle") {
            BasicText(
                subtitleText,
                style = couiTextStyle(COUITheme.textStyles.bodyM, COUITheme.colorScheme.labelSecondary),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        item(key = "prompt") {
            Card(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    BasicText(
                        promptLabel,
                        style = couiTextStyle(COUITheme.textStyles.bodyM, COUITheme.colorScheme.labelPrimary),
                    )
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        state = prompt,
                        label = promptPlaceholder,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "params") {
            PreferenceCategory(paramCategory)
            Card(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 4.dp)) {
                CardListGroup {
                    item { OverlayDropdownPreference(title = modelLabel, items = MODELS.toList(), selectedIndex = MODELS.indexOf(model), onSelectedIndexChange = { model = MODELS[it] }) }
                    item { OverlayDropdownPreference(title = ratioLabel, items = RATIOS.toList(), selectedIndex = RATIOS.indexOf(ratio), onSelectedIndexChange = { ratio = RATIOS[it] }) }
                    item { OverlayDropdownPreference(title = sizeLabel, items = SIZES.toList(), selectedIndex = SIZES.indexOf(size), onSelectedIndexChange = { size = SIZES[it] }) }
                    item { OverlayDropdownPreference(title = qualityLabel, items = QUALITIES.toList(), selectedIndex = QUALITIES.indexOf(quality), onSelectedIndexChange = { quality = QUALITIES[it] }) }
                }
            }
            BasicText(
                noteText,
                style = couiTextStyle(COUITheme.textStyles.bodyS, COUITheme.colorScheme.labelTertiary),
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
        item(key = "ref") {
            PreferenceCategory(refCategory)
            Card(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    BasicText(
                        refLabel,
                        style = couiTextStyle(COUITheme.textStyles.bodyM, COUITheme.colorScheme.labelPrimary),
                    )
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        state = refUrl,
                        label = refPlaceholder,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "submit") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Button(
                    onClick = { submit() },
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    BasicText(
                        if (submitting) submittingText else submitText,
                        style = couiTextStyle(COUITheme.textStyles.buttonM),
                    )
                }
            }
        }
    }
}
