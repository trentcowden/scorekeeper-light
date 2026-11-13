package com.trentcowden.scorekeeper

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

private const val EACH_PLAYER = "Each player"
private const val ALL_ONE_WAY = "All one way"

/** Settings for the next game, plus RESTART. Changing players or starting value starts a new game. */
class MenuScreen(sealedActivity: SealedLightActivity) : SimpleLightScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val game = GameStore.game.collectAsState().value ?: return
        ScreenScaffold {
            BackTopBar(title = "Settings", onBack = { goBack() })
            LightScrollView(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(start = 1f.gridUnitsAsDp()),
            ) {
                Setting("Players", game.players.toString()) {
                    val choices = Game.PLAYER_COUNTS.map { Choice("$it players", it) }
                    navigateTo(screenFactory = { ChoiceScreen(it, "Players", choices, game.players) }) { players ->
                        GameStore.update { g -> if (g.players == players) g else g.withSettings(players, g.startingValue) }
                    }
                }
                Setting("Starting value", game.startingValue.toString()) { chooseStartingValue(game) }
                val allOneWay = GameStore.allOneWay.collectAsState().value
                Setting("Facing", if (allOneWay) ALL_ONE_WAY else EACH_PLAYER) {
                    val choices = listOf(Choice(EACH_PLAYER, false), Choice(ALL_ONE_WAY, true))
                    navigateTo(screenFactory = { ChoiceScreen(it, "Facing", choices, allOneWay) }) {
                        GameStore.setAllOneWay(it)
                    }
                }
            }
            LightBottomBar(
                items = listOf(
                    null,
                    LightBarButton.Text(text = "RESTART", onClick = {
                        GameStore.update { it.restart() }
                        goBack()
                    }),
                    null,
                ),
            )
        }
    }

    private fun chooseStartingValue(game: Game) {
        navigateTo(screenFactory = { TextEditorScreen(it, "Starting value", game.startingValue.toString()) }) { typed ->
            typed.trim().toIntOrNull()?.takeIf { it in Game.STARTING_VALUE_RANGE }?.let(::setStartingValue)
        }
    }

    private fun setStartingValue(value: Int) {
        GameStore.update { g -> if (g.startingValue == value) g else g.withSettings(g.players, value) }
    }

    /** Weather-style setting row: small label over the current value; tap to change it. */
    @Composable
    private fun Setting(label: String, value: String, onClick: () -> Unit) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .lightClickable(onClick = onClick)
                .padding(vertical = 0.75f.gridUnitsAsDp()),
        ) {
            LightText(text = label, variant = LightTextVariant.Detail)
            LightText(text = value, variant = LightTextVariant.Heading)
        }
    }
}

/** One option in a [ChoiceScreen]. */
data class Choice<T : Any>(val label: String, val value: T)

/** A list of options in the stock Light style (large text, the current one underlined). */
class ChoiceScreen<T : Any>(
    sealedActivity: SealedLightActivity,
    private val title: String,
    private val choices: List<Choice<T>>,
    private val selected: T?,
) : SimpleLightScreen<T>(sealedActivity) {

    @Composable
    override fun Content() {
        ScreenScaffold {
            BackTopBar(title = title, onBack = { goBack() })
            LightScrollView(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(start = 1f.gridUnitsAsDp()),
            ) {
                choices.forEach { choice ->
                    LightText(
                        text = choice.label,
                        variant = LightTextVariant.Heading,
                        underline = choice.value == selected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .lightClickable { goBack(choice.value) }
                            .padding(vertical = 0.75f.gridUnitsAsDp()),
                    )
                }
            }
        }
    }
}
