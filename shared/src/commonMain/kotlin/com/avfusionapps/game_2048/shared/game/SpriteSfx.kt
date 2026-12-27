package com.avfusionapps.game_2048.shared.game

import com.avfusionapps.game_2048.shared.platform.SoundPlayer
import com.avfusionapps.game_2048.shared.res.Res
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlin.math.pow

/**
 * The Elemental Sprites sound set (composeResources/files/sfx_sprite_*.wav):
 * pops, slides, pitched merges, bonks, giggles, crunches and fanfares. Honours [enabled].
 */
object SpriteSfx {
    enum class Sound(val file: String) {
        POP("sfx_sprite_pop"), SLIDE("sfx_sprite_slide"),
        BONK("sfx_sprite_bonk"), CHIME("sfx_sprite_chime"), COMBO("sfx_sprite_combo"),
        SAD("sfx_sprite_sad"), CRUNCH("sfx_sprite_crunch"), COIN("sfx_sprite_coin"),
        GIGGLE("sfx_sprite_giggle"), GRR("sfx_sprite_grr"), WHOOSH("sfx_sprite_whoosh"),
        FREEZE("sfx_sprite_freeze"), FANFARE("sfx_sprite_fanfare"), SHOT("sfx_sprite_shot"),
        IMPACT("sfx_sprite_impact"), WAKE("sfx_sprite_wake"),
        MULTI_2("sfx_sprite_multi_2"), MULTI_3("sfx_sprite_multi_3"), MULTI_4("sfx_sprite_multi_4"),

        // One voice per sprite, Drip to the Ember King, all in one scale (tools/make_merge_sounds.py).
        MERGE_2("sfx_sprite_merge_2"), MERGE_4("sfx_sprite_merge_4"), MERGE_8("sfx_sprite_merge_8"),
        MERGE_16("sfx_sprite_merge_16"), MERGE_32("sfx_sprite_merge_32"), MERGE_64("sfx_sprite_merge_64"),
        MERGE_128("sfx_sprite_merge_128"), MERGE_256("sfx_sprite_merge_256"), MERGE_512("sfx_sprite_merge_512"),
        MERGE_1024("sfx_sprite_merge_1024"), MERGE_2048("sfx_sprite_merge_2048")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var loaded = false

    /** The Sound setting, read live so the switch works at once for every effect. */
    val enabled: Boolean get() = GameSettingsRepository.soundEnabledFlow.value

    /** Reads every effect's wav and hands it to [SoundPlayer]; call once at app start. */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun loadAll() {
        if (loaded) return
        loaded = true
        Sound.entries.forEach { s ->
            runCatching { SoundPlayer.preload(s.file, Res.readBytes("files/${s.file}.wav")) }
        }
    }

    /** Plays [sound] after [delayMs], at [rate] (1 = as recorded). */
    fun play(sound: Sound, rate: Float = 1f, volume: Float = 1f, delayMs: Long = 0) {
        if (!enabled) return
        val r = rate.coerceIn(0.5f, 2f)
        if (delayMs > 0) {
            scope.launch {
                delay(delayMs)
                if (enabled) SoundPlayer.play(sound.file, r, volume)
            }
        } else {
            SoundPlayer.play(sound.file, r, volume)
        }
    }

    private val VOICES = Sound.entries.filter { it.name.startsWith("MERGE_") }

    /** The voice of the sprite a merge made; anything past the Ember King keeps the King's. */
    fun merge(value: Int, delayMs: Long = 0, volume: Float = 1f) {
        val i = (31 - value.coerceAtLeast(2).countLeadingZeroBits() - 1).coerceIn(0, VOICES.lastIndex)
        play(VOICES[i], volume = volume, delayMs = delayMs)
    }

    /**
     * Every merge of one swipe: the sprites sing one after another, smallest first, [MERGE_STAGGER_MS] apart
     * (the board's rings keep the same time), over a sting that grows with their number.
     */
    fun merges(values: List<Int>, delayMs: Long = 0) {
        val sorted = values.sorted()
        // Several at once share the loudness of one, so a full board doesn't distort.
        val volume = if (sorted.size < 2) 1f else (1.25f / kotlin.math.sqrt(sorted.size.toFloat())).coerceAtMost(0.85f)
        sorted.takeLast(MAX_VOICES).forEachIndexed { i, v -> merge(v, delayMs + i * MERGE_STAGGER_MS, volume) }
        multi(sorted.size, delayMs)
    }

    /** The sting for [count] merges in one swipe, or a Shooter chain that long. Silent below 2. */
    fun multi(count: Int, delayMs: Long = 0) {
        when {
            count >= 4 -> play(Sound.MULTI_4, delayMs = delayMs)
            count == 3 -> play(Sound.MULTI_3, delayMs = delayMs)
            count == 2 -> play(Sound.MULTI_2, volume = 0.7f, delayMs = delayMs)
        }
    }

    const val MERGE_STAGGER_MS = 70L
    private const val MAX_VOICES = 5
}
