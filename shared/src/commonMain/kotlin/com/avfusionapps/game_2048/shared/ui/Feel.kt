package com.avfusionapps.game_2048.shared.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avfusionapps.game_2048.shared.game.Direction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

/**
 * One board move per swipe, made the moment the finger has clearly picked a direction rather than when it
 * lifts, so the sprites answer right away. Taps (poking a sprite, pressing a button) pass through untouched.
 */
internal fun Modifier.boardSwipe(onSwipe: (Direction) -> Unit): Modifier = composed {
    val swipe by rememberUpdatedState(onSwipe)
    pointerInput(Unit) {
        val threshold = 24.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var fired = false
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val d = change.position - down.position
                if (!fired && maxOf(abs(d.x), abs(d.y)) >= threshold) {
                    fired = true
                    swipe(
                        if (abs(d.x) > abs(d.y)) (if (d.x > 0) Direction.RIGHT else Direction.LEFT)
                        else (if (d.y > 0) Direction.DOWN else Direction.UP)
                    )
                }
                if (fired) change.consume()
            }
        }
    }
}

/** The iOS habit: a drag in from the left edge goes back. For screens without a board. */
internal fun Modifier.edgeSwipeBack(onBack: () -> Unit): Modifier = composed {
    val back by rememberUpdatedState(onBack)
    pointerInput(Unit) {
        val edge = 28.dp.toPx()
        val distance = 72.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.position.x > edge) return@awaitEachGesture
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val d = change.position - down.position
                if (d.x > distance && d.x > abs(d.y) * 1.5f) {
                    change.consume()
                    back()
                    break
                }
            }
        }
    }
}

/** Shows each of [messages] as a pill near the bottom of its box for a moment; a newer one replaces it. */
@Composable
internal fun MessagePill(messages: Flow<String>, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(messages) {
        messages.collectLatest {
            text = it
            visible = true
            delay(2200)
            visible = false
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(160)),
        exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(160))
    ) {
        Box(
            Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .background(Color(0xF20C0522), RoundedCornerShape(50))
                .border(1.5.dp, Color(0x80FFC93A), RoundedCornerShape(50))
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("MessagePill")
        ) {
            Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}

/** One line of text that shrinks (down to [minSize]) instead of being cut off. */
@Composable
internal fun FitText(
    text: String,
    color: Color,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    minSize: TextUnit = 11.sp
) {
    var size by remember(text, fontSize) { mutableStateOf(fontSize) }
    var fits by remember(text, fontSize) { mutableStateOf(false) }
    Text(
        text, color = color, fontFamily = fontFamily, fontSize = size, lineHeight = fontSize * 1.12f,
        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
        modifier = modifier.drawWithContent { if (fits) drawContent() },
        onTextLayout = {
            if (it.hasVisualOverflow && size.value > minSize.value) size = (size.value * 0.94f).coerceAtLeast(minSize.value).sp
            else fits = true
        }
    )
}

/** A soft oval of light: [color] in the middle fading to nothing at the edge. */
internal fun DrawScope.ovalGlow(color: Color, topLeft: Offset, size: Size) {
    val c = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
    val r = size.width / 2f
    scale(1f, size.height / size.width, pivot = c) {
        drawCircle(Brush.radialGradient(0f to color, 0.62f to color.copy(alpha = color.alpha * 0.7f), 1f to color.copy(alpha = 0f), center = c, radius = r), radius = r, center = c)
    }
}
