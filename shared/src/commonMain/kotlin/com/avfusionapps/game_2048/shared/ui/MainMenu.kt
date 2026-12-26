package com.avfusionapps.game_2048.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.avfusionapps.game_2048.shared.game.GameSettingsRepository
import com.avfusionapps.game_2048.shared.game.GameViewModel
import com.avfusionapps.game_2048.shared.game.Progress
import com.avfusionapps.game_2048.shared.platform.KeyValueStore
import com.avfusionapps.game_2048.shared.platform.Telemetry
import com.avfusionapps.game_2048.shared.platform.appVersion
import com.avfusionapps.game_2048.shared.platform.requestReview
import kotlinx.coroutines.delay

private const val REVIEW_KEY = "review_asked_version"

/** The main menu route: saved-game info from [game], everything else from the settings store; wired to [Nav]. */
@Composable
fun MainMenu(game: GameViewModel) {
    val name by GameSettingsRepository.playerNameFlow.collectAsState()
    val best by GameSettingsRepository.highScoreFlow.collectAsState()
    val coins by GameSettingsRepository.coinsFlow.collectAsState()
    val seen by GameSettingsRepository.seenSpritesFlow.collectAsState()
    val hasSaved by game.hasSavedGameFlow.collectAsState()
    val state by game.gameStateFlow.collectAsState()
    val stats by Progress.stats.collectAsState()
    var choosingBoard by remember { mutableStateOf(false) }
    var showCollection by remember { mutableStateOf(false) }
    val resumable = hasSaved && !state.isGameOver

    // Someone who keeps coming back and is doing well gets Apple's rating prompt, once per version.
    LaunchedEffect(Unit) {
        if (Telemetry.shouldAsk || stats.gamesPlayed < 6 || stats.biggestTile < 256) return@LaunchedEffect
        val version = appVersion()
        if (KeyValueStore.getString(REVIEW_KEY) == version) return@LaunchedEffect
        delay(1500)
        KeyValueStore.putString(REVIEW_KEY, version)
        requestReview()
    }
    if (choosingBoard) SpriteGridSizeDialog(
        currentSize = state.gridSize,
        replacesSave = resumable && state.moveCount > 0,
        onSizeSelected = { size ->
            choosingBoard = false
            game.updateGridSize(size)
            Nav.navigate("game?resume=false")
        },
        onDismiss = { choosingBoard = false }
    )
    if (showCollection) SpriteCollectionDialog(seen = seen, onDismiss = { showCollection = false })
    SpriteHomeScreen(
        playerName = name,
        coins = coins,
        best = best,
        hasSaved = resumable,
        savedScore = state.score,
        savedGrid = state.grid,
        spritesFound = seen.count { it in 2..2048 },
        actions = HomeActions(
            onContinue = { game.resumeSavedGame(); Nav.navigate("game?resume=true") },
            onNewClassic = { choosingBoard = true },
            onTimeAttack = { Nav.navigate("timeAttack") },
            onShooter = { Nav.navigate("dropMerge") },
            onProfile = { Nav.navigate("profile") },
            onSettings = { Nav.navigate("profile") },
            onCollection = { showCollection = true },
            onAchievements = { Nav.navigate("achievements") }
        )
    )
}
