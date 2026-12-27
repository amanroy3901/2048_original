package com.avfusionapps.game_2048.shared.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.avfusionapps.game_2048.shared.game.DropMergeViewModel
import com.avfusionapps.game_2048.shared.game.GameViewModel
import com.avfusionapps.game_2048.shared.game.PlayReminders
import com.avfusionapps.game_2048.shared.game.Progress
import com.avfusionapps.game_2048.shared.game.SpriteSfx
import com.avfusionapps.game_2048.shared.game.TimeAttackViewModel
import com.avfusionapps.game_2048.shared.platform.AppLifecycle
import com.avfusionapps.game_2048.shared.platform.Telemetry
import com.avfusionapps.game_2048.shared.sprites.ProvideSpriteClock

// Material tracks body text out by 0.5sp for Roboto; the system font on iOS is already spaced for its size.
private val GameTypography = Typography().let { it.copy(bodyLarge = it.bodyLarge.copy(letterSpacing = 0.sp)) }

/** The whole game: one set of view models, the sprite clock, and a screen per Nav route. */
@Composable
fun App() {
    val game = remember { GameViewModel() }
    val timeAttack = remember { TimeAttackViewModel() }
    val dropMerge = remember { DropMergeViewModel() }
    LaunchedEffect(Unit) { SpriteSfx.loadAll() }
    remember { Telemetry.ensureLoaded() }
    LaunchedEffect(AppLifecycle.active) {
        if (AppLifecycle.active) Progress.checkDay() // a new day may have started while the app was in the background
    }
    DisposableEffect(Unit) {
        val remove = AppLifecycle.onLeave {
            game.saveCurrentGameState()
            PlayReminders.plan(game.gameState)
        }
        onDispose { remove() }
    }
    MaterialTheme(colorScheme = darkColorScheme(), typography = GameTypography) {
        ProvideSpriteClock {
            Box(Modifier.fillMaxSize().background(Color(0xFF1A0E45))) {
            TabletFrame {
                AnimatedContent(
                    targetState = Nav.route,
                    transitionSpec = {
                        (fadeIn(tween(220, delayMillis = 60)) + scaleIn(tween(280, delayMillis = 60), initialScale = 0.97f)) togetherWith fadeOut(tween(140))
                    },
                    label = "screen"
                ) { route ->
                // Dialogs are layers of their own and don't fade with their screen, so a leaving screen hides them.
                CompositionLocalProvider(LocalScreenIsCurrent provides (route == Nav.route)) {
                val zoom = LocalTablet.current.screenZoom
                when (route) {
                    "game?resume=true" -> Zoomed(zoom) { ClassicScreen(game, resume = true) }
                    "game?resume=false" -> Zoomed(zoom) { ClassicScreen(game, resume = false) }
                    "timeAttack" -> Zoomed(zoom) { TimeAttackScreen(timeAttack) }
                    "dropMerge" -> Zoomed(zoom) { ShooterScreen(dropMerge) }
                    "achievements" -> Zoomed(if (LocalTablet.current.isTablet) zoom * 1.2f else 1f) { AchievementsScreen() }
                    "profile" -> Zoomed(if (LocalTablet.current.isTablet) zoom * 1.1f else 1f) { ProfileScreen() }
                    else -> MainMenu(game)
                }
                }
                }
                CardZoom { ProgressCelebrations() }
                ConsentPrompt()
            }
            }
        }
    }
}
