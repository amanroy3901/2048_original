package com.avfusionapps.game_2048.shared.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Whether the app is in front. The host app reports changes (SwiftUI's scenePhase on iOS), and screens react:
 * Time Attack pauses its clock, Classic flags its board as resumable, and reminders are re-planned.
 */
object AppLifecycle {
    var active by mutableStateOf(true)
        private set

    private val leaveListeners = mutableListOf<() -> Unit>()

    /**
     * Runs [action] each time the app stops being in front, straight from the system's callback: a locked phone
     * may never draw another frame, so work that must happen then can't wait for a recomposition.
     * Returns a function that removes it.
     */
    fun onLeave(action: () -> Unit): () -> Unit {
        leaveListeners.add(action)
        return { leaveListeners.remove(action) }
    }

    fun update(isActive: Boolean) {
        val left = active && !isActive
        active = isActive
        if (left) leaveListeners.toList().forEach { it() }
    }
}
