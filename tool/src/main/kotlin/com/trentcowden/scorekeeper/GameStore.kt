package com.trentcowden.scorekeeper

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The one game, shared by every screen and kept for the life of the process.
 * Every change is saved, so a game survives the tool being closed or the phone restarting.
 */
object GameStore {
    private const val TAG = "GameStore"
    private val PLAYERS = intPreferencesKey("players")
    // Key names date from when this was life-only; changing them would drop saved games.
    private val STARTING_VALUE = intPreferencesKey("starting_life")
    private val SCORES = stringPreferencesKey("lives")
    private val ALL_ONE_WAY = booleanPreferencesKey("all_one_way")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _game = MutableStateFlow<Game?>(null)

    /** Null until the saved game has been read. */
    val game: StateFlow<Game?> = _game.asStateFlow()

    private val _allOneWay = MutableStateFlow(false)

    /**
     * True when every panel faces the bottom of the phone (one person keeping score) instead of
     * each player's seat. Only changes the board's look, never the game.
     */
    val allOneWay: StateFlow<Boolean> = _allOneWay.asStateFlow()

    private var started = false
    private var dataStore: DataStore<Preferences>? = null

    fun start(dataStore: DataStore<Preferences>) {
        if (started) return
        started = true
        this.dataStore = dataStore
        scope.launch {
            val saved = runCatching { dataStore.data.first() }
                .onFailure { Log.w(TAG, "Couldn't read the saved game", it) }
                .getOrNull()
            _allOneWay.value = saved?.get(ALL_ONE_WAY) ?: false
            val loaded = Game.restore(saved?.get(PLAYERS), saved?.get(STARTING_VALUE), saved?.get(SCORES))
            _game.compareAndSet(null, loaded)
            // Save after each change. StateFlow is conflated, so a burst of taps never queues up writes.
            // Nothing is written until something changes, so a failed read doesn't overwrite the saved game.
            _game.filterNotNull().dropWhile { it == loaded }.collect { g ->
                runCatching {
                    dataStore.edit {
                        it[PLAYERS] = g.players
                        it[STARTING_VALUE] = g.startingValue
                        it[SCORES] = Game.encodeScores(g.scores)
                    }
                }.onFailure { Log.w(TAG, "Couldn't save the game", it) }
            }
        }
    }

    fun setAllOneWay(value: Boolean) {
        _allOneWay.value = value
        val store = dataStore ?: return
        scope.launch {
            runCatching { store.edit { it[ALL_ONE_WAY] = value } }
                .onFailure { Log.w(TAG, "Couldn't save the facing setting", it) }
        }
    }

    fun update(change: (Game) -> Game) {
        while (true) {
            val current = _game.value ?: return
            if (_game.compareAndSet(current, change(current))) return
        }
    }
}
