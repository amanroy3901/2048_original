package com.avfusionapps.game_2048.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.avfusionapps.game_2048.ui.sprites.SpriteCover

/** What the current window means for sizes. Phones: everything 1. */
internal class TabletSizes(val isTablet: Boolean, val base: Density, val screenZoom: Float, val cardZoom: Float)

internal val LocalTablet = staticCompositionLocalOf { TabletSizes(false, Density(1f), 1f, 1f) }

/** Measures the window once and tells every screen whether it is on a tablet, and how much larger to draw. */
@Composable
internal fun TabletFrame(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = minOf(maxWidth, maxHeight)
        val tablet = side >= 600.dp
        val sizes = TabletSizes(
            isTablet = tablet,
            base = LocalDensity.current,
            screenZoom = if (tablet) (side / 900.dp).coerceIn(1f, 1.25f) else 1f,
            cardZoom = if (tablet) (side / 744.dp).coerceIn(1.2f, 1.4f) else 1f
        )
        CompositionLocalProvider(LocalTablet provides sizes, content = content)
    }
}

/** Draws [content] [factor] times larger: sizes, paddings and text together, so proportions stay the same. */
@Composable
internal fun Zoomed(factor: Float, content: @Composable () -> Unit) {
    if (factor == 1f) { content(); return }
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * factor, d.fontScale), content = content)
}

/** A card over the screen (dialogs, tutorial). Its size depends on the window only, not on the screen that opened it. */
@Composable
internal fun CardZoom(content: @Composable () -> Unit) {
    val t = LocalTablet.current
    if (!t.isTablet) { content(); return }
    CompositionLocalProvider(LocalDensity provides Density(t.base.density * t.cardZoom, t.base.fontScale), content = content)
}

/** A dialog's content: tablet-sized, with the screen behind held still while the dialog's own sprites move. */
@Composable
internal fun DialogCover(content: @Composable () -> Unit) = CardZoom { SpriteCover(content) }

/** A whole screen, drawn larger on tablets ([extra] on top for text-heavy screens). Phones: unchanged. */
@Composable
internal fun TabletScreen(extra: Float = 1f, content: @Composable () -> Unit) {
    val t = LocalTablet.current
    Zoomed(if (t.isTablet) t.screenZoom * extra else 1f, content)
}
