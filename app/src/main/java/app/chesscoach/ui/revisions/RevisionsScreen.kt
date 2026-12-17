package app.chesscoach.ui.revisions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.chesscoach.core.Move
import app.chesscoach.core.Notation
import app.chesscoach.core.Position
import app.chesscoach.core.Squares
import app.chesscoach.ui.StoredReview
import app.chesscoach.ui.board.BoardArrow
import app.chesscoach.ui.board.BoardBadge
import app.chesscoach.ui.board.ChessBoard
import app.chesscoach.ui.components.AppIcons
import app.chesscoach.ui.components.ArcadeButton
import app.chesscoach.ui.components.Panel
import app.chesscoach.ui.game.QualityStyle
import app.chesscoach.ui.theme.Arcade
import app.chesscoach.ui.theme.ArcadeType

/** Exemple montré tant qu'il n'y a pas d'erreurs : le piège de Blackburne-Shilling. */
private val ExamplePosition = Position.fromFen("r1bqkbnr/pppp1ppp/8/4p3/2BnP3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")

/** Onglet « Révisions » : tes erreurs, à rejouer jusqu'à les maîtriser. */
@Composable
fun RevisionsScreen(reviews: List<StoredReview>, onPlay: () -> Unit) {
    if (reviews.isEmpty()) {
        EmptyRevisions(onPlay)
        return
    }
    val newestFirst = remember(reviews) { reviews.sortedByDescending { it.createdAt } }
    LazyColumn(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Révisions", style = ArcadeType.Headline, color = Arcade.Text)
                Text(
                    if (reviews.size == 1) "1 erreur de tes parties" else "${reviews.size} erreurs de tes parties",
                    style = ArcadeType.BodySmall,
                    color = Arcade.Muted,
                )
            }
        }
        items(newestFirst, key = { "${it.fen}|${it.played.uci}" }) { review ->
            ReviewCard(review)
        }
        item {
            Text(
                "Bientôt, chaque carte se rejoue : la position revient jusqu'à ce que tu trouves le bon coup.",
                style = ArcadeType.Caption,
                color = Arcade.Faint,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(8.dp),
            )
        }
    }
}

@Composable
private fun ReviewCard(review: StoredReview) {
    val position = remember(review.fen) { runCatching { Position.fromFen(review.fen) }.getOrNull() } ?: return
    val style = QualityStyle.of(review.quality)
    val played = remember(review) { sanOrUci(position, review.played) }
    val best = remember(review) { sanOrUci(position, review.best) }
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ChessBoard(
                position = position,
                orientation = position.sideToMove,
                movableSide = null,
                showCoordinates = false,
                cornerRadius = 10.dp,
                arrows = listOf(
                    BoardArrow(review.played.from, review.played.to, style.color),
                    BoardArrow(review.best.from, review.best.to, Arcade.Green),
                ),
                badges = listOf(BoardBadge(review.played.to, review.quality.symbol, style.color, style.ink)),
                modifier = Modifier.width(112.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(review.quality.label, style = ArcadeType.TitleSmall, color = style.text)
                Text(
                    buildAnnotatedString {
                        append("Tu as joué ")
                        withStyle(SpanStyle(color = style.text, fontWeight = FontWeight.Bold)) { append(played) }
                        append(". Il fallait ")
                        withStyle(SpanStyle(color = Arcade.GreenLight, fontWeight = FontWeight.Bold)) { append(best) }
                        append(".")
                    },
                    style = ArcadeType.BodySmall,
                    color = Arcade.TextSoft,
                )
            }
        }
    }
}

private fun sanOrUci(position: Position, move: Move): String =
    runCatching { position.toSan(move, Notation.FRENCH) }.getOrDefault(move.uci)

@Composable
private fun EmptyRevisions(onPlay: () -> Unit) {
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
