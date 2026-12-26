package com.avfusionapps.game_2048.shared.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.avfusionapps.game_2048.shared.game.PlayReminders
import com.avfusionapps.game_2048.shared.platform.appVersion
import com.avfusionapps.game_2048.shared.platform.openUrl
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avfusionapps.game_2048.shared.game.GameSettingsRepository
import com.avfusionapps.game_2048.shared.game.Progress
import com.avfusionapps.game_2048.shared.platform.Telemetry
import com.avfusionapps.game_2048.shared.sprites.SpriteTile

private val ProfileMuted = Color(0xFFC9B8F0)
private val ProfileLine = Color(0x52BE96FF)
private val ProfileGold = Color(0xFFFFC93A)

@Composable
internal fun BackRoundButton() {
    RoundButton(size = 40.dp, description = "Back", onClick = { Nav.back() }) {
        val c = center
        val r = size.minDimension / 2f
        drawLine(Color.White, Offset(c.x + r * 0.4f, c.y), Offset(c.x - r * 0.5f, c.y), strokeWidth = r * 0.28f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(c.x - r * 0.5f, c.y), Offset(c.x - r * 0.05f, c.y - r * 0.5f), strokeWidth = r * 0.28f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(c.x - r * 0.5f, c.y), Offset(c.x - r * 0.05f, c.y + r * 0.5f), strokeWidth = r * 0.28f, cap = StrokeCap.Round)
    }
}

private const val PRIVACY_URL = "https://amanroy3901.github.io/privacy/privacy_elemental_sprites_ios.html"
private const val SUPPORT_URL = "https://amanroy3901.github.io/privacy/support_elemental_sprites.html"

/** Player card (Blaze avatar, name, rank, best score), the settings, and the privacy, support and version rows. */
@Composable
fun ProfileScreen() {
    val name by GameSettingsRepository.playerNameFlow.collectAsState()
    val high by GameSettingsRepository.highScoreFlow.collectAsState()
    val coins by GameSettingsRepository.coinsFlow.collectAsState()
    val sound by GameSettingsRepository.soundEnabledFlow.collectAsState()
    val vibration by GameSettingsRepository.vibrationEnabledFlow.collectAsState()
    val reminders by GameSettingsRepository.remindersEnabledFlow.collectAsState()
    val stats by Progress.stats.collectAsState()
    var editingName by remember { mutableStateOf(false) }
    val messages = remember { MutableSharedFlow<String>(extraBufferCapacity = 2) }
    BoxWithConstraints(Modifier.fillMaxSize().edgeSwipeBack { Nav.back() }) {
        val landscape = maxWidth > maxHeight
        SpriteNightBackground(Modifier.fillMaxSize(), scene = false)
        Column(
            Modifier.fillMaxSize()
                // The page scrolls below the status bar, and on under the home indicator.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Landscape tablets: the player card and About on the left, the settings on the right.
            val twoColumns = landscape && LocalTablet.current.isTablet
            Column(Modifier.widthIn(max = if (twoColumns) 1000.dp else if (LocalTablet.current.isTablet) 680.dp else 600.dp).fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BackRoundButton()
                    Spacer(Modifier.width(12.dp))
                    Text("Profile", color = Color.White, fontFamily = displayFont(), fontSize = 28.sp)
                }
                Spacer(Modifier.height(16.dp))
                val card: @Composable () -> Unit = {
                    Column(Modifier.fillMaxWidth().spritePanel().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(84.dp).background(Color(0x33FFFFFF), RoundedCornerShape(42.dp)).border(2.dp, ProfileGold, RoundedCornerShape(42.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            SpriteTile(64, Modifier.size(56.dp), showCard = false, showNumber = false, showAura = false, showEffects = false)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(role = Role.Button, onClickLabel = "Change name") { editingName = true }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, color = Color.White, fontFamily = displayFont(), fontSize = 26.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            Spacer(Modifier.width(8.dp))
                            Canvas(Modifier.size(16.dp)) { pencil() }
                        }
                        Text(spriteRank(stats.biggestTile), color = ProfileGold, fontFamily = numberFont(), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ScoreBox("Best", high, Modifier.weight(1f))
                            ScoreBox("Coins", coins, Modifier.weight(1f))
                        }
                    }
                }
                val settings: @Composable () -> Unit = {
                    Section("PREFERENCES") {
                        SettingSwitch("Sound", "Sprite pops, chimes and coins", sound) { GameSettingsRepository.updateSoundEnabled(it) }
                        Divider()
                        SettingSwitch("Vibration", "A light tap on every merge", vibration) { GameSettingsRepository.updateVibrationEnabled(it) }
                        Divider()
                        SettingSwitch("Play reminders", "A friendly nudge when you've been away", reminders) { on ->
                            PlayReminders.setEnabled(on) { ok ->
                                if (!ok) messages.tryEmit("Allow notifications for this game in Settings first")
                            }
                        }
                    }
                    Section("PRIVACY") {
                        SettingSwitch("Share crash reports", "Send a report when the game crashes, so we can fix it", Telemetry.crashReports) { Telemetry.setCrashReportsEnabled(it) }
                        Divider()
                        SettingSwitch("Share gameplay stats", "Anonymous stats on modes and power-ups you use", Telemetry.analytics) { Telemetry.setAnalyticsEnabled(it) }
                        Divider()
                        LinkRow("Privacy policy") { openUrl(PRIVACY_URL) }
                    }
                }
                val about: @Composable () -> Unit = {
                    Section("ABOUT") {
                        LinkRow("Help and support") { openUrl(SUPPORT_URL) }
                        Divider()
                        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                            Text("2048 Elemental Sprites", color = Color.White, fontFamily = displayFont(), fontSize = 18.sp)
                            Text("Version ${appVersion()} · Made by Sayne Design", color = ProfileMuted, fontSize = 13.sp)
                        }
                    }
                }
                if (twoColumns) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Column(Modifier.weight(1f)) { card(); about() }
                        Column(Modifier.weight(1f)) { settings() }
                    }
                } else {
                    card(); settings(); about()
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        MessagePill(messages, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 20.dp))
    }
    if (editingName) NameDialog(name, onSave = { GameSettingsRepository.updatePlayerName(it); editingName = false }, onDismiss = { editingName = false })
}

