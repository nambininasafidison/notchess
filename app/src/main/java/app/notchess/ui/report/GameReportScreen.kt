package app.notchess.ui.report

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.core.Language
import app.notchess.core.Material
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Score
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.repertoire.Repertoire
import app.notchess.core.review.Exploration
import app.notchess.core.review.GameMistakes
import app.notchess.core.review.GameRating
import app.notchess.core.review.GameRecord
import app.notchess.core.review.GameReport
import app.notchess.core.review.GameSkill
import app.notchess.core.review.GameStats
import app.notchess.core.review.KeyMoment
import app.notchess.core.review.Opening
import app.notchess.core.review.OpeningBook
import app.notchess.core.review.PositionExplorer
import app.notchess.core.review.SkillMark
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.analysis.AnalysisRequest
import app.notchess.ui.art.Scene
import app.notchess.ui.board.BadgeIcon
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardPrimaryAction
import app.notchess.ui.components.MaterialLine
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RisingKing
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.ScenePage
import app.notchess.ui.game.QualityStyle
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.SideColors
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Time on each move when the game replays on its own. */
private const val AUTOPLAY_MS = 1_100L

/**
 * Post-game report, as the chess sites give it, for any game of the history: started here
 * with [onAnalyse] when the game has no analysis at hand (never analysed, or its analysis
 * dropped from the history's cache). The summary comes first, without the board: both
 * players and their accuracy, the evaluation along the game, the opening, both sides' moves
 * by quality and the key moments. The review then goes through the game move by move, by
 * hand or on its own; every move shows its verdict and the coach says why. A move played on
 * the board tries another line from there ("what if…"), which [engines] evaluate as it goes.
 */
