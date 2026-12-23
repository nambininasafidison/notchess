package app.notchess.ui.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.notchess.core.Language
import app.notchess.core.Move
import app.notchess.core.Notation
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.engine.EngineException
import app.notchess.core.explorer.ExplorerMove
import app.notchess.core.explorer.OwnGames
import app.notchess.core.explorer.PositionStats
import app.notchess.core.explorer.Results
import app.notchess.core.review.Exploration
import app.notchess.core.review.OpeningBook
import app.notchess.core.review.PositionExplorer
import app.notchess.data.AppServices
import app.notchess.data.NetException
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardPrimaryAction
import app.notchess.ui.components.PictureNote
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.localized
import app.notchess.ui.i18n.tr
import app.notchess.ui.reviews.PageSwitch
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.SideColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * What the analysis board opens on: a line of moves from a start ([moves] in UCI, the first
 * [cursor] of them shown), the board turned to [orientation]. With [repertoireSide], the
 * board builds a line of the opening repertoire for that side.
 */
data class AnalysisRequest(
    val startFen: String? = null,
    val moves: List<String> = emptyList(),
    val cursor: Int = moves.size,
    val orientation: Side = Side.WHITE,
    val repertoireSide: Side? = null,
) {
    /** One line of text, for the saved state of the screen. */
    fun encode(): String = listOf(
        startFen.orEmpty(),
        moves.joinToString(" "),
        cursor.toString(),
        if (orientation == Side.WHITE) "w" else "b",
        when (repertoireSide) {
            Side.WHITE -> "w"
            Side.BLACK -> "b"
            null -> ""
        },
    ).joinToString("|")

    companion object {
        fun decode(text: String?): AnalysisRequest? {
            val parts = text?.split('|')?.takeIf { it.size == 5 } ?: return null
            val moves = parts[1].split(' ').filter { it.isNotBlank() }
            return AnalysisRequest(
                startFen = parts[0].ifEmpty { null },
                moves = moves,
                cursor = parts[2].toIntOrNull()?.coerceIn(0, moves.size) ?: moves.size,
                orientation = if (parts[3] == "b") Side.BLACK else Side.WHITE,
                repertoireSide = when (parts[4]) {
                    "w" -> Side.WHITE
                    "b" -> Side.BLACK
                    else -> null
                },
            )
        }
    }
}

/** The pages of the explorer under the analysis board. */
private enum class ExplorerPage { ENGINE, MASTERS, MINE }

/** Suggestions asked of Stockfish at once. */
private const val ENGINE_LINES = 3

/** Height of the explorer under the board: the board takes what is left. */
private val EXPLORER_HEIGHT = 232.dp

/**
 * The analysis board: any line played from a position, with the opening explorer under it:
 * Stockfish's suggestions, the masters' games and the player's own games through the
 * position shown, each move playable with a tap. It also builds the lines of the opening
 * repertoire ([AnalysisRequest.repertoireSide]), and adds a line to it from anywhere.
 */
