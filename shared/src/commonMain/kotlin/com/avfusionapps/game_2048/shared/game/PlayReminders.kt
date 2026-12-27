package com.avfusionapps.game_2048.shared.game

import com.avfusionapps.game_2048.shared.platform.Reminder
import com.avfusionapps.game_2048.shared.platform.Reminders

/**
 * Optional reminders (off until the player turns them on in Profile), with the Android app's texts and rhythm:
 * 1, 3, 7 and 14 days after the last visit, then once more a month later. They are re-planned every time the
 * app goes to the background, so nobody who is playing gets one.
 */
object PlayReminders {
    private val DAYS = listOf(1, 3, 7, 14, 44)

    fun plan(state: GameState) {
        if (!GameSettingsRepository.remindersEnabledFlow.value) return
        Reminders.schedule(DAYS.mapIndexed { i, d -> Reminder(d, text(i, state)) })
    }

    /** The Profile switch. [onResult] gets false when the system permission is missing. */
    fun setEnabled(on: Boolean, onResult: (Boolean) -> Unit) {
        if (!on) {
            GameSettingsRepository.updateRemindersEnabled(false)
            Reminders.cancelAll()
            onResult(true)
            return
        }
        Reminders.requestPermission { granted ->
            GameSettingsRepository.updateRemindersEnabled(granted)
            onResult(granted)
        }
    }

    internal fun text(step: Int, state: GameState): String {
        val name = GameSettingsRepository.playerNameFlow.value
        val hi = if (name.isNotBlank() && name != GameSettingsRepository.DEFAULT_PLAYER_NAME) "$name, " else ""
        val best = GameSettingsRepository.highScoreFlow.value
        val tile = state.grid.maxOfOrNull { row -> row.maxOrNull() ?: 0 } ?: 0
        val score = formatThousands(state.score)
        val text = when {
            state.moveCount > 0 && !state.isGameOver -> when (step % 3) {
                0 -> "${hi}Blaze kept your board warm: tile $tile, score $score. One more go? 🔥"
                1 -> "${hi}your sprites are napping at $score points. Swipe to wake them up 💤"
                else -> "${hi}your $tile sprite is waiting for its twin. Finish the game! ✨"
            }
            best > 0 -> when (step % 3) {
                0 -> "Blaze bets you can't beat ${formatThousands(best)}. Prove him wrong 🔥"
                1 -> "${hi}your best is ${formatThousands(best)}. The Ember King is waiting 👑"
                else -> "Drip, Sprig and Sunny want a rematch. Go beat ${formatThousands(best)}! 💧🌱☀️"
            }
            else -> when (step % 3) {
                0 -> "${hi}the sprites are bored without you. Come merge some! 🎮"
                1 -> "Today's daily challenge is ready, and Blaze has coins for you 🪙"
                else -> "Quick game? Swipe, merge, evolve ✨"
            }
        }
        return text.replaceFirstChar { it.uppercase() }
    }
}
