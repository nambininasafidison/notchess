package app.chesscoach.ui.revisions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.chesscoach.core.Move
import app.chesscoach.core.Position
import app.chesscoach.core.Squares
import app.chesscoach.ui.board.BoardArrow
import app.chesscoach.ui.board.BoardBadge
import app.chesscoach.ui.board.ChessBoard
import app.chesscoach.ui.components.AppIcons
import app.chesscoach.ui.components.ArcadeButton
import app.chesscoach.ui.theme.Arcade
import app.chesscoach.ui.theme.ArcadeType

/** Exemple montré tant qu'il n'y a pas d'erreurs : le piège de Blackburne-Shilling. */
private val ExamplePosition = Position.fromFen("r1bqkbnr/pppp1ppp/8/4p3/2BnP3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")

/** Onglet « Révisions » : tes erreurs, à rejouer jusqu'à les maîtriser. */
@Composable
fun RevisionsScreen(onPlay: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Révisions", style = ArcadeType.Headline, color = Arcade.Text, modifier = Modifier.fillMaxWidth())
        ChessBoard(
            position = ExamplePosition,
            movableSide = null,
            lastMove = Move.fromUci("c6d4"),
            arrows = listOf(BoardArrow(Squares.parse("f3"), Squares.parse("e5"), Arcade.Red)),
            badges = listOf(BoardBadge(Squares.parse("e5"), "??", Arcade.Red)),
            modifier = Modifier.width(220.dp).padding(top = 8.dp),
        )
        Text(
            "Aucune erreur à réviser",
            style = ArcadeType.Title,
            color = Arcade.Text,
            textAlign = TextAlign.Center,
        )
        Text(
            "Chaque erreur de tes parties devient une carte : la position revient, tu rejoues le bon coup. " +
                "Elle revient de moins en moins souvent, jusqu'à ce que ce soit un réflexe.",
            style = ArcadeType.Body,
            color = Arcade.Muted,
            textAlign = TextAlign.Center,
        )
        ArcadeButton("Jouer une partie", onPlay, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}