@Composable
fun GameReportScreen(
    record: GameRecord?,
    onBack: () -> Unit,
    /** How far the analysis is (0 to 1), null when it is not running. */
    analysisProgress: Float? = null,
    analysisFailed: Boolean = false,
    /** Starts the analysis of the game (nothing if it is done or running). */
    onAnalyse: () -> Unit = {},
    /** The engine for the lines tried on the board; null: they are not evaluated. */
    engines: EngineFactory? = null,
    /** Replays the game's mistakes ("retry my mistakes"); null: not offered. */
    onRetryMistakes: ((GameRecord) -> Unit)? = null,
    /** Opens the analysis board (explorer, suggestions) on a position of the game; null: not offered. */
    onOpenAnalysis: ((AnalysisRequest) -> Unit)? = null,
    /** The player's opening repertoire, to tell where the game left it. */
    repertoire: Repertoire = Repertoire(),
) {
    if (record == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    LaunchedEffect(record.id, record.analysed) { if (!record.analysed) onAnalyse() }
    val language = LocalLanguage.current
    val positions = remember(record) { record.positions() }
    // Moves that can be replayed (all of them, unless the save is damaged).
    val playable = positions.size - 1
    val sans = remember(record, language) { (0 until playable).map { positions[it].toSan(record.moves[it], language.notation) } }
    val moments = remember(record) { GameReport.keyMoments(record) }
    // Every turning point, for the "key moment" buttons (the summary shows the heaviest).
    val keyPlies = remember(record, playable) { GameReport.keyMoments(record, max = Int.MAX_VALUE).map { it.ply }.filter { it < playable } }
    // The ply shown on the board; -1 is the starting position.
    var selected by rememberSaveable(record.id) { mutableStateOf(-1) }
    var playing by rememberSaveable(record.id) { mutableStateOf(false) }
    // A line tried on the board (UCI moves), from the position shown at [triedFrom].
    var tried by rememberSaveable(record.id) { mutableStateOf(emptyList<String>()) }
    var triedFrom by rememberSaveable(record.id) { mutableStateOf(-1) }
    val exploring = tried.isNotEmpty()
    // Any move chosen by hand stops the replay and leaves a line tried.
    val select = { ply: Int ->
        playing = false
        tried = emptyList()
        selected = ply.coerceIn(-1, playable - 1)
    }
    LaunchedEffect(playing, selected) {
        if (!playing) return@LaunchedEffect
        if (selected >= playable - 1) {
            playing = false
            return@LaunchedEffect
        }
        delay(AUTOPLAY_MS)
        selected += 1
    }
    // The summary first; the review then goes through the game move by move.
    var reviewing by rememberSaveable(record.id) { mutableStateOf(false) }
    val review = { ply: Int ->
        select(ply)
        reviewing = true
    }
    PlatformBackHandler(enabled = reviewing) {
        playing = false
        if (exploring) tried = emptyList() else reviewing = false
    }
    if (!reviewing) {
        ReportSummary(
            record = record,
            positions = positions,
            sans = sans,
            moments = moments,
            analysisProgress = analysisProgress,
            analysisFailed = analysisFailed,
            onAnalyse = onAnalyse,
            onBack = onBack,
            onReview = review,
            onRetryMistakes = onRetryMistakes,
            onOpenAnalysis = onOpenAnalysis,
            repertoire = repertoire,
        )
        return
    }

    val explorer = remember(engines) { engines?.let { PositionExplorer(it) } }
    DisposableEffect(explorer) { onDispose { explorer?.close() } }
    val base = shownPosition(record, positions, triedFrom)
    val line = remember(base, tried) { Line.of(base, tried, language) }
    // The last evaluation keeps the bar still while Stockfish looks at the next position.
    var exploration by remember { mutableStateOf<Exploration?>(null) }
    val current = line.positions.last()
    val currentFen = remember(current) { current.toFen() }
    val fresh = exploration?.takeIf { it.fen == currentFen }
    LaunchedEffect(explorer, exploring, currentFen) {
        if (!exploring) exploration = null
        if (!exploring || explorer == null) return@LaunchedEffect
        try {
            exploration = explorer.evaluate(current)
        } catch (e: EngineException) {
            // Without the engine, the line is still played, just not evaluated.
        }
    }

    val atEnd = selected >= playable - 1
    val nextMoment = keyPlies.firstOrNull { it > selected }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("report")
            .semantics {
                stateDescription = "ply=$selected/$playable" + (if (playing) " playing" else "") + (if (exploring) " line=${tried.size}" else "")
            },
    ) {
        Header(record, onBack = {
            playing = false
            tried = emptyList()
            reviewing = false
        })
        // The coach above the board and the moves under it keep their room: the board stays put.
        BoardArea(reserve = 164.dp + SIDE_LINE_HEIGHT * 2) { slot ->
            if (exploring) LineBubble(line, fresh, explorer != null) else CoachBubble(record, positions, sans, selected)
            val boardSize = slot.size - EVAL_BAR_WIDTH
            // Each player above or below the board, with the material of the position shown.
            val shownPosition = if (exploring) current else shownPosition(record, positions, selected)
            val material = remember(shownPosition) { Material.of(shownPosition) }
            SideLine(record, record.playerSide.opposite, material)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                val whiteWin = if (exploring) exploration?.whiteWin else whiteWinAt(record, selected)
                EvalBar(whiteWin, if (exploring) exploration?.score else whiteScoreAt(record, selected), record.playerSide, slot.corner, Modifier.width(EVAL_BAR_WIDTH).height(boardSize))
                if (exploring) {
                    ChessBoard(
                        current,
                        orientation = record.playerSide,
                        lastMove = line.moves.lastOrNull(),
                        arrows = listOfNotNull(fresh?.best?.let { BoardArrow(it.from, it.to, Arcade.Blue) }),
                        movableSide = current.sideToMove.takeUnless { current.legalMoves.isEmpty() },
                        cornerRadius = slot.corner,
                        onMove = { tried = tried + it.uci },
                        modifier = Modifier.size(boardSize),
                    )
                } else {
                    ReportBoard(record, positions, selected, slot.corner, Modifier.size(boardSize)) { move ->
                        val from = shownIndex(record, selected)
                        playing = false
                        // The game's own move goes on in the game; any other tries a line.
                        if (record.moves.getOrNull(from) == move && from < playable) {
                            select(from)
                        } else {
                            triedFrom = selected
                            tried = listOf(move.uci)
                        }
                    }
                }
            }
            SideLine(record, record.playerSide, material)
            if (exploring) {
                LineStrip(line, onPick = { index -> tried = tried.take(index + 1) }, onLeave = { tried = emptyList() })
            } else {
                MoveStrip(record, positions, sans, selected, select)
            }
        }
        BoardActionBar {
            if (exploring) {
                BoardAction(tr("Take back", "Reprendre le coup"), AppIcons.Undo, onClick = { tried = tried.dropLast(1) })
                BoardAction(
                    tr("Best move", "Meilleur coup"),
                    AppIcons.Bulb,
                    onClick = { fresh?.best?.let { tried = tried + it.uci } },
                    enabled = fresh?.best != null,
                )
                if (onOpenAnalysis != null) {
                    BoardAction(tr("Analysis", "Analyse"), AppIcons.Search, onClick = {
                        val from = shownIndex(record, triedFrom)
                        onOpenAnalysis(AnalysisRequest(record.startFen, record.moves.take(from).map { it.uci } + line.moves.map { it.uci }, orientation = record.playerSide))
                    })
                }
                BoardPrimaryAction(tr("Back to the game", "Retour à la partie"), onClick = { tried = emptyList() }, weight = 2.8f)
                return@BoardActionBar
            }
            if (onOpenAnalysis != null) {
                BoardAction(tr("Analysis", "Analyse"), AppIcons.Search, onClick = {
                    playing = false
                    onOpenAnalysis(AnalysisRequest(record.startFen, record.moves.take(shownIndex(record, selected)).map { it.uci }, orientation = record.playerSide))
                })
            }
            BoardAction(
                tr("Key moment", "Moment fort"),
                AppIcons.Star,
                onClick = { nextMoment?.let(select) },
                enabled = nextMoment != null,
            )
            BoardAction(
                if (playing) tr("Pause", "Pause") else tr("Play", "Lecture"),
                if (playing) AppIcons.Pause else AppIcons.Play,
                onClick = {
                    if (playing) {
                        playing = false
                    } else {
                        // From the end, the replay starts again from the beginning.
                        if (selected >= playable - 1) selected = -1
                        playing = true
                    }
                },
                highlight = if (playing) Arcade.Coral else null,
            )
            BoardPrimaryAction(
                if (atEnd) tr("Summary", "Résumé") else tr("Next", "Suivant"),
                onClick = {
                    if (atEnd) {
                        playing = false
                        reviewing = false
                    } else {
                        select(selected + 1)
                    }
                },
            )
        }
    }
}