@Composable
fun AnalysisScreen(services: AppServices, request: AnalysisRequest, onBack: () -> Unit) {
    val language = LocalLanguage.current
    val start = remember(request.startFen) { request.startFen?.let { runCatching { Position.fromFen(it) }.getOrNull() } ?: Position.START }
    var ucis by rememberSaveable(request) { mutableStateOf(request.moves) }
    var cursor by rememberSaveable(request) { mutableStateOf(request.cursor) }
    var orientation by rememberSaveable(request) { mutableStateOf(request.orientation) }
    var page by rememberSaveable { mutableStateOf(ExplorerPage.ENGINE) }
    var saved by remember(request) { mutableStateOf<Boolean?>(null) }
    val line = remember(start, ucis) { PlayedLine.of(start, ucis, language.notation) }
    val shown = cursor.coerceIn(0, line.moves.size)
    val position = line.positions[shown]
    val play = { move: Move ->
        // A move from the middle of the line replaces what came after it, unless it is the same.
        if (line.moves.getOrNull(shown) == move) {
            cursor = shown + 1
        } else {
            ucis = line.moves.take(shown).map { it.uci } + move.uci
            cursor = shown + 1
        }
        saved = null
    }
    PlatformBackHandler(enabled = true, onBack = onBack)

    val repertoire = services.repertoire.repertoire
    val side = request.repertoireSide ?: orientation
    val prepared = remember(repertoire, position, side) { repertoire.movesAt(side, position) }
    val opening = remember(line, shown) {
        (shown downTo 0).firstNotNullOfOrNull { OpeningBook.standard.nameOf(line.positions[it]) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("analysis")
            .semantics { stateDescription = "moves=$shown/${line.moves.size}:page=${page.name}" },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(ActionIcon.PREVIOUS, tr("Back", "Retour"), onBack)
            Column(Modifier.weight(1f)) {
                Text(
                    when (request.repertoireSide) {
                        Side.WHITE -> tr("New line · White", "Nouvelle ligne · Blancs")
                        Side.BLACK -> tr("New line · Black", "Nouvelle ligne · Noirs")
                        null -> tr("Analysis", "Analyse")
                    },
                    style = ArcadeType.Title,
                    color = Arcade.Text,
                    maxLines = 1,
                )
                Text(
                    opening?.let { "${it.eco} · ${it.name}" } ?: tr("Any move, both sides", "Tous les coups, des deux côtés"),
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                    // A long variation name goes on two lines rather than being cut.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("opening-name"),
                )
            }
        }
        BoardArea(reserve = 52.dp + EXPLORER_HEIGHT) { slot ->
            ChessBoard(
                position,
                orientation = orientation,
                lastMove = line.moves.getOrNull(shown - 1),
                // The repertoire's moves from here, in green.
                arrows = prepared.map { BoardArrow(it.from, it.to, Arcade.Green.copy(alpha = 0.8f)) },
                movableSide = position.sideToMove.takeUnless { position.legalMoves.isEmpty() },
                cornerRadius = slot.corner,
                onMove = play,
                modifier = Modifier.size(slot.size),
            )
            LineMoves(line, shown, onPick = { cursor = it })
            ExplorerPanel(
                services = services,
                position = position,
                page = page,
                onPage = { page = it },
                onPlay = play,
                modifier = Modifier.height(EXPLORER_HEIGHT),
            )
        }
        BoardActionBar {
            BoardAction(tr("Previous", "Précédent"), ActionIcon.PREVIOUS, { cursor = shown - 1 }, enabled = shown > 0)
            BoardAction(tr("Next", "Suivant"), ActionIcon.NEXT, { cursor = shown + 1 }, enabled = shown < line.moves.size)
            BoardAction(tr("Flip the board", "Tourner l'échiquier"), ActionIcon.FLIP, { orientation = orientation.opposite })
            val canSave = shown > 0 && start.toFen() == Position.START.toFen()
            BoardPrimaryAction(
                when (saved) {
                    true -> tr("Saved", "Enregistrée")
                    false -> tr("Already there", "Déjà là")
                    null -> if (request.repertoireSide != null) tr("Save the line", "Enregistrer") else tr("To my repertoire", "Au répertoire")
                },
                onClick = { saved = services.repertoire.add(side, line.moves.take(shown)) },
                weight = 2.4f,
                enabled = canSave && saved == null,
            )
        }
    }
}

/** A line played on the board: its positions (the start first), moves and their SAN. */
private class PlayedLine(val positions: List<Position>, val moves: List<Move>, val sans: List<String>) {
    companion object {
        fun of(start: Position, ucis: List<String>, notation: Notation): PlayedLine {
            val positions = arrayListOf(start)
            val moves = ArrayList<Move>()
            val sans = ArrayList<String>()
            for (uci in ucis) {
                val position = positions.last()
                val move = runCatching { Move.fromUci(uci) }.getOrNull()?.takeIf(position::isLegal) ?: break
                sans += position.toSan(move, notation)
                moves += move
                positions += position.play(move)
            }
            return PlayedLine(positions, moves, sans)
        }
    }
}

