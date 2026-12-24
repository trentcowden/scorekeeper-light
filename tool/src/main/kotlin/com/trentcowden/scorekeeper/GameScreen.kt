package com.trentcowden.scorekeeper

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LocalHapticsEnabled
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** How long the "+3" next to a score stays up after the last tap. */
private const val RECENT_CHANGE_MS = 2_500L

class GameViewModel : LightViewModel<Unit>() {
    private val _recent = MutableStateFlow<Map<Int, Int>>(emptyMap())

    /** Running total of each player's latest taps, so "+3" shows three quick taps at a glance. */
    val recent: StateFlow<Map<Int, Int>> = _recent
    private val clearJobs = mutableMapOf<Int, Job>()

    fun adjust(player: Int, delta: Int) {
        val before = GameStore.game.value ?: return
        GameStore.update { it.adjust(player, delta) }
        // What really changed: less than asked for, or nothing, at the highest and lowest score.
        val change = before.adjust(player, delta).scores[player] - before.scores[player]
        if (change == 0) return
        _recent.value += player to ((_recent.value[player] ?: 0) + change)
        clearJobs[player]?.cancel()
        clearJobs[player] = viewModelScope.launch {
            delay(RECENT_CHANGE_MS)
            _recent.value -= player
        }
    }

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        // Back from the menu (maybe a restart) or the tool reopened: old deltas mean nothing now.
        clearJobs.values.forEach { it.cancel() }
        clearJobs.clear()
        _recent.value = emptyMap()
    }
}

@InitialScreen
class GameScreen(sealedActivity: SealedLightActivity) : LightScreen<Unit, GameViewModel>(sealedActivity) {

    private val vibrator = sealedActivity.vibrator

    override val viewModelClass = GameViewModel::class.java
    override fun createViewModel(): GameViewModel {
        GameStore.start(lightContext.dataStore)
        return GameViewModel()
    }

    @Composable
    override fun Content() {
        val game by GameStore.game.collectAsState()
        val recent by viewModel.recent.collectAsState()
        val allOneWay by GameStore.allOneWay.collectAsState()
        ScreenScaffold {
            val g = game ?: return@ScreenScaffold // reading the saved game takes a moment
            Box(Modifier.fillMaxSize().keepScreenOn()) {
                val hapticsOn = LocalHapticsEnabled.current
                Board(g, recent, allOneWay, onAdjust = viewModel::adjust, haptic = { if (hapticsOn) vibrator.click() })
                MenuButton(
                    modifier = Modifier.align(Alignment.Center),
                    onClick = { navigateTo(screenFactory = { SettingsScreen(it) }) },
                )
            }
        }
    }
}

/**
 * Lays the players out around a phone lying flat on the table. Each panel is turned to face
 * its player, so "right side adds, left side subtracts" holds from where they sit, unless
 * [allOneWay] is set, in which case every panel faces the bottom of the phone.
 */