/** A line tried on the board: its moves from [positions]' first, with their SAN and numbers. */
@Immutable
private class Line(val positions: List<Position>, val moves: List<Move>, val sans: List<String>) {
    companion object {
        fun of(base: Position, ucis: List<String>, language: Language): Line {
            val positions = arrayListOf(base)
            val moves = ArrayList<Move>()
            val sans = ArrayList<String>()
            for (uci in ucis) {
                val position = positions.last()
                val move = runCatching { Move.fromUci(uci) }.getOrNull()?.takeIf(position::isLegal) ?: break
                sans += position.toSan(move, language.notation)
                moves += move
                positions += position.play(move)
            }
            return Line(positions, moves, sans)
        }
    }
}

/** Whether the board shows ply [selected] before it was played: an error, with the best move beside it. */
private fun showsBefore(record: GameRecord, selected: Int): Boolean {
    if (selected < 0) return false
    val note = record.notes[selected]
    return note?.best != null && note.quality?.isError == true
}

/** Index in the positions of what the board shows at [selected]. */
private fun shownIndex(record: GameRecord, selected: Int): Int = when {
    selected < 0 -> 0
    showsBefore(record, selected) -> selected
    else -> selected + 1
}

private val SIDE_LINE_HEIGHT = 26.dp

/** A player beside the board in the review: their name, the pieces they are up and "+N". */
@Composable
private fun SideLine(record: GameRecord, side: Side, material: Material) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(SIDE_LINE_HEIGHT)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            playerName(record, side),
            style = ArcadeType.Label,
            color = Arcade.TextSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        MaterialLine(material, side)
    }
}

private fun shownPosition(record: GameRecord, positions: List<Position>, selected: Int): Position =
    positions[shownIndex(record, selected).coerceIn(0, positions.size - 1)]

/** White's winning chances after ply [selected], from the analysis; null before any move or without it. */
private fun whiteWinAt(record: GameRecord, selected: Int): Double? {
    val win = record.notes[selected]?.eval?.winPercent() ?: return if (selected < 0) 50.0 else null
    return if (record.playerSide == Side.WHITE) win else 100.0 - win
}

private fun whiteScoreAt(record: GameRecord, selected: Int): Score? {
    val score = record.notes[selected]?.eval ?: return null
    return if (record.playerSide == Side.WHITE) score else score.negate()
}

@Composable
private fun Header(record: GameRecord, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
        Column(Modifier.weight(1f)) {
            Text(tr("Game report", "Bilan de la partie"), style = ArcadeType.Title, color = Arcade.Text)
            ResultLine(record)
        }
    }
}

/** The scene of the report: how the game ended for the player. */
private fun resultScene(record: GameRecord): Scene = when {
    record.result.outcome == Outcome.DRAW -> Scene.DRAWN
    // On the free board, one of the two players has won.
    record.bothSidesMine || record.playerScore == 1.0 -> Scene.WON
    else -> Scene.LOST
}

