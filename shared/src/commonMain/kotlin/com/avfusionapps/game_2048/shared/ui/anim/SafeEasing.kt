package com.avfusionapps.game_2048.shared.ui.anim

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

/**
 * A [CubicBezierEasing] that never throws.
 *
 * Compose's CubicBezierEasing.transform can throw "The cubic curve ... has no solution at 3.0E-9"
 * for tiny fractions caused by float rounding (seen in Crashlytics from per-frame draw code).
 * We snap the ends and fall back to linear rather than crash a draw pass.
 */
private class SafeCubicBezierEasing(a: Float, b: Float, c: Float, d: Float) : Easing {
    private val inner = CubicBezierEasing(a, b, c, d)

    override fun transform(fraction: Float): Float {
        if (fraction.isNaN() || fraction <= EPS) return 0f
        if (fraction >= 1f - EPS) return 1f
        return try {
            inner.transform(fraction)
        } catch (_: IllegalArgumentException) {
            fraction
        }
    }

    private companion object {
        const val EPS = 1e-5f
    }
}

/** Drop-in replacement for `CubicBezierEasing(a, b, c, d)` that can't crash. */
fun SafeCubicEasing(a: Float, b: Float, c: Float, d: Float): Easing = SafeCubicBezierEasing(a, b, c, d)