private const val MAX_NAME = 15

@Composable
private fun NameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val start = if (current == GameSettingsRepository.DEFAULT_PLAYER_NAME) "" else current
    var field by remember { mutableStateOf(TextFieldValue(start, TextRange(start.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(150); focus.requestFocus() }
    val save = { onSave(field.text.trim().ifBlank { GameSettingsRepository.DEFAULT_PLAYER_NAME }) }
    SpriteDialog(onDismiss = onDismiss, testTag = "NameDialog") {
        Text("What should we call you?", color = Color.White, fontFamily = displayFont(), fontSize = 24.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text("Your name stays on this device.", color = ProfileMuted, fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))
        BasicTextField(
            value = field,
            onValueChange = {
                // Emoji are left out: Compose on iOS would draw them as empty boxes.
                val text = it.text.filterNot { c -> c == '\n' || c.isSurrogate() || c in '\u2600'..'\u27BF' || c == '\uFE0F' }
                if (text.length <= MAX_NAME) field = if (text == it.text) it else TextFieldValue(text, TextRange(text.length))
            },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontFamily = displayFont(), fontSize = 20.sp, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(ProfileGold),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
            modifier = Modifier.fillMaxWidth().focusRequester(focus)
                .background(Color(0xB80C0522), RoundedCornerShape(16.dp))
                .border(2.dp, ProfileGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center) {
                    if (field.text.isEmpty()) Text("Player", color = ProfileMuted.copy(alpha = 0.6f), fontFamily = displayFont(), fontSize = 20.sp)
                    inner()
                }
            }
        )
        Spacer(Modifier.height(16.dp))
        SpriteGoldButton("Save", save, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        SpriteGhostButton("Cancel", onDismiss, Modifier.fillMaxWidth())
    }
}

private fun DrawScope.pencil() {
    val w = size.width
    drawLine(ProfileMuted, Offset(w * 0.2f, w * 0.8f), Offset(w * 0.78f, w * 0.22f), strokeWidth = w * 0.24f, cap = StrokeCap.Round)
    drawLine(ProfileMuted, Offset(w * 0.08f, w * 0.95f), Offset(w * 0.2f, w * 0.8f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Spacer(Modifier.height(18.dp))
    Text(title, color = ProfileMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 8.dp, bottom = 6.dp))
    Column(Modifier.fillMaxWidth().spritePanel().padding(horizontal = 18.dp, vertical = 6.dp), content = content)
}

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().height(1.dp).background(ProfileLine))

@Composable
private fun LinkRow(title: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontFamily = displayFont(), fontSize = 18.sp, modifier = Modifier.weight(1f))
        Canvas(Modifier.size(12.dp)) {
            val w = size.width
            drawLine(ProfileMuted, Offset(w * 0.3f, w * 0.1f), Offset(w * 0.75f, w * 0.5f), strokeWidth = w * 0.18f, cap = StrokeCap.Round)
            drawLine(ProfileMuted, Offset(w * 0.75f, w * 0.5f), Offset(w * 0.3f, w * 0.9f), strokeWidth = w * 0.18f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = Color.White, fontFamily = displayFont(), fontSize = 18.sp)
            Text(subtitle, color = ProfileMuted, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = null, // the whole row is the switch
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ProfileGold, uncheckedTrackColor = Color(0x33FFFFFF))
        )
    }
}