/** How the game ended, against whom and when. */
@Composable
private fun ResultLine(record: GameRecord) {
    val (result, color) = resultText(record)
    val now = remember { System.currentTimeMillis() }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(result, style = ArcadeType.Label, color = color, maxLines = 1)
        Text(
            listOfNotNull(gameSource(record), clockLabel(record), shortDate(record.finishedAt, now)).joinToString(" · ", prefix = "· "),
            style = ArcadeType.Caption,
            color = Arcade.TextSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The board at the selected move: after it with its verdict, or before it with the best
 * move when it was an error. A move played on it is [onTry].
 */
@Composable
private fun ReportBoard(record: GameRecord, positions: List<Position>, selected: Int, corner: Dp, modifier: Modifier, onTry: (Move) -> Unit) {
    val shown = shownPosition(record, positions, selected)
    val movable = shown.sideToMove.takeUnless { shown.legalMoves.isEmpty() }
    if (selected < 0) {
        ChessBoard(shown, orientation = record.playerSide, movableSide = movable, cornerRadius = corner, onMove = onTry, modifier = modifier)
        return
    }
    val move = record.moves[selected]
    val note = record.notes[selected]
    val quality = note?.quality
    val style = quality?.let { QualityStyle.of(it) }
    val badges = if (quality != null && style != null) listOf(BoardBadge(move.to, quality.symbol, style.color, style.ink)) else emptyList()
    val best = note?.best
    if (showsBefore(record, selected) && best != null && style != null) {
        ChessBoard(
            shown,
            orientation = record.playerSide,
            movableSide = movable,
            arrows = listOf(BoardArrow(move.from, move.to, style.color), BoardArrow(best.from, best.to, Arcade.Green)),
            badges = badges,
            cornerRadius = corner,
            onMove = onTry,
            modifier = modifier,
        )
    } else {
        ChessBoard(
            shown,
            orientation = record.playerSide,
            movableSide = movable,
            lastMove = move,
            badges = badges,
            cornerRadius = corner,
            onMove = onTry,
            modifier = modifier,
        )
    }
}

/** White's winning chances, on White's side of the board as the board is turned; [score] for screen readers. */
@Composable
private fun EvalBar(whiteWin: Double?, score: Score?, orientation: Side, corner: Dp, modifier: Modifier) {
    val fraction by animateFloatAsState(((whiteWin ?: 50.0) / 100.0).toFloat().coerceIn(0.03f, 0.97f), tween(350), label = "eval")
    val text = score?.display(LocalLanguage.current)
    val description = if (text != null) tr("Evaluation $text", "Évaluation $text") else tr("Evaluation unknown", "Évaluation inconnue")
    Column(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(SideColors.Black)
            .semantics { contentDescription = description },
    ) {
        if (orientation == Side.WHITE) {
            Spacer(Modifier.weight(1f - fraction).fillMaxWidth())
            Box(Modifier.weight(fraction).fillMaxWidth().background(SideColors.White))
        } else {
            Box(Modifier.weight(fraction).fillMaxWidth().background(SideColors.White))
            Spacer(Modifier.weight(1f - fraction).fillMaxWidth())
        }
    }
}

/**
 * The coach on the move shown, above the board: the move and what it was worth, then why;
 * the best move when it was an error. Its room is kept, so the board doesn't move.
 */
@Composable
private fun CoachBubble(record: GameRecord, positions: List<Position>, sans: List<String>, selected: Int) {
    val language = LocalLanguage.current
    val note = record.notes.getOrDefault(selected, null)?.takeIf { selected >= 0 }
    val quality = note?.quality
    val parts = remember(record, selected, language) { if (selected >= 0) GameReport.explanation(record, positions, selected, language) else null }
    val title: String
    val body: AnnotatedString
    when {
        selected < 0 -> {
            title = tr("Start of the game", "Début de la partie")
            body = AnnotatedString(
                if (record.bothSidesMine) tr("Let's go through the game.", "On revoit la partie.") else tr("Let's go through your game together.", "On revoit ta partie ensemble."),
            )
        }
        quality == null -> {
            title = moveLabel(positions[selected], sans[selected])
            val side = record.sideOf(selected)
            body = AnnotatedString(
                when {
                    record.bothSidesMine -> moverText(side)
                    side == record.playerSide -> tr("Your move.", "Ton coup.")
                    isEngine(record, side) -> tr("Stockfish's move.", "Le coup de Stockfish.")
                    else -> moverText(side)
                },
            )
        }
        else -> {
            title = moveLabel(positions[selected], sans[selected]) + " · " + quality.label(language)
            val best = note.best?.takeIf { quality.isError }
            body = when {
                parts != null -> coachText(parts)
                best != null -> {
                    val bestSan = runCatching { positions[selected].toSan(best, language.notation) }.getOrDefault(best.uci)
                    AnnotatedString(tr("The best move was $bestSan.", "Le meilleur coup était $bestSan."))
                }
                else -> AnnotatedString("")
            }
        }
    }
    val eval = (if (selected >= 0) whiteScoreAt(record, selected) else null)?.display(language)
    Bubble(title, body, eval, quality)
}

/** "White's move." / "Le coup des Blancs." */
@Composable
private fun moverText(side: Side): String =
    if (side == Side.WHITE) tr("White's move.", "Le coup des Blancs.") else tr("Black's move.", "Le coup des Noirs.")

/** The coach on a line tried on the board: the last move, Stockfish's evaluation and its best move from there. */
@Composable
private fun LineBubble(line: Line, exploration: Exploration?, evaluated: Boolean) {
    val language = LocalLanguage.current
    val last = line.moves.size - 1
    val title = if (last >= 0) moveLabel(line.positions[last], line.sans[last]) else tr("Your line", "Ta variante")
    val current = line.positions.last()
    val body = when {
        current.isCheckmate -> tr("Checkmate.", "Échec et mat.")
        current.isStalemate -> tr("Stalemate: a draw.", "Pat : partie nulle.")
        current.hasInsufficientMaterial -> tr("Not enough material left to checkmate: a draw.", "Plus assez de matériel pour mater : nulle.")
        !evaluated -> tr("Try any move: the line is yours.", "Joue les coups que tu veux : la variante est à toi.")
        exploration == null -> tr("Stockfish is looking at the position…", "Stockfish étudie la position…")
        else -> {
            val bestLine = exploration.line.take(4)
            var position = current
            val words = ArrayList<String>()
            for (move in bestLine) {
                if (!position.isLegal(move)) break
                words += position.toSan(move, language.notation)
                position = position.play(move)
            }
            if (words.isEmpty()) {
                tr("Stockfish finds no move here.", "Stockfish ne trouve aucun coup ici.")
            } else {
                tr("Stockfish's best move here: ${words.first()}.", "Le meilleur coup de Stockfish ici : ${words.first()}.") +
                    if (words.size > 1) "\n" + tr("Line: ", "Suite : ") + words.joinToString(" ") else ""
            }
        }
    }
    Bubble(title, AnnotatedString(body), exploration?.score?.display(language), null, Modifier.testTag("line-note"))
}

@Composable
private fun Bubble(title: String, body: AnnotatedString, eval: String?, quality: MoveQuality?, modifier: Modifier = Modifier) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RisingKing(Modifier.size(44.dp), animated = false)
        Column(
            modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Arcade.Surface)
                .testTag("coach-note")
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (quality != null) QualityDot(quality, Modifier.size(22.dp))
                Text(
                    title,
                    style = ArcadeType.Strong,
                    color = quality?.let { QualityStyle.of(it).text } ?: Arcade.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (eval != null) Text(eval, style = ArcadeType.Label, color = Arcade.TextSoft)
            }
            Text(body, style = ArcadeType.BodySmall, color = Arcade.TextSoft, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The moves in a line under the board, the one shown kept in view; arrows step through them. */
@Composable
private fun MoveStrip(record: GameRecord, positions: List<Position>, sans: List<String>, selected: Int, select: (Int) -> Unit) {
    val list = rememberLazyListState()
    LaunchedEffect(selected) {
        if (sans.isNotEmpty()) list.animateScrollToItem((selected - 2).coerceIn(0, sans.size - 1))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StripArrow(AppIcons.Back, tr("Previous move", "Coup précédent"), enabled = selected > -1) { select(selected - 1) }
        LazyRow(
            Modifier.weight(1f),
            state = list,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(sans.size) { ply ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val before = positions[ply]
                    if (before.sideToMove == Side.WHITE || ply == 0) MoveNumber(before)
                    StripMove(record, sans, ply, selected, select)
                }
            }
        }
        StripArrow(AppIcons.ChevronRight, tr("Next move", "Coup suivant"), enabled = selected < sans.size - 1) { select(selected + 1) }
    }
}

/** The line tried, under the board: a tap on a move goes back to it; the cross leaves the line. */
@Composable
private fun LineStrip(line: Line, onPick: (Int) -> Unit, onLeave: () -> Unit) {
    val list = rememberLazyListState()
    LaunchedEffect(line.moves.size) {
        if (line.moves.isNotEmpty()) list.animateScrollToItem(line.moves.size - 1)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 4.dp)
            .testTag("line"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StripArrow(AppIcons.Close, tr("Leave the line", "Quitter la variante"), enabled = true, onClick = onLeave)
        Text(tr("Line", "Variante"), style = ArcadeType.Label, color = Arcade.Blue, modifier = Modifier.padding(end = 6.dp))
        LazyRow(
            Modifier.weight(1f),
            state = list,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(line.moves.size) { index ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val before = line.positions[index]
                    if (before.sideToMove == Side.WHITE || index == 0) MoveNumber(before)
                    val last = index == line.moves.size - 1
                    Text(
                        line.sans[index],
                        style = ArcadeType.BodySmall.copy(fontWeight = if (last) FontWeight.Bold else FontWeight.Medium),
                        color = if (last) Color.White else Arcade.Text,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (last) Arcade.Blue else Color.Transparent)
                            .clickable(role = Role.Button) { onPick(index) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MoveNumber(before: Position) {
    Text(
        "${before.fullmoveNumber}${if (before.sideToMove == Side.WHITE) "." else "…"}",
        style = ArcadeType.Caption,
        color = Arcade.Faint,
        modifier = Modifier.padding(start = 6.dp, end = 2.dp),
    )
}

@Composable
private fun StripArrow(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) Arcade.TextSoft else Arcade.Faint.copy(alpha = 0.5f), modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun StripMove(record: GameRecord, sans: List<String>, ply: Int, selected: Int, select: (Int) -> Unit) {
    val quality = record.notes[ply]?.quality
    val isSelected = ply == selected
    // Marks in the text for the verdicts written with signs; the others show on the board.
    val mark = quality?.symbol?.takeIf { quality.isError || quality == MoveQuality.BRILLIANT || quality == MoveQuality.GREAT }.orEmpty()
    Text(
        sans[ply] + mark,
        style = ArcadeType.BodySmall.copy(fontWeight = if (isSelected || quality?.isError == true) FontWeight.Bold else FontWeight.Medium),
        color = when {
            isSelected -> Color.White
            quality != null && (quality.isError || quality == MoveQuality.BRILLIANT || quality == MoveQuality.GREAT) -> QualityStyle.of(quality).text
            record.bothSidesMine || record.isPlayerMove(ply) -> Arcade.Text
            else -> Arcade.TextSoft
        },
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) Arcade.Cobalt else Color.Transparent)
            .clickable(role = Role.Button) { select(ply) }
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

/** "12. Nf3" or "12… Nf6". */
internal fun moveLabel(before: Position, san: String): String =
    "${before.fullmoveNumber}${if (before.sideToMove == Side.WHITE) "." else "…"} $san"

/** A verdict's mark in its colour: "!!", "?", the thumb, the book… */
@Composable
internal fun QualityDot(quality: MoveQuality, modifier: Modifier) {
    val style = QualityStyle.of(quality)
    BadgeIcon(
        quality.symbol,
        color = style.color,
        ink = style.ink,
        description = null,
        modifier = modifier,
    )
}

private val EVAL_BAR_WIDTH = 12.dp

/**
 * How the game went, before the review and without the board: both players and their
 * accuracy, the evaluation along the game, the opening, both sides' moves by quality and
 * the key moments.
 */
@Composable
private fun ReportSummary(
    record: GameRecord,
    positions: List<Position>,
    sans: List<String>,
    moments: List<KeyMoment>,
    analysisProgress: Float?,
    analysisFailed: Boolean,
    onAnalyse: () -> Unit,
    onBack: () -> Unit,
    onReview: (Int) -> Unit,
    onRetryMistakes: ((GameRecord) -> Unit)?,
    onOpenAnalysis: ((AnalysisRequest) -> Unit)?,
    repertoire: Repertoire,
) {
    ScenePage(
        resultScene(record),
        title = tr("Game report", "Bilan de la partie"),
        modifier = Modifier.testTag("report").semantics { stateDescription = "summary" },
        detail = { ResultLine(record) },
        onBack = onBack,
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (record.analysed) {
                EvalPanel(record, moments, select = onReview)
                ScoreTable(record, positions)
                if (onRetryMistakes != null) RetryPanel(record, onRetryMistakes)
                record.opening?.let { OpeningPanel(it) }
                RepertoirePanel(record, positions, repertoire, onReview, onOpenAnalysis)
                MomentsPanel(record, positions, sans, moments, select = onReview)
            } else {
                ScoreTable(record, positions)
                Panel {
                    if (analysisFailed && analysisProgress == null) {
                        AnalysisFailed(onAnalyse)
                    } else {
                        AnalysisBar(analysisProgress ?: 0f)
                    }
                }
            }
        }
        ArcadeButton(
            tr("Review the game", "Revoir la partie"),
            onClick = { onReview(-1) },
            icon = AppIcons.Play,
            modifier = Modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp).fillMaxWidth(),
        )
    }
}

/** The width of a player's column in the summary's table, and of the kinds of moves between them. */
private val SIDE_COLUMN = 72.dp
private val ICON_COLUMN = 40.dp

/**
 * The players side by side, as on chess sites: the titles on the left, then the player's
 * column, the kinds of moves between, and the opponent's column (White and Black on the
 * free board). Names, ratings and accuracy; once analysed, each side's moves by kind, only
 * the kinds played in this game, the rating each side played at and the advanced stats.
 */
@Composable
private fun ScoreTable(record: GameRecord, positions: List<Position>) {
    val language = LocalLanguage.current
    val me = record.playerSide
    val them = me.opposite
    val counts = remember(record) { Side.entries.associateWith { GameReport.counts(record, it) } }
    val played = if (record.analysed) {
        MoveQuality.entries.filter { q -> Side.entries.sumOf { counts.getValue(it)[q] ?: 0 } > 0 }
    } else {
        emptyList()
    }
    Panel(Modifier.testTag("score-table")) {
        TableRow(tr("Players", "Joueurs"), mine = { PlayerCell(record, me) }, theirs = { PlayerCell(record, them) })
        TableRow(
            tr("Accuracy", "Précision"),
            mine = { AccuracyChip(record.accuracyOf(me), me, language) },
            theirs = { AccuracyChip(record.accuracyOf(them), them, language) },
        )
        if (played.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            for (q in played) {
                val color = QualityStyle.of(q).text
                TableRow(
                    shortLabel(q),
                    modifier = Modifier.height(36.dp),
                    mine = { CountCell(counts.getValue(me)[q] ?: 0, color) },
                    middle = { QualityDot(q, Modifier.size(26.dp)) },
                    theirs = { CountCell(counts.getValue(them)[q] ?: 0, color) },
                )
            }
        }
        val ratings = remember(record) { Side.entries.associateWith { GameRating.of(record, it) } }
        if (ratings.values.any { it != null }) {
            Spacer(Modifier.height(4.dp))
            TableRow(
                tr("Game rating", "Classement de la partie"),
                modifier = Modifier.testTag("game-rating"),
                titleLines = 2,
                mine = { SideChip(ratings[me]?.toString(), me) },
                theirs = { SideChip(ratings[them]?.toString(), them) },
            )
        }
        if (record.analysed) AdvancedStats(record, positions)
    }
}

/**
 * Each side's play in the parts of the game, as chess sites rate it: the opening, the
 * tactical moves and the quiet ones after it, the endgame. A part a side hardly played
 * shows a dash.
 */
@Composable
private fun AdvancedStats(record: GameRecord, positions: List<Position>) {
    val language = LocalLanguage.current
    val me = record.playerSide
    val them = me.opposite
    val skills = remember(record, positions) { Side.entries.associateWith { GameStats.skills(record, it, positions) } }
    if (skills.values.all { marks -> marks.values.all { it == null } }) return
    Column(Modifier.fillMaxWidth().testTag("advanced-stats")) {
        Text(
            tr("Advanced stats", "Statistiques avancées"),
            style = ArcadeType.Title,
            color = Arcade.Text,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        )
        for (skill in GameSkill.entries) {
            TableRow(
                skillLabel(skill),
                modifier = Modifier.height(40.dp),
                mine = { SkillCell(skills.getValue(me)[skill], language) },
                theirs = { SkillCell(skills.getValue(them)[skill], language) },
            )
        }
    }
}

@Composable
private fun skillLabel(skill: GameSkill): String = when (skill) {
    GameSkill.OPENING -> tr("Opening", "Ouverture")
    GameSkill.TACTICS -> tr("Tactics", "Tactique")
    GameSkill.STRATEGY -> tr("Strategy", "Stratégie")
    GameSkill.ENDGAME -> tr("Endgame", "Finale")
}

/** A side's mark in one part of the game: the icon of a move of that quality, its accuracy read aloud. */
@Composable
private fun SkillCell(mark: SkillMark?, language: Language) {
    if (mark == null) {
        Text("—", style = ArcadeType.Title, color = Arcade.Faint, maxLines = 1)
        return
    }
    val description = percent(mark.accuracy, language)
    QualityDot(mark.quality, Modifier.size(26.dp).semantics { contentDescription = description })
}

/** One row of the table: its title on the left, then the player, the middle and the opponent. */
@Composable
private fun TableRow(
    title: String,
    modifier: Modifier = Modifier,
    titleLines: Int = 1,
    mine: @Composable () -> Unit,
    middle: @Composable () -> Unit = {},
    theirs: @Composable () -> Unit,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = ArcadeType.Strong,
            color = Arcade.Text,
            maxLines = titleLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Box(Modifier.width(SIDE_COLUMN), contentAlignment = Alignment.Center) { mine() }
        Box(Modifier.width(ICON_COLUMN), contentAlignment = Alignment.Center) { middle() }
        Box(Modifier.width(SIDE_COLUMN), contentAlignment = Alignment.Center) { theirs() }
    }
}

@Composable
private fun PlayerCell(record: GameRecord, side: Side) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            playerName(record, side),
            style = ArcadeType.Label,
            color = Arcade.Text,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        playerRating(record, side)?.let { Text(it, style = ArcadeType.Caption, color = Arcade.Muted, maxLines = 1) }
    }
}

/** A side's number of moves of one kind, in the kind's colour; none, faint. */
@Composable
private fun CountCell(count: Int, color: Color) {
    Text(count.toString(), style = ArcadeType.Title, color = if (count == 0) Arcade.Faint else color, maxLines = 1)
}

/** The short name of a kind of move, for the table (the review names it in full). */
@Composable
private fun shortLabel(quality: MoveQuality): String = when (quality) {
    MoveQuality.BRILLIANT -> tr("Brilliant", "Brillant")
    MoveQuality.GREAT -> tr("Great", "Remarquable")
    MoveQuality.BEST -> tr("Best", "Meilleur")
    MoveQuality.EXCELLENT -> tr("Excellent", "Excellent")
    MoveQuality.GOOD -> tr("Good", "Bon")
    MoveQuality.BOOK -> tr("Book", "Théorique")
    MoveQuality.INACCURACY -> tr("Inaccuracy", "Imprécision")
    MoveQuality.MISTAKE -> tr("Mistake", "Erreur")
    MoveQuality.MISS -> tr("Miss", "Manqué")
    MoveQuality.BLUNDER -> tr("Blunder", "Gaffe")
}

/** An accuracy in the colour of its side, as on the chess sites. */
@Composable
private fun AccuracyChip(accuracy: Double?, side: Side, language: Language) {
    SideChip(accuracy?.let { percent(it, language) }, side)
}

/** A figure of one side in the side's colour, a dash when unknown. */
@Composable
private fun SideChip(text: String?, side: Side) {
    val white = side == Side.WHITE
    Box(
        Modifier
            .width(SIDE_COLUMN)
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (white) SideColors.White else SideColors.Black),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text ?: "—",
            style = ArcadeType.Title,
            color = if (white) SideColors.OnWhite else Color.White,
            maxLines = 1,
        )
    }
}

