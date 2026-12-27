package com.avfusionapps.game_2048.shared

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.window.ComposeUIViewController
import com.avfusionapps.game_2048.shared.ui.App
import platform.UIKit.UIViewController

/**
 * Entry point for the iOS app: hosts the shared Compose game in a UIViewController.
 * [onFirstFrame] runs once the game is on screen, so the host can take its launch picture away.
 */
fun MainViewController(onFirstFrame: () -> Unit): UIViewController = ComposeUIViewController {
    App()
    LaunchedEffect(Unit) {
        repeat(3) { withFrameNanos { } } // the first frames compose and reach the screen
        onFirstFrame()
    }
}
