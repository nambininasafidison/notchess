package app.chesscoach.ui.play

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
import app.chesscoach.core.Position
import app.chesscoach.core.Side
import app.chesscoach.core.coach.AdaptiveOpponent
import app.chesscoach.core.coach.EngineSettings
import app.chesscoach.core.play.SessionSnapshot
import app.chesscoach.ui.PlayerProfile
import app.chesscoach.ui.board.ChessBoard
import app.chesscoach.ui.components.AppIcons
import app.chesscoach.ui.components.ArcadeButton
import app.chesscoach.ui.components.ArcadeSurface
import app.chesscoach.ui.components.Chip
import app.chesscoach.ui.components.Panel
import app.chesscoach.ui.components.formatNumber
import app.chesscoach.ui.theme.Arcade
import app.chesscoach.ui.theme.ArcadeType

/** Onglet « Jouer » : choisir son adversaire. */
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
            Text("Jouer", style = ArcadeType.Headline, color = Arcade.Text)
            Text("De vraies parties, à ton rythme.", style = ArcadeType.BodySmall, color = Arcade.Muted)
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
                    Text("Échiquier libre", style = ArcadeType.TitleSmall, color = Arcade.Text)
                    Text(
                        "Tu joues les deux camps. Sans chrono, sans limite.",
                        style = ArcadeType.BodySmall,
                        color = Arcade.Muted,
                    )
                }
            }
            ArcadeButton("Ouvrir l'échiquier", onOpenFreeBoard, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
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
                    Text("Contre des humains", style = ArcadeType.TitleSmall, color = Arcade.Text)
                    Text("En ligne via Lichess. Le coach se tait pendant la partie.", style = ArcadeType.BodySmall, color = Arcade.Muted)
                }
                Chip("Bientôt", color = Arcade.Surface2, contentColor = Arcade.Muted)
            }
        }
    }
}

@Composable
private fun StockfishCard(profile: PlayerProfile, savedGame: SessionSnapshot?, nextSide: Side, onPlay: () -> Unit) {
    val opponent = savedGame?.config?.opponentElo ?: AdaptiveOpponent.targetElo(profile.elo)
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
                    Text("Contre Stockfish", style = ArcadeType.Title, color = Arcade.Text)
                    Text("Adaptatif · toujours un cran au-dessus de toi", style = ArcadeType.Caption, color = Arcade.CobaltTint)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Toi ${formatNumber(profile.elo)}", color = Arcade.CobaltShadow, contentColor = Arcade.Text)
                val strength = if (EngineSettings.isFullStrength(opponent)) "max" else formatNumber(opponent)
                Chip("Stockfish $strength", color = Arcade.CobaltShadow, contentColor = Arcade.Text, dot = Arcade.GreenLight)
                Chip(
                    if (side == Side.WHITE) "Blancs" else "Noirs",
                    color = Arcade.CobaltShadow,
                    contentColor = Arcade.Text,
                    dot = if (side == Side.WHITE) Arcade.Text else Arcade.Ink,
                )
            }
            Text(
                if (savedGame != null) {
                    "Ta partie t'attend, au coup ${savedGame.moves.size / 2 + 1}. Le coach reprend là où tu t'es arrêté."
                } else {
                    "Après chaque coup, le coach te montre sur l'échiquier ce qui était mieux. Tes erreurs deviennent des révisions."
                },
                style = ArcadeType.BodySmall,
                color = Arcade.CobaltTint,
            )
            ArcadeButton(
                if (savedGame != null) "Reprendre la partie" else "Jouer",
                onClick = onPlay,
                icon = AppIcons.Play,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
