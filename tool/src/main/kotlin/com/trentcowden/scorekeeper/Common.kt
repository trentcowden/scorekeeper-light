package com.trentcowden.scorekeeper

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.rememberKeyboardOptions
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightFullscreenModal
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextInputEditor
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp

/** Theme + background every screen shares (LightActivity doesn't theme screens itself). */
@Composable
fun ScreenScaffold(content: @Composable ColumnScope.() -> Unit) {
    val themeColors by LightThemeController.colors.collectAsState()
    LightTheme(colors = themeColors) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LightThemeTokens.colors.background),
            content = content,
        )
    }
}

/** Top bar with a back arrow and a title — the stock Light sub-screen header. */
@Composable
fun BackTopBar(title: String, onBack: () -> Unit) {
    LightTopBar(
        leftButton = LightBarButton.LightIcon(
            icon = LightIcons.BACK,
            onClick = onBack,
            contentDescription = "Back",
        ),
        center = LightTopBarCenter.Text(title),
        modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
    )
}

/**
 * Full-screen Light keyboard editor for a whole number in [range]. Returns the number, or
 * nothing on back. Input that isn't a number in range gets a message, then the editor again.
 */
class NumberEditorScreen(
    sealedActivity: SealedLightActivity,
    private val title: String,
    private val initialValue: Int,
    private val range: IntRange,
) : SimpleLightScreen<Int>(sealedActivity) {
    @Composable
    override fun Content() {
        val keyboardOptionsFlow = rememberKeyboardOptions()
        val textState = rememberTextFieldState(initialValue.toString())
        var invalid by remember { mutableStateOf(false) }
        val themeColors by LightThemeController.colors.collectAsState()
        LightTheme(colors = themeColors) {
            LightTextInputEditor(
                title = title,
                state = textState,
                keyboardOptionsFlow = keyboardOptionsFlow,
                onSubmit = { typed ->
                    val number = typed.toString().trim().toIntOrNull()?.takeIf { it in range }
                    if (number != null) goBack(number) else invalid = true
                },
                onBack = { goBack(null) },
                modifier = Modifier.background(LightThemeTokens.colors.background),
                submitLabel = "DONE",
                singleLine = true,
            )
            if (invalid) {
                LightFullscreenModal(
                    message = "Enter a whole number from ${range.first} to ${range.last}.",
                    onClose = { invalid = false },
                )
            }
        }
    }
}

/** Yes/no question in the stock Light style. Returns true for CONFIRM, false for the back arrow. */
class ConfirmScreen(
    sealedActivity: SealedLightActivity,
    private val question: String,
) : SimpleLightScreen<Boolean>(sealedActivity) {
    @Composable
    override fun Content() {
        ScreenScaffold {
            BackTopBar(title = "", onBack = { goBack(false) })
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 2f.gridUnitsAsDp()),
                contentAlignment = Alignment.Center,
            ) {
                LightText(text = question, variant = LightTextVariant.Copy, align = TextAlign.Center)
            }
            LightBottomBar(
                items = listOf(null, LightBarButton.Text(text = "CONFIRM", onClick = { goBack(true) }), null),
            )
        }
    }
}