/** The moves of the line under the board; a tap goes back to one, the one shown kept in view. */
@Composable
private fun LineMoves(line: PlayedLine, shown: Int, onPick: (Int) -> Unit) {
    val list = rememberLazyListState()
    LaunchedEffect(shown, line.moves.size) {
        if (line.moves.isNotEmpty()) list.animateScrollToItem((shown - 2).coerceIn(0, line.moves.size - 1))
    }
    Box(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
        if (line.moves.isEmpty()) {
            Text(tr("Play a move on the board.", "Joue un coup sur l'échiquier."), style = ArcadeType.BodySmall, color = Arcade.Muted)
        } else {
            LazyRow(state = list, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                items(line.moves.size) { index ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val before = line.positions[index]
                        if (before.sideToMove == Side.WHITE || index == 0) {
                            Text(
                                "${before.fullmoveNumber}${if (before.sideToMove == Side.WHITE) "." else "…"}",
                                style = ArcadeType.Caption,
                                color = Arcade.Faint,
                                modifier = Modifier.padding(start = 6.dp, end = 2.dp),
                            )
                        }
                        val current = index == shown - 1
                        Text(
                            line.sans[index],
                            style = ArcadeType.BodySmall.copy(fontWeight = if (current) FontWeight.Bold else FontWeight.Medium),
                            color = if (current) Color.White else Arcade.Text,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (current) Arcade.Blue else Color.Transparent)
                                .clickable(role = Role.Button) { onPick(index + 1) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The opening explorer of a position: Stockfish's suggestions, the masters' games (Lichess
 * database) and the player's own games, each on its page; a tap on a move plays it.
 */
@Composable
private fun ExplorerPanel(
    services: AppServices,
    position: Position,
    page: ExplorerPage,
    onPage: (ExplorerPage) -> Unit,
    onPlay: (Move) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("explorer")) {
        PageSwitch(
            listOf(tr("Suggestions", "Suggestions"), tr("Masters", "Maîtres"), tr("My games", "Mes parties")),
            page.ordinal,
            onSelect = { onPage(ExplorerPage.entries[it]) },
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            when (page) {
                ExplorerPage.ENGINE -> EnginePage(services, position, onPlay)
                ExplorerPage.MASTERS -> MastersPage(services, position, onPlay)
                ExplorerPage.MINE -> MinePage(services, position, onPlay)
            }
        }
    }
}

/** Stockfish's best moves here, each with its evaluation and the line it starts. */
@Composable
private fun EnginePage(services: AppServices, position: Position, onPlay: (Move) -> Unit) {
    val language = LocalLanguage.current
    val explorer = remember(services.engines) { PositionExplorer(services.engines) }
    DisposableEffect(explorer) { onDispose { explorer.close() } }
    val fen = position.toFen()
    var result by remember { mutableStateOf<Exploration?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(fen) {
        failed = false
        // A short pause: stepping quickly through a line does not ask for each position.
        delay(250)
        try {
            result = explorer.evaluate(position, lines = ENGINE_LINES)
        } catch (e: CancellationException) {
            throw e
        } catch (e: EngineException) {
            failed = true
        }
    }
    val fresh = result?.takeIf { it.fen == fen }
    when {
        failed -> Note(tr("Stockfish could not start. Try again later.", "Stockfish n'a pas pu démarrer. Réessaie plus tard."), ActionIcon.WARNING)
        fresh == null -> Note(tr("Stockfish is thinking…", "Stockfish réfléchit…"), ActionIcon.ANALYSIS)
        fresh.over -> Note(tr("The game is over in this position.", "La partie est finie dans cette position."), ActionIcon.BOARD)
        else -> for (suggestion in fresh.lines) {
            val first = suggestion.move ?: continue
            val words = remember(suggestion, language) { lineWords(position, suggestion.moves, language.notation, 8) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Arcade.Surface)
                    .clickable(role = Role.Button) { onPlay(first) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("suggestion"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val score = suggestion.score
                val whiteAhead = score != null && score.winPercent() >= 50.0
                Box(
                    Modifier
                        .width(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (whiteAhead) SideColors.White else SideColors.Black)
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        score?.display(language) ?: "…",
                        style = ArcadeType.Label,
                        color = if (whiteAhead) SideColors.OnWhite else Color.White,
                        maxLines = 1,
                    )
                }
                Text(words, style = ArcadeType.BodySmall, color = Arcade.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** The masters' games through this position, from the Lichess opening explorer. */
@Composable
private fun MastersPage(services: AppServices, position: Position, onPlay: (Move) -> Unit) {
    val masters = services.masters
    val fen = position.toFen()
    var stats by remember { mutableStateOf<Pair<String, PositionStats>?>(null) }
    var error by remember { mutableStateOf<NetException?>(null) }
    var attempt by remember { mutableStateOf(0) }
    val available = masters.available
    LaunchedEffect(fen, available, attempt) {
        error = null
        if (!available) return@LaunchedEffect
        delay(300)
        try {
            stats = fen to masters.stats(position)
        } catch (e: CancellationException) {
            throw e
        } catch (e: NetException) {
            error = e
        }
    }
    val fresh = stats?.takeIf { it.first == fen }?.second
    when {
        !available -> {
            Note(
                tr(
                    "The masters' games come from the Lichess opening explorer, which needs a Lichess account: link yours in the settings.",
                    "Les parties de maîtres viennent de l'explorateur d'ouvertures de Lichess, qui demande un compte Lichess : relie le tien dans les réglages.",
                ),
                ActionIcon.GLOBE,
            )
            TheoryMoves(position, onPlay)
        }
        error != null -> {
            Note(error!!.error.text.localized(), ActionIcon.WARNING)
            QuietButton(tr("Try again", "Réessayer"), { attempt++ }, icon = ActionIcon.RESTART, modifier = Modifier.fillMaxWidth())
            TheoryMoves(position, onPlay)
        }
        fresh == null -> Note(tr("Looking in the masters' games…", "Recherche dans les parties de maîtres…"), ActionIcon.ANALYSIS)
        fresh.isEmpty -> {
            Note(tr("No master game reached this position.", "Aucune partie de maîtres n'est passée par cette position."), ActionIcon.CROWN)
            TheoryMoves(position, onPlay)
        }
        else -> StatsRows(position, fresh, onPlay)
    }
}

/** The player's own games through this position. */
@Composable
private fun MinePage(services: AppServices, position: Position, onPlay: (Move) -> Unit) {
    val games = services.history.games
    val own = remember(games) { OwnGames(games) }
    val stats = remember(own, position) { own.stats(position) }
    if (stats.isEmpty) {
        Note(tr("None of your games went through this position.", "Aucune de tes parties n'est passée par cette position."), ActionIcon.BOARD)
    } else {
        StatsRows(position, stats, onPlay)
    }
}

/** The opening book's moves from here, when the masters' games cannot be shown. */
@Composable
private fun TheoryMoves(position: Position, onPlay: (Move) -> Unit) {
    val language = LocalLanguage.current
    val theory = remember(position) { OpeningBook.standard.theoryMoves(position) }
    if (theory.isEmpty()) return
    Text(tr("Known theory", "Théorie connue"), style = ArcadeType.Label, color = Arcade.Muted, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
    for ((move, opening) in theory) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button) { onPlay(move) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(position.toSan(move, language.notation), style = ArcadeType.Strong, color = Arcade.Text, modifier = Modifier.width(56.dp), maxLines = 1)
            Text(opening?.name.orEmpty(), style = ArcadeType.Caption, color = Arcade.Muted, modifier = Modifier.weight(1f))
        }
    }
}

/** The results of all the games, then one row per move: its SAN, its number of games and how they ended. */
@Composable
private fun StatsRows(position: Position, stats: PositionStats, onPlay: (Move) -> Unit) {
    val language = LocalLanguage.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val total = stats.results.total.toInt()
        Text(if (total == 1) tr("1 game", "1 partie") else tr("${formatNumber(total)} games", "${formatNumber(total)} parties"), style = ArcadeType.Label, color = Arcade.TextSoft, modifier = Modifier.width(120.dp), maxLines = 1)
        ResultsBar(stats.results, Modifier.weight(1f), language)
    }
    for (entry in stats.moves) {
        MoveRow(position, entry, onPlay, language)
    }
}

@Composable
private fun MoveRow(position: Position, entry: ExplorerMove, onPlay: (Move) -> Unit, language: Language) {
    val san = remember(position, entry.move, language) { runCatching { position.toSan(entry.move, language.notation) }.getOrDefault(entry.move.uci) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button) { onPlay(entry.move) }
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("explorer-move"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(san, style = ArcadeType.Strong, color = Arcade.Text, modifier = Modifier.width(56.dp), maxLines = 1)
        Text(
            language.formatCount(entry.results.total),
            style = ArcadeType.Caption,
            color = Arcade.Muted,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(54.dp),
        )
        ResultsBar(entry.results, Modifier.weight(1f), language)
    }
}

/** How the games ended: White's wins, draws and Black's wins, in their shares of the bar. */
@Composable
fun ResultsBar(results: Results, modifier: Modifier = Modifier, language: Language = LocalLanguage.current) {
    val (white, draws, black) = results.percents()
    val described = if (language == Language.FRENCH) {
        "Blancs $white\u00A0%, nulles $draws\u00A0%, Noirs $black\u00A0%"
    } else {
        "White $white%, draws $draws%, Black $black%"
    }
    Row(
        modifier
            .height(20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Arcade.Surface2)
            .semantics { contentDescription = described },
    ) {
        if (results.total > 0) {
            Segment(white, SideColors.White, SideColors.OnWhite, language)
            Segment(draws, SideColors.Even, Color.White, language)
            Segment(black, SideColors.Black, Color.White, language)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Segment(percent: Int, color: Color, ink: Color, language: Language) {
    if (percent <= 0) return
    Box(
        Modifier
            .weight(percent.toFloat())
            .fillMaxHeight()
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        if (percent >= 14) Text(language.pick("$percent%", "$percent\u00A0%"), style = ArcadeType.Caption, color = ink, maxLines = 1)
    }
}

@Composable
private fun Note(text: String, icon: ActionIcon) = PictureNote(icon, text, Modifier.padding(vertical = 4.dp))

/** "1.e4 e5 2.Nf3": the first [max] moves of [moves] from [start], with their numbers. */
private fun lineWords(start: Position, moves: List<Move>, notation: Notation, max: Int): String {
    val words = ArrayList<String>()
    var position = start
    for ((i, move) in moves.take(max).withIndex()) {
        if (!position.isLegal(move)) break
        val number = when {
            position.sideToMove == Side.WHITE -> "${position.fullmoveNumber}."
            i == 0 -> "${position.fullmoveNumber}…"
            else -> ""
        }
        words += number + position.toSan(move, notation)
        position = position.play(move)
    }
    return words.joinToString(" ")
}
