package app.notchess.ui.play

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.EngineSettings
import app.notchess.core.play.SessionSnapshot
import app.notchess.ui.PlayerProfile
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.ArcadeSurface
import app.notchess.ui.components.Chip
import app.notchess.ui.components.Panel
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** "Play" tab: choose an opponent. */
@Composable
fun PlayScreen(
    profile: PlayerProfile,
    savedGame: SessionSnapshot?,
    nextSide: Side,
    onPlay: () -> Unit,
    onOpenFreeBoard: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tr("Play", "Jouer"), style = ArcadeType.Headline, color = Arcade.Text)
            Text(tr("Real games, at your pace.", "De vraies parties, à ton rythme."), style = ArcadeType.BodySmall, color = Arcade.Muted)
        }

        StockfishCard(profile, savedGame, nextSide, onPlay)

        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                ChessBoard(
                    position = Position.START,
                    movableSide = null,
                    showCoordinates = false,
                    cornerRadius = 10.dp,
                    modifier = Modifier.width(96.dp),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr("Free board", "Échiquier libre"), style = ArcadeType.TitleSmall, color = Arcade.Text)
                    Text(
                        tr("You play both sides. No clock, no limits.", "Tu joues les deux camps. Sans chrono, sans limite."),
                        style = ArcadeType.BodySmall,
                        color = Arcade.Muted,
                    )
                }
            }
            ArcadeButton(tr("Open the board", "Ouvrir l'échiquier"), onOpenFreeBoard, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
        }

        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Arcade.Surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Users, contentDescription = null, tint = Arcade.CobaltLight, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(tr("Against humans", "Contre des humains"), style = ArcadeType.TitleSmall, color = Arcade.Text)
                    Text(
                        tr("Online via Lichess. The coach stays quiet during the game.", "En ligne via Lichess. Le coach se tait pendant la partie."),
                        style = ArcadeType.BodySmall,
                        color = Arcade.Muted,
                    )
                }
                Chip(tr("Soon", "Bientôt"), color = Arcade.Surface2, contentColor = Arcade.Muted)
            }
        }
    }
}

@Composable
private fun StockfishCard(profile: PlayerProfile, savedGame: SessionSnapshot?, nextSide: Side, onPlay: () -> Unit) {
    val opponent = savedGame?.config?.opponentElo ?: profile.rating.nextOpponent
    val side = savedGame?.config?.playerSide ?: nextSide
    ArcadeSurface(
        onClick = null,
        color = Arcade.Cobalt,
        shadow = Arcade.CobaltShadow,
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Arcade.CobaltShadow),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Engine, contentDescription = null, tint = Arcade.Text, modifier = Modifier.size(24.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(tr("Against Stockfish", "Contre Stockfish"), style = ArcadeType.Title, color = Arcade.Text)
                    Text(tr("Adaptive · always a notch above you", "Adaptatif · toujours un cran au-dessus de toi"), style = ArcadeType.Caption, color = Arcade.CobaltTint)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(tr("You ${formatNumber(profile.elo)}", "Toi ${formatNumber(profile.elo)}"), color = Arcade.CobaltShadow, contentColor = Arcade.Text)
                val strength = if (EngineSettings.isFullStrength(opponent)) "max" else formatNumber(opponent)
                Chip("Stockfish $strength", color = Arcade.CobaltShadow, contentColor = Arcade.Text, dot = Arcade.GreenLight)
                Chip(
                    if (side == Side.WHITE) tr("White", "Blancs") else tr("Black", "Noirs"),
                    color = Arcade.CobaltShadow,
                    contentColor = Arcade.Text,
                    dot = if (side == Side.WHITE) Arcade.Text else Arcade.Ink,
                )
            }
            Text(
                if (savedGame != null) {
                    val move = savedGame.moves.size / 2 + 1
                    tr(
                        "Your game is waiting, at move $move. The coach picks up where you left off.",
                        "Ta partie t'attend, au coup $move. Le coach reprend là où tu t'es arrêté.",
                    )
                } else {
                    tr(
                        "After each move, the coach shows you on the board what was better. Your mistakes become reviews.",
                        "Après chaque coup, le coach te montre sur l'échiquier ce qui était mieux. Tes erreurs deviennent des révisions.",
                    )
                },
                style = ArcadeType.BodySmall,
                color = Arcade.CobaltTint,
            )
            ArcadeButton(
                if (savedGame != null) tr("Resume game", "Reprendre la partie") else tr("Play", "Jouer"),
                onClick = onPlay,
                icon = AppIcons.Play,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