/** White's winning chances along the game, the key moments on it; a tap opens the move. */
@Composable
private fun EvalPanel(record: GameRecord, moments: List<KeyMoment>, select: (Int) -> Unit) {
    val curve = remember(record) { GameReport.whiteCurve(record) }
    Panel {
        Text(tr("Evaluation", "Évaluation"), style = ArcadeType.Label, color = Arcade.CobaltInk)
        if (curve.size < 2) {
            Text(tr("No graph for this game.", "Pas de courbe pour cette partie."), style = ArcadeType.BodySmall, color = Arcade.Muted)
            return@Panel
        }
        val plies = record.moves.size.coerceAtLeast(1)
        val white = SideColors.White
        val mid = SideColors.Even
        val dots = moments.map { m -> m to QualityStyle.of(m.quality).color }
        val description = tr("Evaluation graph", "Graphique d'évaluation")
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SideColors.Black)
                .semantics { contentDescription = description }
                .pointerInput(plies) {
                    detectTapGestures { offset ->
                        select(((offset.x / size.width) * plies).toInt().coerceIn(0, plies - 1))
                    }
                },
        ) {
            fun x(ply: Int) = (ply + 1f) / plies * size.width
            fun y(win: Double) = (size.height * (1.0 - win / 100.0)).toFloat().coerceIn(1f, size.height - 1f)
            // White's share from the bottom, starting level before the first move.
            val area = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, y(50.0))
                for ((ply, win) in curve) lineTo(x(ply), y(win))
                lineTo(size.width, y(curve.last().second))
                lineTo(size.width, size.height)
                close()
            }
            drawPath(area, white)
            drawLine(mid, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            for ((moment, color) in dots) {
                val win = curve.firstOrNull { it.first == moment.ply }?.second ?: continue
                drawCircle(SideColors.OnWhite, radius = 6.dp.toPx(), center = Offset(x(moment.ply), y(win)))
                drawCircle(color, radius = 4.5.dp.toPx(), center = Offset(x(moment.ply), y(win)))
            }
        }
    }
}

