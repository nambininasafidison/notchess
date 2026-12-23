package app.notchess.ui.play

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.notchess.core.Side
import app.notchess.core.coach.EngineLadder
import app.notchess.core.coach.EngineSettings
import app.notchess.core.online.TimeControl
import app.notchess.core.play.GameSetup
import app.notchess.core.play.SessionSnapshot
import app.notchess.core.play.SideChoice
import app.notchess.ui.PlayerProfile
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ActionPicture
import app.notchess.ui.art.Scene
import app.notchess.ui.art.engineEmblem
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.ArcadeSurface
import app.notchess.ui.components.Chip
import app.notchess.ui.components.Emblem
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.tr
import app.notchess.ui.online.SpeedLabel
import app.notchess.ui.online.speedIcon
import app.notchess.ui.online.speedLabel
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * "Against Stockfish" in the Play tab: the game in progress to resume, or the next game's
 * setup in the card itself (clock from bullet to classical or none, colour, strength).
 */
@Composable
internal fun StockfishCard(
    profile: PlayerProfile,
    savedGame: SessionSnapshot?,
    nextSide: Side,
    setup: GameSetup,
    onSetup: (GameSetup) -> Unit,
    onPlay: () -> Unit,
) {
    ArcadeSurface(
        onClick = null,
        color = Arcade.Cobalt,
        shadow = Arcade.CobaltShadow,
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(18.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Emblem(Scene.SETTINGS.world) { engineEmblem() }
                Column(Modifier.weight(1f)) {
                    Text(tr("Against Stockfish", "Contre Stockfish"), style = ArcadeType.Title, color = Arcade.OnCobalt)
                    Text(
                        if (savedGame == null && setup.level != null) tr("At the strength you chose", "Au niveau choisi") else tr("Matched to your level", "Un adversaire à ta mesure"),
                        style = ArcadeType.Caption,
                        color = Arcade.OnCobaltSoft,
                    )
                }
            }
            if (savedGame != null) {
                SavedGame(profile, savedGame)
            } else {
                Setup(profile, nextSide, setup, onSetup)
            }
            ArcadeButton(
                if (savedGame != null) tr("Resume game", "Reprendre la partie") else tr("Play", "Jouer"),
                onClick = onPlay,
                icon = ActionIcon.PLAY,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SavedGame(profile: PlayerProfile, savedGame: SessionSnapshot) {
    val config = savedGame.config
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(tr("You ${formatNumber(profile.elo)}", "Toi ${formatNumber(profile.elo)}"), color = Arcade.CobaltShadow, contentColor = Arcade.OnCobalt)
        Chip("Stockfish ${strengthText(config.opponentElo)}", color = Arcade.CobaltShadow, contentColor = Arcade.OnCobalt, dot = Color(0xFF6FDB8F))
        Chip(
            if (config.playerSide == Side.WHITE) tr("White", "Blancs") else tr("Black", "Noirs"),
            color = Arcade.CobaltShadow,
            contentColor = Arcade.OnCobalt,
            dot = if (config.playerSide == Side.WHITE) Arcade.OnCobalt else Arcade.Ink,
        )
    }
    val move = savedGame.moves.size / 2 + 1
    val clock = config.timeControl?.let { " · ${speedLabel(it.speed)} ${it.label}" } ?: ""
    Text(
        tr("Your game is waiting, at move $move.", "Ta partie t'attend, au coup $move.") + clock,
        style = ArcadeType.BodySmall,
        color = Arcade.OnCobaltSoft,
    )
}

/** The next game's clock, colour and strength. */
@Composable
private fun Setup(profile: PlayerProfile, nextSide: Side, setup: GameSetup, onSetup: (GameSetup) -> Unit) {
    ClockPicker(setup.clock, { onSetup(setup.copy(clock = it)) }, Modifier.testTag("game-setup"))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SetupLabel(tr("Your colour", "Ta couleur"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (choice in SideChoice.entries) {
                val label = when (choice) {
                    SideChoice.ALTERNATE -> tr("In turn", "À tour")
                    SideChoice.WHITE -> tr("White", "Blancs")
                    SideChoice.BLACK -> tr("Black", "Noirs")
                    SideChoice.RANDOM -> tr("Random", "Hasard")
                }
                val description = if (choice == SideChoice.ALTERNATE) {
                    val next = if (nextSide == Side.WHITE) tr("White", "les Blancs") else tr("Black", "les Noirs")
                    tr("In turn: $next next", "À tour de rôle : $next cette fois")
                } else {
                    label
                }
                Choice(label, selected = setup.side == choice, description = description) { onSetup(setup.copy(side = choice)) }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SetupLabel(tr("Stockfish's strength", "Niveau de Stockfish"))
        val matched = EngineLadder.playable(profile.rating.nextOpponent)
        val strength = setup.level?.let(EngineLadder::playable) ?: matched
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Choice(tr("Matched", "À ta mesure"), selected = setup.level == null, weight = 1.2f) { onSetup(setup.copy(level = null)) }
            Stepper(
                value = strengthText(strength),
                fixed = setup.level != null,
                onLess = LEVEL_CHOICES.lastOrNull { it < strength }?.let { lower -> { onSetup(setup.copy(level = lower)) } },
                onMore = LEVEL_CHOICES.firstOrNull { it > strength }?.let { higher -> { onSetup(setup.copy(level = higher)) } },
                modifier = Modifier.weight(2f),
            )
        }
    }
}

/** Strengths offered, about every 200 points up to full strength. */
private val LEVEL_CHOICES: List<Int> by lazy {
    ((400..3000 step 200).map(EngineLadder::playable) + EngineLadder.levels.last().elo).distinct().sorted()
}

@Composable
private fun strengthText(elo: Int): String = if (EngineSettings.isFullStrength(elo)) tr("max", "max") else formatNumber(elo)

/** "3 min", "3 | 2": the minutes alone without increment, as the chess sites write them. */
@Composable
private fun clockLabel(control: TimeControl): String =
    if (control.increment == 0) "${control.minutes} min" else "${control.minutes} | ${control.increment}"

/** The colours of the setup fields, on the card they sit on. */
internal class SetupColors(
    val field: Color,
    val text: Color,
    val caption: Color,
    /** The choice made, and its text. */
    val picked: Color,
    val onPicked: Color,
    /** The colour of the card, null for a panel of the page. */
    val face: Color? = null,
) {
    companion object {
        /** On the cobalt Stockfish card. */
        val OnCobalt = SetupColors(Arcade.CobaltShadow, Arcade.OnCobalt, Arcade.OnCobaltSoft, Arcade.OnCobalt, Arcade.Ink, face = Arcade.CobaltShadow)

        /** On a panel of the page. */
        val OnPanel get() = SetupColors(Arcade.Surface2, Arcade.Text, Arcade.Muted, Arcade.Cobalt, Arcade.OnCobalt)
    }
}

internal val LocalSetupColors = staticCompositionLocalOf { SetupColors.OnCobalt }

@Composable
private fun SetupLabel(text: String) {
    Text(text, style = ArcadeType.Caption, color = LocalSetupColors.current.caption)
}

/**
 * The clock of the next game: the one chosen, and on a tap every clock offered, by speed
 * from bullet to classical, or none. The choices open in place, not in a window.
 */
@Composable
internal fun ClockPicker(current: TimeControl?, onPick: (TimeControl?) -> Unit, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SetupLabel(tr("Time control", "Cadence"))
        SetupValue(
            icon = speedIcon(current?.speed),
            text = current?.let { "${speedLabel(it.speed)} · ${clockLabel(it)}" } ?: tr("No clock", "Sans pendule"),
            open = open,
            onClick = { open = !open },
        )
        if (open) {
            ClockChoices(current) {
                onPick(it)
                open = false
            }
        }
    }
}

@Composable
private fun SetupValue(icon: ActionIcon, text: String, open: Boolean, onClick: () -> Unit) {
    val colors = LocalSetupColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag("clock-choice"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionPicture(icon, Modifier.size(24.dp), moves = true)
        Text(text, style = ArcadeType.Strong, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp))
        ActionPicture(ActionIcon.NEXT, Modifier.size(20.dp).rotate(if (open) 270f else 90f), on = colors.face)
    }
}

/** Every clock, by speed, in rows of equal cells; "No clock" first. */
@Composable
private fun ClockChoices(current: TimeControl?, onPick: (TimeControl?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row { Choice(tr("No clock", "Sans pendule"), selected = current == null) { onPick(null) } }
        val columns = TimeControl.PRESETS.values.maxOf { it.size }
        for ((speed, controls) in TimeControl.PRESETS) {
            SpeedLabel(speed, LocalSetupColors.current.caption)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (control in controls) Choice(clockLabel(control), selected = control == current) { onPick(control) }
                repeat(columns - controls.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** One of a row of choices, in an equal share of the row. */
@Composable
private fun RowScope.Choice(
    label: String,
    selected: Boolean,
    weight: Float = 1f,
    description: String = label,
    onClick: () -> Unit,
) {
    val colors = LocalSetupColors.current
    Box(
        Modifier
            .weight(weight)
            .height(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) colors.picked else colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = ArcadeType.Label,
            color = if (selected) colors.onPicked else colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/** − value +: a step down or up through [LEVEL_CHOICES]. A null action is at the end of the range. */
@Composable
private fun Stepper(value: String, fixed: Boolean, onLess: (() -> Unit)?, onMore: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = LocalSetupColors.current
    Row(
        modifier
            .height(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (fixed) colors.picked else colors.field),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (fixed) colors.onPicked else colors.text
        val on = colors.face.takeIf { !fixed }
        StepButton(ActionIcon.LESS, tr("Weaker", "Moins fort"), on, onLess)
        Text(
            value,
            style = ArcadeType.Strong,
            color = ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .testTag("strength"),
        )
        StepButton(ActionIcon.MORE, tr("Stronger", "Plus fort"), on, onMore)
    }
}

@Composable
private fun StepButton(icon: ActionIcon, description: String, on: Color?, onClick: (() -> Unit)?) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        ActionPicture(icon, Modifier.size(18.dp), enabled = onClick != null, on = on)
    }
}
