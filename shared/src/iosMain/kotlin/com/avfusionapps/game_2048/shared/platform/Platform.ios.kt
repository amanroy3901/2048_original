package com.avfusionapps.game_2048.shared.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.Foundation.NSBundle
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.NSTimeZone
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.Foundation.dateByAddingTimeInterval
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeIntervalSinceNow
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create

actual object KeyValueStore {
    private val d = NSUserDefaults.standardUserDefaults
    actual fun getString(key: String): String? = d.stringForKey(key)
    actual fun putString(key: String, value: String) = d.setObject(value, key)
    actual fun getInt(key: String, default: Int): Int = if (d.objectForKey(key) == null) default else d.integerForKey(key).toInt()
    actual fun putInt(key: String, value: Int) = d.setInteger(value.toLong(), key)
    actual fun getBool(key: String, default: Boolean): Boolean = if (d.objectForKey(key) == null) default else d.boolForKey(key)
    actual fun putBool(key: String, value: Boolean) = d.setBool(value, key)
}

/**
 * Short effects through AVAudioPlayer. All player work happens on one serial queue, so starting a sound never
 * costs the main thread a frame. The ambient session follows the ring/silent switch and lets the player's own
 * music keep playing.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual object SoundPlayer {
    private const val VOICES = 4
    private val queue = dispatch_queue_create("sprites.sound", null)
    private val data = HashMap<String, NSData>()
    private val players = HashMap<String, MutableList<AVAudioPlayer>>()
    private var sessionReady = false

    actual fun preload(name: String, bytes: ByteArray) {
        if (bytes.isEmpty()) return
        val d = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        dispatch_async(queue) {
            if (!sessionReady) {
                sessionReady = true
                AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryAmbient, error = null)
            }
            data[name] = d
            // One voice ready up front, so the first pop isn't late.
            newPlayer(d)?.let { players[name] = mutableListOf(it) }
        }
    }

    private fun newPlayer(d: NSData): AVAudioPlayer? =
        runCatching { AVAudioPlayer(data = d, error = null) }.getOrNull()?.also { it.enableRate = true; it.prepareToPlay() }

    actual fun play(name: String, rate: Float, volume: Float) {
        dispatch_async(queue) {
            val d = data[name] ?: return@dispatch_async
            val pool = players.getOrPut(name) { mutableListOf() }
            val p = pool.firstOrNull { !it.playing }
                ?: if (pool.size < VOICES) newPlayer(d)?.also { pool.add(it) } else pool.first()
            if (p == null) return@dispatch_async
            p.rate = rate.coerceIn(0.5f, 2f)
            p.volume = volume
            p.currentTime = 0.0
            p.play()
        }
    }
}

actual fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

/** Always Gregorian with Latin digits: the key must parse on phones set to Buddhist, Japanese or Arabic calendars. */
private val dayFormat = NSDateFormatter().apply {
    locale = NSLocale("en_US_POSIX")
    calendar = NSCalendar(NSCalendarIdentifierGregorian)
    timeZone = NSTimeZone.localTimeZone // follows the phone when it travels
    dateFormat = "yyyy-MM-dd"
}

actual fun todayKey(): String = dayFormat.stringFromDate(NSDate())

actual fun millisToMidnight(): Long {
    val cal = NSCalendar(NSCalendarIdentifierGregorian)
    val tomorrow = cal.dateByAddingUnit(NSCalendarUnitDay, 1, cal.startOfDayForDate(NSDate()), 0u) ?: return 0
    return (tomorrow.timeIntervalSinceNow * 1000).toLong().coerceAtLeast(0)
}

private val tapHaptic by lazy { UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight) }

actual fun hapticTap() {
    tapHaptic.impactOccurred()
    tapHaptic.prepare() // keeps the engine warm for the next merge
}

actual fun openUrl(url: String) {
    val u = NSURL.URLWithString(url) ?: return
    UIApplication.sharedApplication.openURL(u, options = emptyMap<Any?, Any>(), completionHandler = null)
}

actual fun requestReview() {
    val scene = UIApplication.sharedApplication.connectedScenes
        .mapNotNull { it as? UIWindowScene }
        .firstOrNull { it.activationState == UISceneActivationStateForegroundActive } ?: return
    SKStoreReviewController.requestReviewInScene(scene)
}

actual fun appVersion(): String =
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

actual object Reminders {
    private const val PREFIX = "play_reminder_"
    private const val HOUR = 19L // 7 PM local
    private const val DAY_SECONDS = 86_400.0
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    actual fun requestPermission(onResult: (granted: Boolean) -> Unit) {
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
            dispatch_async(dispatch_get_main_queue()) { onResult(granted) }
        }
    }

    actual fun schedule(items: List<Reminder>) {
        cancelAll()
        val cal = NSCalendar.currentCalendar
        items.forEach { r ->
            val day = cal.components(
                NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
                fromDate = NSDate().dateByAddingTimeInterval(r.days * DAY_SECONDS)
            )
            day.hour = HOUR
            day.minute = 0
            val content = UNMutableNotificationContent().apply {
                setTitle("Elemental Sprites")
                setBody(r.text)
                setSound(UNNotificationSound.defaultSound)
            }
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(day, repeats = false)
            center.addNotificationRequest(
                UNNotificationRequest.requestWithIdentifier("$PREFIX${r.days}", content = content, trigger = trigger),
                withCompletionHandler = null
            )
        }
    }

    actual fun cancelAll() = center.removeAllPendingNotificationRequests()
}
