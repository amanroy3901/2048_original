package com.avfusionapps.game_2048.shared.ui

import com.avfusionapps.game_2048.shared.platform.hapticTap
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.avfusionapps.game_2048.shared.sprites.ElementalSprites
import com.avfusionapps.game_2048.shared.sprites.SpriteEmotion
import com.avfusionapps.game_2048.shared.sprites.SpriteTile
import com.avfusionapps.game_2048.shared.game.GameState
import com.avfusionapps.game_2048.shared.game.GameViewModel
import com.avfusionapps.game_2048.shared.game.SpriteSfx
import com.avfusionapps.game_2048.shared.game.SoundManager
import com.avfusionapps.game_2048.shared.game.PowerUps
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** What Blaze is saying right now, and how he looks saying it. */
private data class Line(val text: String, val emotion: SpriteEmotion, val key: Int)

private const val INTRO = "Blaze: Swipe to slide every sprite. Twins merge into the next element."

/**
 * The Classic screen in the Elemental Sprites theme, laid out like the v3 prototype: header, hero banner,
 * Blaze's narration, the board, the power-ups and the bottom menu, over the night-sky background.
 */
@Composable
internal fun SpriteClassicLayout(
    viewModel: GameViewModel,
    gameState: GameState,
    best: Int,
    coins: Int,
    soundEnabled: Boolean,
    onMenu: () -> Unit,
    onHelp: () -> Unit,
    onCollection: () -> Unit,
    onProfile: () -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // ── Blaze's narration: a base line from the game state, overridden by short reactions ──
    var keyCounter by remember { mutableIntStateOf(1) }
    var said by remember { mutableStateOf<Line?>(null) }
    var hopKey by remember { mutableIntStateOf(0) }
    var clearJob by remember { mutableStateOf<Job?>(null) }
    fun say(text: String, emotion: SpriteEmotion, ms: Long) {
        said = Line("Blaze: $text", emotion, ++keyCounter)
        if (emotion != SpriteEmotion.SLEEPY && emotion != SpriteEmotion.SAD && emotion != SpriteEmotion.THINKING) hopKey++
        clearJob?.cancel()
        clearJob = scope.launch { delay(ms); said = null }
    }
    var idle by remember { mutableIntStateOf(0) }
    LaunchedEffect(gameState.moveCount) {
        if (idle >= 2) say("Whoa! We are up, we are up!", SpriteEmotion.SURPRISED, 1400)
        idle = 0
        delay(6_000)
        idle = 1
        delay(8_000)
        idle = 2
    }
    LaunchedEffect(gameState.notice?.key) {
        val n = gameState.notice ?: return@LaunchedEffect
        val t = n.text
        when {
            t.startsWith("Bonk") -> say(if (t.contains("Combo")) "Bonk! Nothing can slide that way, and the combo is gone." else "Bonk! Nothing can slide that way.", SpriteEmotion.DIZZY, 1500)
            t.contains("fell in") -> say(t, SpriteEmotion.WORRIED, 2200)
            t.contains("crumbled") -> say("The Shadow Rock crumbled. Room to breathe!", SpriteEmotion.HAPPY, 1800)
            t.startsWith("New friend") -> {
                val name = t.removePrefix("New friend: ").removeSuffix("!")
                val no = ElementalSprites.all.indexOfFirst { it.name == name } + 1
                say("New friend: $name${if (no > 0) ", No." + pad2(no) else ""}! Check your collection.", SpriteEmotion.PROUD, 1800)
            }
            t.startsWith("Smashed") -> say("Smashed the Shadow Rock!", SpriteEmotion.SURPRISED, 1500)
            else -> say(t, SpriteEmotion.HAPPY, 1600)
        }
    }
    var reactValue by remember { mutableIntStateOf(0) }
    var reactKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(gameState.lastGain?.key) {
        val gain = gameState.lastGain ?: return@LaunchedEffect
        val merged = gameState.tileAnimationInfo.filterValues { it.isMerged }.keys
            .mapNotNull { (r, c) -> gameState.grid.getOrNull(r)?.getOrNull(c) }
        val biggest = merged.maxOrNull() ?: 0
        if (biggest > 0) { reactValue = biggest; reactKey++ }
        when {
            gain.multiplier >= 2 -> say("Combo x${gain.multiplier}! Keep merging every move.", SpriteEmotion.EXCITED, 1400)
            biggest >= 16 && Random.nextFloat() < 0.5f -> {
                val a = ElementalSprites.specFor(biggest / 2).name
                say("$a + $a = ${ElementalSprites.specFor(biggest).name}!", SpriteEmotion.HAPPY, 1500)
            }
        }
    }
    var wasArmed by remember { mutableStateOf(gameState.hammerArmed) }
    LaunchedEffect(gameState.hammerArmed) {
        if (gameState.hammerArmed && !wasArmed) say("Tap a sprite or a Shadow Rock to break it. Tap the hammer again to cancel.", SpriteEmotion.THINKING, 60_000)
        else if (!gameState.hammerArmed && wasArmed && gameState.breakingCell == null) say("Hammer put away.", SpriteEmotion.IDLE, 900)
        wasArmed = gameState.hammerArmed
    }
    LaunchedEffect(gameState.breakingCell) {
        val cell = gameState.breakingCell ?: return@LaunchedEffect
        val v = gameState.grid.getOrNull(cell.first)?.getOrNull(cell.second) ?: 0
        say(if (v < 0) "Smashed the Shadow Rock!" else "Bye, ${ElementalSprites.specFor(v).name}. That made some room.", SpriteEmotion.SURPRISED, 1500)
    }
    var wasFrozen by remember { mutableStateOf(gameState.freezeMoves > 0) }
    LaunchedEffect(gameState.freezeMoves) {
        val frozen = gameState.freezeMoves > 0
        if (frozen && !wasFrozen) say("Freeze! No new sprites for the next 3 moves.", SpriteEmotion.SURPRISED, 1800)
        else if (!frozen && wasFrozen) say("The freeze wore off. New sprites are back.", SpriteEmotion.SURPRISED, 1500)
        wasFrozen = frozen
    }
    // Hints, purchases and "you need coins" come from Blaze too.
    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { say(it, if (it.startsWith("Try")) SpriteEmotion.THINKING else SpriteEmotion.IDLE, 3000) }
    }
    LaunchedEffect(gameState.rewindKey) { if (gameState.rewindKey > 0) say("Rewound one move.", SpriteEmotion.SURPRISED, 1400) }
    LaunchedEffect(gameState.moveCount) {
        if (gameState.tileAnimationInfo.values.any { it.shuffled }) say("Shuffle! Everyone swapped places.", SpriteEmotion.DIZZY, 1500)
    }
    val free = gameState.grid.sumOf { row -> row.count { it == 0 } }
    var warned by remember { mutableStateOf(false) }
    LaunchedEffect(free <= 2 && !gameState.isGameOver) {
        if (free <= 2 && !gameState.isGameOver && !warned) { warned = true; say("Careful, we are almost out of room!", SpriteEmotion.WORRIED, 1800) }
        if (free > 2) warned = false
    }
    val base = when {
        gameState.isGameOver -> Line("Blaze: Oh no, nobody can move. Use a power-up, or start again.", SpriteEmotion.SAD, -1)
        idle >= 2 -> Line("Blaze: Zzz… swipe to wake everyone up.", SpriteEmotion.SLEEPY, -2)
        idle == 1 -> Line("Blaze: Hmm… try keeping your biggest sprite in a corner.", SpriteEmotion.THINKING, -3)
        else -> Line(INTRO, SpriteEmotion.IDLE, -4)
    }
    val line = said?.takeIf { !gameState.isGameOver || gameState.hammerArmed } ?: base

    // ── Level bar: the board's total working toward the next level's tile ──
    val level = gameState.currentLevel
    val nextTile = 128 shl (level - 1).coerceIn(0, 4)
    val progress = gameState.grid.sumOf { row -> row.sumOf { it.coerceAtLeast(0) } }.toFloat() / nextTile

    val safeTop = with(density) { WindowInsets.safeDrawing.getTop(this).toDp() }
    Box(Modifier.fillMaxSize().testTag("GameScreen_Root")) {
        SpriteNightBackground(Modifier.fillMaxSize(), scene = true, hillsTop = safeTop + 8.dp + 106.dp, moon = false)
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .boardSwipe { if (!viewModel.gameState.isGameOver) viewModel.move(it) }
        ) {
            // Short phones (iPhone SE): the banner folds into the score row, so the board keeps its size.
            val short = maxWidth < maxHeight && maxHeight < 700.dp
            val gap = if (short) 6.dp else 10.dp
            val tablet = LocalTablet.current.isTablet
            val scoreRow = short || (tablet && maxWidth < maxHeight && maxHeight < 900.dp)
            val header: @Composable () -> Unit = {
                SpriteClassicHeader(
                    level = level,
                    progress = progress,
                    coins = coins,
                    soundOn = soundEnabled,
                    onSound = { viewModel.updateSoundEnabled(!soundEnabled) }
                )
            }
            val hero: @Composable (Dp) -> Unit = { height ->
                if (scoreRow) Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    ScoreBox("Score", gameState.score, Modifier)
                    SpriteTile(64, Modifier.size(height), showCard = false, showNumber = false, showEffects = false, emotion = line.emotion)
                    ScoreBox("Best", maxOf(best, gameState.score), Modifier)
                } else SpriteHero(
                    score = gameState.score,
                    best = maxOf(best, gameState.score),
                    heroEmotion = line.emotion,
                    hopKey = hopKey,
                    reactValue = reactValue,
                    reactKey = reactKey,
                    height = height,
                    maxScale = if (tablet) 1.6f else 1.15f
                )
            }
            val narrator: @Composable () -> Unit = {
                SpriteNarratorRow(
                    text = line.text,
                    textKey = line.key,
                    combo = gameState.combo,
                    freezeMoves = gameState.freezeMoves,
                    rockTtl = gameState.rockTtl
                )
            }
            val p = gameState.powerUps
            val powerButtons = listOf(
                        SpritePowerButton("Undo", p.undo, Color(0xFFB57BFF), Color(0xFF6B35D6), Color(0xB3B57BFF), onClick = { viewModel.undoMove() }) { drawUndoIcon() },
                        SpritePowerButton("Hammer", p.hammer, Color(0xFFC9A8FF), Color(0xFF7E4FE0), Color(0x99C9A8FF), active = gameState.hammerArmed, onClick = { viewModel.toggleHammer() }) { drawHammerIcon() },
                        SpritePowerButton("Shuffle", p.shuffle, Color(0xFFFFB25A), Color(0xFFF2601E), Color(0xB3FF963C), onClick = { viewModel.shuffle() }) { drawShuffleIcon() },
                        SpritePowerButton("Freeze", p.freeze, Color(0xFF7FD8FF), Color(0xFF2E7BE0), Color(0xB36EC8FF), active = gameState.freezeMoves > 0, onClick = { viewModel.freeze() }) { drawFreezeIcon() },
                        SpritePowerButton("Hint", p.hint, Color(0xFFFFE07A), Color(0xFFE59A12), Color(0xB3FFD25A), onClick = { viewModel.showHint() }) { drawHintIcon() }
            )
            val powers: @Composable () -> Unit = { SpritePowerRow(powerButtons, PowerUps.COST) }
            val nav: @Composable () -> Unit = {
                SpriteBottomNav(
                    items = listOf(
                        SpriteNavItem("Menu", onMenu) { navMenuIcon() },
                        SpriteNavItem("Help", onHelp) { navHelpIcon() },
                        SpriteNavItem("Collection", onCollection) { navCollectionIcon() },
                        SpriteNavItem("Profile", onProfile) { navProfileIcon() }
                    )
                )
            }
            if (maxWidth > maxHeight) {
                // Landscape: the controls in a column on the left, the board as big as the height allows on the right.
                val mw = maxWidth
                val mh = maxHeight
                // Tablets give the controls a real side panel; phones need every bit for the board.
                val board = if (tablet) minOf(mh, mw * 0.64f) else minOf(mh, mw - 380.dp)
                val tall = mh >= 600.dp
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(minOf(460.dp, mw - board - 20.dp)).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        header()
                        Spacer(Modifier.height(gap))
                        if (tall) {
                            hero((mh - (46.dp + 52.dp + 78.dp + 72.dp + gap * 5)).coerceIn(150.dp, if (tablet) 400.dp else 260.dp))
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                ScoreBox("Score", gameState.score, Modifier)
                                ScoreBox("Best", maxOf(best, gameState.score), Modifier)
                            }
                        }
                        Spacer(Modifier.height(gap))
                        narrator()
                        Spacer(Modifier.weight(1f))
                        powers()
                        Spacer(Modifier.height(gap))
                        nav()
                    }
                    Box(Modifier.size(board)) { GameBoard(viewModel = viewModel) }
                }
            } else if (tablet) {
                // Tablets: the board takes nearly the full width, with the power-ups in a rail beside it.
                val rail = 104.dp
                val fixed = 46.dp + 64.dp + 72.dp + gap * 4
                // Foldables and small windows are too short for the banner: a score row leaves the height to the board.
                val minHero = if (scoreRow) 80.dp else 176.dp
                val board = minOf(maxWidth - rail - 14.dp, maxHeight - fixed - minHero)
                val heroH = (maxHeight - fixed - board).coerceIn(minHero, if (scoreRow) 96.dp else 260.dp)
                Column(Modifier.align(Alignment.TopCenter).fillMaxHeight().width(board + rail + 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    header()
                    Spacer(Modifier.height(gap))
                    hero(heroH)
                    Spacer(Modifier.height(gap))
                    Zoomed(1.25f) { narrator() }
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(board)) { GameBoard(viewModel = viewModel) }
                        SpritePowerRail(powerButtons, PowerUps.COST, Modifier.size(rail, board))
                    }
                    Spacer(Modifier.weight(1f))
                    nav()
                }
            } else {
            val w = minOf(maxWidth, 600.dp)
            val h = maxHeight
            // header, two-line bubble, power-ups (with badges), bottom menu, gaps
            val fixed = 46.dp + 52.dp + 78.dp + 72.dp + gap * 5
            // On ordinary phones the banner gives way first, so the board gets the room.
            val heroH = if (short) 74.dp else (h - fixed - w).coerceIn(148.dp, 224.dp)
            val board = minOf(w, h - fixed - heroH)
            Column(Modifier.align(Alignment.TopCenter).fillMaxHeight().width(w), horizontalAlignment = Alignment.CenterHorizontally) {
                header()
                Spacer(Modifier.height(gap))
                hero(heroH)
                Spacer(Modifier.height(gap))
                narrator()
                Spacer(Modifier.height(gap))
                Box(Modifier.size(board)) { GameBoard(viewModel = viewModel) }
                Spacer(Modifier.height(gap))
                powers()
                Spacer(Modifier.weight(1f))
                nav()
            }
            }
        }
    }
}


