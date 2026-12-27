package com.avfusionapps.game_2048.shared.platform

/** Small key-value store (SharedPreferences on Android, NSUserDefaults on iOS) for saves, stats and settings. */
expect object KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun getInt(key: String, default: Int = 0): Int
    fun putInt(key: String, value: Int)
    fun getBool(key: String, default: Boolean = false): Boolean
    fun putBool(key: String, value: Boolean)
}

/** Plays the game's short sound effects (files under composeResources/files, e.g. "sfx_sprite_pop.wav"). */
expect object SoundPlayer {
    /** Loads the bytes of every effect once; called by the app at start. */
    fun preload(name: String, bytes: ByteArray)
    fun play(name: String, rate: Float = 1f, volume: Float = 1f)
}

/** Wall-clock milliseconds. */
expect fun nowMillis(): Long

/** Today's local date as "yyyy-MM-dd" (daily challenge key). */
expect fun todayKey(): String

/** Time left until the local date changes. */
expect fun millisToMidnight(): Long

/** Light haptic tap. */
expect fun hapticTap()

/** Opens a web or mailto link in the system app for it. */
expect fun openUrl(url: String)

/** Asks the system for its rating prompt; the system decides whether to show it. */
expect fun requestReview()

/** Version shown in Profile, e.g. "1.0.0". */
expect fun appVersion(): String

/** One local reminder: [text] shown at 19:00 local time, [days] days from today. */
data class Reminder(val days: Int, val text: String)

/** Local notifications that invite the player back. Nothing is ever sent from a server. */
expect object Reminders {
    /** Asks for permission if needed; [onResult] runs on the main thread. */
    fun requestPermission(onResult: (granted: Boolean) -> Unit)
    /** Replaces everything pending with [items]. */
    fun schedule(items: List<Reminder>)
    fun cancelAll()
}
