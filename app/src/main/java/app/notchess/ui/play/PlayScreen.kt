package app.notchess.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.online.TimeControl
import app.notchess.core.play.GameSetup
import app.notchess.core.play.SessionSnapshot
import app.notchess.ui.PlayerProfile
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.Appear
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.Panel
import app.notchess.ui.components.appear
import app.notchess.ui.i18n.tr
import app.notchess.ui.online.OnlineCard
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** "Play" tab: choose an opponent. */
@Composable
fun PlayScreen(
    profile: PlayerProfile,
    savedGame: SessionSnapshot?,
    nextSide: Side,
    /** The next game's setup against Stockfish, and how to change it. */
    setup: GameSetup,
    onSetup: (GameSetup) -> Unit,
    onPlay: () -> Unit,
    /** The free board's clock, null for none, and how to change it. */
    freeBoardClock: TimeControl? = null,
    onFreeBoardClock: (TimeControl?) -> Unit = {},
    onOpenFreeBoard: () -> Unit,
    onPlayOnline: () -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.appear(0).padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tr("Play", "Jouer"), style = ArcadeType.Headline, color = Arcade.Text)
            Text(tr("Real games, at your pace.", "De vraies parties, à ton rythme."), style = ArcadeType.BodySmall, color = Arcade.Muted)
        }

        Appear(1) { StockfishCard(profile, savedGame, nextSide, setup, onSetup, onPlay) }

        Panel(Modifier.appear(2)) {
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
                        tr("Alone or with a friend on the same phone, with or without a clock.", "Seul ou avec un ami sur le même téléphone, avec ou sans pendule."),
                        style = ArcadeType.BodySmall,
                        color = Arcade.Muted,
                    )
                }
            }
            CompositionLocalProvider(LocalSetupColors provides SetupColors.OnPanel) {
                ClockPicker(freeBoardClock, onFreeBoardClock, Modifier.testTag("free-board-clock"))
            }
            ArcadeButton(tr("Open the board", "Ouvrir l'échiquier"), onOpenFreeBoard, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
        }

        Appear(3) { OnlineCard(onPlayOnline) }
    }
}