@Composable
private fun Board(
    game: Game,
    recent: Map<Int, Int>,
    allOneWay: Boolean,
    onAdjust: (Int, Int) -> Unit,
    haptic: () -> Unit,
) {
    @Composable
    fun Player(index: Int, quarterTurns: Int, modifier: Modifier) = PlayerPanel(
        score = game.scores[index],
        recentChange = recent[index],
        // Facing one way, the top row's bottom edge is the middle of the phone, under the menu button.
        changeAbove = allOneWay && index < (if (game.players == 2) 1 else 2),
        onAdjust = { onAdjust(index, it) },
        haptic = haptic,
        modifier = modifier.fillMaxSize().rotateQuarters(if (allOneWay) 0 else quarterTurns),
    )

    Column(Modifier.fillMaxSize()) {
        when (game.players) {
            2 -> {
                Player(0, quarterTurns = 2, Modifier.weight(1f))
                HorizontalDivider()
                Player(1, quarterTurns = 0, Modifier.weight(1f))
            }
            3 -> {
                Row(Modifier.weight(1f)) {
                    Player(0, quarterTurns = 1, Modifier.weight(1f))
                    VerticalDivider()
                    Player(1, quarterTurns = 3, Modifier.weight(1f))
                }
                HorizontalDivider()
                Player(2, quarterTurns = 0, Modifier.weight(1f))
            }
            else -> {
                Row(Modifier.weight(1f)) {
                    Player(0, quarterTurns = 1, Modifier.weight(1f))
                    VerticalDivider()
                    Player(1, quarterTurns = 3, Modifier.weight(1f))
                }
                HorizontalDivider()
                Row(Modifier.weight(1f)) {
                    Player(2, quarterTurns = 1, Modifier.weight(1f))
                    VerticalDivider()
                    Player(3, quarterTurns = 3, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PlayerPanel(
    score: Int,
    recentChange: Int?,
    changeAbove: Boolean,
    onAdjust: (Int) -> Unit,
    haptic: () -> Unit,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier) {
        // The left half subtracts, the right half adds: 1 per tap, 10 per hold.
        Box(Modifier.fillMaxSize().scoreGestures(onAdjust, haptic))
        val markPadding = 1.5f.gridUnitsAsDp()
        LightText(
            text = "−",
            variant = LightTextVariant.Subtitle,
            lighten = true,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = markPadding),
        )
        LightText(
            text = "+",
            variant = LightTextVariant.Subtitle,
            lighten = true,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = markPadding),
        )

        // Keep a strip free at the player's edge for the recent change, normally below the number,
        // since above it would point at the middle of the table, under the menu button.
        val changeRow = 3f.gridUnitsAsDp()
        val numberSize = scoreTextSize(score.toString().length, maxWidth - 8f.gridUnitsAsDp(), maxHeight - changeRow * 2)
        Text(
            text = Game.format(score),
            color = LightThemeTokens.colors.content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            style = LightThemeTokens.typography.title.let { title ->
                with(LocalDensity.current) {
                    title.copy(
                        fontSize = numberSize.toSp(),
                        lineHeight = numberSize.toSp(),
                        fontFeatureSettings = "tnum",
                    )
                }
            },
            modifier = Modifier.align(Alignment.Center),
        )
        if (recentChange != null && recentChange != 0) {
            Box(
                Modifier.align(if (changeAbove) Alignment.TopCenter else Alignment.BottomCenter).height(changeRow),
                contentAlignment = Alignment.Center,
            ) {
                LightText(
                    text = if (recentChange > 0) "+$recentChange" else Game.format(recentChange),
                    variant = LightTextVariant.Heading,
                    lighten = true,
                )
            }
        }
    }
}

/** How long a press must last to count as a hold, and how often a held press repeats. */
private const val HOLD_MS = 500L
private const val HOLD_REPEAT_MS = 500L
private const val HOLD_STEP = 10

/**
 * Tap: ±1. Hold: ±10 at once, then another ±10 every half second until released.
 * The sign depends on which half the finger went down on. Buzzes on every change.
 */
private fun Modifier.scoreGestures(onAdjust: (Int) -> Unit, haptic: () -> Unit): Modifier = composed {
    // Every change recomposes with fresh lambdas; restarting the gesture then would end a hold.
    val adjust by rememberUpdatedState(onAdjust)
    val buzz by rememberUpdatedState(haptic)
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val sign = if (down.position.x < size.width / 2f) -1 else 1
            buzz()
            var wait = HOLD_MS
            var held = false
            while (true) {
                // Finished: lifted (or the gesture was taken away). Timed out: still held down.
                var finished = false
                val lifted = withTimeoutOrNull(wait) {
                    waitForUpOrCancellation().also { finished = true }
                }
                if (finished) {
                    if (lifted != null && !held) adjust(sign)
                    break
                }
                held = true
                buzz()
                adjust(sign * HOLD_STEP)
                wait = HOLD_REPEAT_MS
            }
        }
    }
}

/** As big as the panel allows, shrinking for long numbers so "-12" or "100" still fits. */
private fun scoreTextSize(chars: Int, width: Dp, height: Dp): Dp {
    // Tabular digits in the Light font are roughly 0.6 em wide.
    val byWidth = width / (maxOf(chars, 2) * 0.6f)
    return min(byWidth, height * 0.85f)
}

@Composable
private fun MenuButton(modifier: Modifier, onClick: () -> Unit) {
    val colors = LightThemeTokens.colors
    Box(
        modifier = modifier
            .size(4f.gridUnitsAsDp())
            .clip(CircleShape)
            .background(colors.background)
            .border(0.15f.gridUnitsAsDp(), colors.contentSecondary, CircleShape)
            .lightClickable(onClickLabel = "Menu", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_menu),
            contentDescription = "Menu",
            tint = colors.content,
            modifier = Modifier.size(2f.gridUnitsAsDp()),
        )
    }
}

@Composable
private fun ColumnScope.HorizontalDivider() {
    Box(Modifier.fillMaxWidth().height(0.1f.gridUnitsAsDp()).background(LightThemeTokens.colors.contentSecondary))
}

@Composable
private fun RowScope.VerticalDivider() {
    Box(Modifier.fillMaxHeight().width(0.1f.gridUnitsAsDp()).background(LightThemeTokens.colors.contentSecondary))
}

/**
 * Turns the content by [quarterTurns] × 90° clockwise. Unlike Modifier.rotate, a quarter turn
 * also swaps the width and height the content is laid out in, and taps land where they're drawn.
 */
private fun Modifier.rotateQuarters(quarterTurns: Int): Modifier {
    val turns = quarterTurns.mod(4)
    if (turns == 0) return this
    return layout { measurable, constraints ->
        val sideways = turns % 2 == 1
        val placeable = measurable.measure(
            if (sideways) {
                Constraints(
                    minWidth = constraints.minHeight,
                    maxWidth = constraints.maxHeight,
                    minHeight = constraints.minWidth,
                    maxHeight = constraints.maxWidth,
                )
            } else constraints,
        )
        val width = if (sideways) placeable.height else placeable.width
        val height = if (sideways) placeable.width else placeable.height
        layout(width, height) {
            // Center the content on this box, then spin it around its own center.
            placeable.placeWithLayer((width - placeable.width) / 2, (height - placeable.height) / 2) {
                rotationZ = 90f * turns
            }
        }
    }
}