/** "Retry my mistakes" of this game: its critical moments, to find a better move. */
@Composable
private fun RetryPanel(record: GameRecord, onRetry: (GameRecord) -> Unit) {
    val count = remember(record) { GameMistakes.of(record).size }
    if (count == 0) return
    Panel(Modifier.testTag("retry-game")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QualityDot(MoveQuality.MISTAKE, Modifier.size(30.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Retry my mistakes", "Refaire mes erreurs"), style = ArcadeType.Strong, color = Arcade.Text)
                Text(
                    if (count == 1) tr("1 critical moment to replay", "1 moment critique à rejouer") else tr("$count critical moments to replay", "$count moments critiques à rejouer"),
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                )
            }
        }
        QuietButton(tr("Find better moves", "Trouver de meilleurs coups"), { onRetry(record) }, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * The game against the player's repertoire: how long it followed it and who left it, and
 * a way to add this opening to it.
 */
@Composable
private fun RepertoirePanel(
    record: GameRecord,
    positions: List<Position>,
    repertoire: Repertoire,
    onReview: (Int) -> Unit,
    onOpenAnalysis: ((AnalysisRequest) -> Unit)?,
) {
    if (record.bothSidesMine || record.startFen != null) return
    val language = LocalLanguage.current
    val side = record.playerSide
    val match = remember(record, repertoire) { repertoire.match(side, Position.START, record.moves) }
    val hasLines = repertoire.of(side).isNotEmpty()
    val exit = match.exit
    if (!hasLines && onOpenAnalysis == null) return
    // The opening moves to save: up to where the game left the repertoire, else the book's.
    val toSave = remember(record, match) {
        when {
            exit != null && !exit.byPlayer -> exit.ply + 1
            exit != null -> exit.ply
            // The book's moves, or the first moves of a game it does not know: the line can be cut on the board.
            else -> maxOf(OpeningBook.standard.follow(Position.START, record.moves).plies, match.followed, MIN_SAVED_PLIES)
        }.coerceIn(0, minOf(record.moves.size, MAX_SAVED_PLIES))
    }
    Panel(Modifier.testTag("repertoire-panel")) {
        Text(tr("Your repertoire", "Ton répertoire"), style = ArcadeType.Label, color = Arcade.CobaltInk)
        val text = when {
            !hasLines -> tr("Save this opening to train it.", "Enregistre cette ouverture pour l'entraîner.")
            exit == null && match.followed > 0 ->
                tr("You followed your repertoire for ${match.followed} moves.", "Tu as suivi ton répertoire sur ${match.followed} coups.")
            exit == null -> tr("This game did not meet your repertoire.", "Cette partie n'a pas croisé ton répertoire.")
            else -> {
                val before = positions.getOrNull(exit.ply)
                val number = before?.let { "${it.fullmoveNumber}${if (it.sideToMove == Side.WHITE) "." else "…"}" }.orEmpty()
                val played = before?.let { p -> runCatching { p.toSan(record.moves[exit.ply], language.notation) }.getOrNull() }.orEmpty()
                val expected = before?.let { p -> exit.expected.mapNotNull { runCatching { p.toSan(it, language.notation) }.getOrNull() } }.orEmpty().joinToString(" / ")
                if (exit.byPlayer) {
                    tr("You left your repertoire with $number$played; it had $expected.", "Tu as quitté ton répertoire avec $number$played ; il prévoyait $expected.")
                } else {
                    tr("Your opponent left your repertoire with $number$played.", "Ton adversaire a quitté ton répertoire avec $number$played.")
                }
            }
        }
        Text(text, style = ArcadeType.Body, color = Arcade.Text, modifier = Modifier.testTag("repertoire-note"))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (exit != null) {
                QuietButton(tr("See the move", "Voir le coup"), { onReview(exit.ply) }, modifier = Modifier.weight(1f))
            }
            if (onOpenAnalysis != null && toSave > 0) {
                QuietButton(
                    tr("To my repertoire", "Au répertoire"),
                    { onOpenAnalysis(AnalysisRequest(null, record.moves.take(toSave).map { it.uci }, orientation = side, repertoireSide = side)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Opening moves saved from a game at most. */
private const val MAX_SAVED_PLIES = 20

/** Opening moves offered from a game the book does not know. */
private const val MIN_SAVED_PLIES = 8

@Composable
private fun OpeningPanel(opening: Opening) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QualityDot(MoveQuality.BOOK, Modifier.size(30.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Opening", "Ouverture"), style = ArcadeType.Caption, color = Arcade.Muted)
                Text(opening.name, style = ArcadeType.Strong, color = Arcade.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(opening.eco, style = ArcadeType.Label, color = Arcade.TextSoft)
        }
    }
}

@Composable
private fun MomentsPanel(
    record: GameRecord,
    positions: List<Position>,
    sans: List<String>,
    moments: List<KeyMoment>,
    select: (Int) -> Unit,
) {
    val language = LocalLanguage.current
    Panel {
        Text(tr("Key moments", "Moments clés"), style = ArcadeType.Label, color = Arcade.CobaltInk)
        val shown = moments.filter { it.ply < sans.size }
        if (shown.isEmpty()) {
            Text(tr("No big mistake: a clean game.", "Aucune grosse erreur : partie propre."), style = ArcadeType.BodySmall, color = Arcade.Muted)
        }
        for (moment in shown) {
            val style = QualityStyle.of(moment.quality)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { select(moment.ply) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QualityDot(moment.quality, Modifier.size(30.dp))
                Column(Modifier.weight(1f)) {
                    Text(moveLabel(positions[moment.ply], sans[moment.ply]), style = ArcadeType.Strong, color = Arcade.Text, maxLines = 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(moment.quality.label(language), style = ArcadeType.Caption, color = style.text, maxLines = 1)
                        if (record.bothSidesMine) {
                            Text("· " + playerName(record, record.sideOf(moment.ply)), style = ArcadeType.Caption, color = Arcade.Muted, maxLines = 1)
                        }
                    }
                }
                moment.swing?.let { swing ->
                    val points = swing.roundToInt()
                    if (abs(points) >= 1) {
                        Text(
                            (if (points > 0) "+" else "−") + percent(abs(points).toDouble(), language),
                            style = ArcadeType.Label,
                            color = if (points > 0) Arcade.GreenInk else Arcade.RedInk,
                        )
                    }
                }
                Icon(AppIcons.ChevronRight, contentDescription = null, tint = Arcade.Faint, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** "87%" in English, "87 %" (no-break space) in French. */
private fun percent(value: Double, language: Language): String {
    val n = value.roundToInt()
    return language.pick("$n%", "$n\u00A0%")
}