/** The Classic screen (sprite theme). Android: GameScreen's sprite branch. */
@Composable
fun ClassicScreen(game: GameViewModel, resume: Boolean) {
    val viewModel = game
    val gameState = viewModel.gameState
    val persistentHighScore by viewModel.persistentHighScore.collectAsState()
    val newlyUnlockedTileValue by viewModel.newlyUnlockedTileValue.collectAsState()
    val soundEnabled by viewModel.soundEnabled.collectAsState()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsState()
    val hasSeenClassicTutorial by viewModel.hasSeenClassicTutorial.collectAsState()
    var forceShowTutorial by remember { mutableStateOf(false) }
    var showGridSizeDialog by remember { mutableStateOf(false) }
    var showGameOverDialog by remember { mutableStateOf(true) }
    val coins by viewModel.coins.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val seenSprites by viewModel.seenSprites.collectAsState()
    var showCollection by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }


    LaunchedEffect(viewModel, soundEnabled) {
        viewModel.soundEvent.collect { soundId ->
            if (!soundEnabled) return@collect
            val s = viewModel.gameState
            when (soundId) {
                SoundManager.SOUND_MOVE -> { SpriteSfx.play(SpriteSfx.Sound.SLIDE); SpriteSfx.play(SpriteSfx.Sound.POP, delayMs = 335) }
                SoundManager.SOUND_MERGE -> {
                    val made = mergedValues(s.grid, s.tileAnimationInfo)
                    SpriteSfx.play(SpriteSfx.Sound.SLIDE)
                    SpriteSfx.merges(made, delayMs = 130)
                    if (made.size < 2 && (s.lastGain?.multiplier ?: 1) >= 2) SpriteSfx.play(SpriteSfx.Sound.COMBO, delayMs = 260)
                    SpriteSfx.play(SpriteSfx.Sound.POP, delayMs = 335)
                }
                SoundManager.SOUND_LEVEL_UP -> {
                    // The new sprite introduces itself, then the fanfare.
                    SpriteSfx.merges(mergedValues(s.grid, s.tileAnimationInfo), delayMs = 130)
                    SpriteSfx.play(SpriteSfx.Sound.FANFARE, delayMs = 520)
                }
                SoundManager.SOUND_GAME_OVER -> SpriteSfx.play(SpriteSfx.Sound.SAD)
                else -> {}
            }
        }
    }
    LaunchedEffect(viewModel, vibrationEnabled) {
        viewModel.mergeEvent.collect { if (vibrationEnabled) hapticTap() }
    }
    DisposableEffect(viewModel) { onDispose { viewModel.saveCurrentGameState() } }

    if (showExitDialog) {
        SpritePauseDialog(
            score = gameState.score,
            onResume = { showExitDialog = false },
            onRestart = { showExitDialog = false; showGridSizeDialog = true },
            onQuit = {
                viewModel.markResumableWithoutMove()
                showExitDialog = false
                Nav.back()
            },
            onDismiss = { showExitDialog = false }
        )
    }

    SpriteClassicLayout(
        viewModel = viewModel,
        gameState = gameState,
        best = persistentHighScore,
        coins = coins,
        soundEnabled = soundEnabled,
        onMenu = { showExitDialog = true },
        onHelp = { forceShowTutorial = true },
        onCollection = { showCollection = true },
        onProfile = { viewModel.saveCurrentGameState(); Nav.navigate("profile") }
    )

    if (showCollection) {
        SpriteCollectionDialog(seen = seenSprites, onDismiss = { showCollection = false })
    }

    if (showGridSizeDialog) {
        SpriteGridSizeDialog(
            currentSize = gameState.gridSize,
            onSizeSelected = { size -> viewModel.updateGridSize(size); showGridSizeDialog = false },
            onDismiss = {
                if (gameState.grid.all { r -> r.all { it == 0 } }) Nav.back() else showGridSizeDialog = false
            }
        )
    }

    LaunchedEffect(gameState.isGameOver) { if (!gameState.isGameOver) showGameOverDialog = true }

    // The card steps aside while the player picks a sprite to break, and comes back if they put the hammer away.
    if (gameState.isGameOver && showGameOverDialog && !gameState.hammerArmed && gameState.breakingCell == null) {
        val p = gameState.powerUps
        val undo = canUndo && (p.undo > 0 || coins >= PowerUps.COST)
        val hammer = p.hammer > 0 || coins >= PowerUps.COST
        SpriteGameOverDialog(
            score = gameState.score,
            body = if (undo || hammer) "Nobody can slide anywhere. Use a power-up to keep going, or start again."
                else "Nobody can slide anywhere. Start again and beat that score!",
            rescue = if (undo || hammer) {
                {
                    if (undo) RescueButton("Undo last move", p.undo, "Classic_Rescue_Undo") { viewModel.undoMove() }
                    if (hammer) RescueButton("Break a sprite", p.hammer, "Classic_Rescue_Hammer") { viewModel.toggleHammer() }
                }
            } else null,
            onNewGame = { showGameOverDialog = false; showGridSizeDialog = true },
            onExit = { Nav.back() }
        )
    }

    newlyUnlockedTileValue?.let { v ->
        SpriteMilestoneDialog(value = v, onDismiss = { viewModel.consumeNewlyUnlockedLevel() })
    }

    if (hasSeenClassicTutorial == false || forceShowTutorial) {
        SpriteTutorial(isTimeAttack = false, onDismiss = { viewModel.setHasSeenClassicTutorial(true); forceShowTutorial = false })
    }
}
