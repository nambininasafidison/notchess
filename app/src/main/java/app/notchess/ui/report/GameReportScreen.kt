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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import app.notchess.core.Language
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.MoveQuality
import app.notchess.core.review.GameRecord
import app.notchess.core.review.GameReport
import app.notchess.core.review.KeyMoment
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardPrimaryAction
import app.notchess.ui.components.Panel
import app.notchess.ui.components.RisingKing
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.game.QualityStyle
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Time on each move when the game replays on its own. */
private const val AUTOPLAY_MS = 1_100L

/**
 * Post-game report, from the analysis of the whole game made once it was over (started
 * here with [onAnalyse] if it is not done yet): accuracy, moves by quality, the
 * evaluation along the game, the key moments and the moves. The game replays move by
 * move, by hand or on its own, and jumps from one key moment to the next; an error
 * shows the best move as an arrow and the coach says why.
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
    val counts = remember(record) { GameReport.counts(record) }
    val curve = remember(record) { GameReport.winCurve(record) }
    val moments = remember(record) { GameReport.keyMoments(record) }
    // Every turning point, for the "key moment" buttons (the panel shows the heaviest).
    val keyPlies = remember(record, playable) { GameReport.keyMoments(record, max = Int.MAX_VALUE).map { it.ply }.filter { it < playable } }
    // The ply shown on the board; -1 is the starting position.
    var selected by rememberSaveable(record.id) { mutableStateOf(-1) }
    var playing by rememberSaveable(record.id) { mutableStateOf(false) }
    // Any move chosen by hand stops the replay.
    val select = { ply: Int ->
        playing = false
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
        reviewing = false
    }
    if (!reviewing) {
        Summary(
            record = record,
            positions = positions,
            sans = sans,
            counts = counts,
            curve = curve,
            moments = moments,
            analysisProgress = analysisProgress,
            analysisFailed = analysisFailed,
            onAnalyse = onAnalyse,
            onBack = onBack,
            onReview = review,
        )
        return
    }
    val atEnd = selected >= playable - 1
    val nextMoment = keyPlies.firstOrNull { it > selected }
    Column(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding()
            .testTag("report")
            .semantics { stateDescription = "ply=$selected/$playable" + if (playing) " playing" else "" },
    ) {
        Header(record, onBack = { reviewing = false })
        // The coach above the board and the moves under it keep their room: the board stays put.
        BoardArea(reserve = 164.dp) { slot ->
            CoachBubble(record, positions, sans, selected)
            val boardSize = slot.size - EVAL_BAR_WIDTH
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                ReportEvalBar(record, selected, slot.corner, Modifier.width(EVAL_BAR_WIDTH).height(boardSize))
                ReportBoard(record, positions, selected, slot.corner, Modifier.size(boardSize))
            }
            MoveStrip(record, positions, sans, selected, select)
        }
        BoardActionBar {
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

/** How the game went, before the review: accuracy, moves by quality, the curve, the key moments. */
@Composable
private fun Summary(
    record: GameRecord,
    positions: List<Position>,
    sans: List<String>,
    counts: Map<MoveQuality, Int>,
    curve: List<Pair<Int, Double>>,
    moments: List<KeyMoment>,
    analysisProgress: Float?,
    analysisFailed: Boolean,
    onAnalyse: () -> Unit,
    onBack: () -> Unit,
    onReview: (Int) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("report")
            .semantics { stateDescription = "summary" },
    ) {
        Header(record, onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (record.analysed) {
                SummaryPanel(record, counts)
                EvalPanel(record, curve, moments, selected = -1, select = onReview)
                MomentsPanel(record, positions, sans, moments, select = onReview)
            } else {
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
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp).fillMaxWidth(),
        )
    }
}

@Composable
private fun Header(record: GameRecord, onBack: () -> Unit) {
    val (result, color) = when (record.playerScore) {
        1.0 -> tr("Victory", "Victoire") to Arcade.GreenLight
        0.0 -> tr("Defeat", "Défaite") to Arcade.RedLight
        else -> tr("Draw", "Nulle") to Arcade.CobaltLight
    }
    val now = remember { System.currentTimeMillis() }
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(result, style = ArcadeType.Label, color = color, maxLines = 1)
                Text(
                    "· Stockfish ${formatNumber(record.opponentElo)} · ${shortDate(record.finishedAt, now)}",
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The board at the selected move: after it, or before it with the best move when it was an error. */
@Composable
private fun ReportBoard(record: GameRecord, positions: List<Position>, selected: Int, corner: Dp, modifier: Modifier) {
    if (selected < 0) {
        ChessBoard(positions.first(), orientation = record.playerSide, movableSide = null, cornerRadius = corner, modifier = modifier)
        return
    }
    val move = record.moves[selected]
    val note = record.notes[selected]
    val quality = note?.quality?.takeIf { record.isPlayerMove(selected) }
    val style = quality?.let { QualityStyle.of(it) }
    val badges = if (quality != null && style != null) listOf(BoardBadge(move.to, quality.symbol, style.color, style.ink)) else emptyList()
    val best = note?.best?.takeIf { quality?.isError == true }
    if (best != null && style != null) {
        ChessBoard(
            positions[selected],
            orientation = record.playerSide,
            movableSide = null,
            arrows = listOf(BoardArrow(move.from, move.to, style.color), BoardArrow(best.from, best.to, Arcade.Green)),
            badges = badges,
            cornerRadius = corner,
            modifier = modifier,
        )
    } else {
        ChessBoard(
            positions[selected + 1],
            orientation = record.playerSide,
            movableSide = null,
            lastMove = move,
            badges = badges,
            cornerRadius = corner,
            modifier = modifier,
        )
    }
}

/** The player's winning chances after the move shown, on White's side of the board. */
@Composable
private fun ReportEvalBar(record: GameRecord, selected: Int, corner: Dp, modifier: Modifier) {
    val playerWin = record.notes[selected]?.eval?.winPercent() ?: 50.0
    val whiteWin = if (record.playerSide == Side.WHITE) playerWin else 100.0 - playerWin
    val fraction by animateFloatAsState((whiteWin / 100.0).toFloat().coerceIn(0.03f, 0.97f), tween(350), label = "eval")
    val score = record.notes[selected]?.eval?.display(LocalLanguage.current)
    val description = if (score != null) tr("Evaluation $score", "Évaluation $score") else tr("Evaluation unknown", "Évaluation inconnue")
    Column(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(Arcade.Line)
            .semantics { contentDescription = description },
    ) {
        if (record.playerSide == Side.WHITE) {
            Spacer(Modifier.weight(1f - fraction).fillMaxWidth())
            Box(Modifier.weight(fraction).fillMaxWidth().background(Arcade.Text))
        } else {
            Box(Modifier.weight(fraction).fillMaxWidth().background(Arcade.Text))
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
    val quality = record.notes.getOrDefault(selected, null)?.quality?.takeIf { selected >= 0 && record.isPlayerMove(selected) }
    val parts = remember(record, selected, language) { if (selected >= 0) GameReport.explanation(record, positions, selected, language) else null }
    val title: String
    val body: AnnotatedString
    when {
        selected < 0 -> {
            title = tr("Start of the game", "Début de la partie")
            body = AnnotatedString(tr("Let's go through your game together.", "On revoit ta partie ensemble."))
        }
        quality == null -> {
            title = moveLabel(positions[selected], sans[selected])
            body = AnnotatedString(
                if (record.isPlayerMove(selected)) tr("Your move.", "Ton coup.") else tr("Stockfish's move.", "Le coup de Stockfish."),
            )
        }
        else -> {
            title = moveLabel(positions[selected], sans[selected]) + " · " + quality.label(language)
            val best = record.notes[selected]?.best?.takeIf { quality.isError }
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
    val eval = record.notes.getOrDefault(selected, null)?.eval?.takeIf { selected >= 0 }?.display(language)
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
            Modifier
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
            Text(body, style = ArcadeType.BodySmall, color = Arcade.TextSoft)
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
                    if (before.sideToMove == Side.WHITE || ply == 0) {
                        Text(
                            "${before.fullmoveNumber}${if (before.sideToMove == Side.WHITE) "." else "…"}",
                            style = ArcadeType.Caption,
                            color = Arcade.Faint,
                            modifier = Modifier.padding(start = 6.dp, end = 2.dp),
                        )
                    }
                    StripMove(record, sans, ply, selected, select)
                }
            }
        }
        StripArrow(AppIcons.ChevronRight, tr("Next move", "Coup suivant"), enabled = selected < sans.size - 1) { select(selected + 1) }
    }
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
    val quality = record.notes[ply]?.quality?.takeIf { record.isPlayerMove(ply) }
    val isSelected = ply == selected
    Text(
        sans[ply] + quality?.symbol.orEmpty(),
        style = ArcadeType.BodySmall.copy(fontWeight = if (isSelected || quality?.isError == true) FontWeight.Bold else FontWeight.Medium),
        color = when {
            isSelected -> Color.White
            quality != null && (quality.isError || quality == MoveQuality.BRILLIANT) -> QualityStyle.of(quality).text
            record.isPlayerMove(ply) -> Arcade.Text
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
private fun moveLabel(before: Position, san: String): String =
    "${before.fullmoveNumber}${if (before.sideToMove == Side.WHITE) "." else "…"} $san"

@Composable
private fun SummaryPanel(record: GameRecord, counts: Map<MoveQuality, Int>) {
    val language = LocalLanguage.current
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val accuracy = record.accuracy?.let { percent(it, language) } ?: "—"
            Text(accuracy, style = ArcadeType.Display, color = accuracyColor(record.accuracy))
            Column(Modifier.weight(1f)) {
                Text(tr("Accuracy", "Précision"), style = ArcadeType.TitleSmall, color = Arcade.Text)
                Text(
                    if (record.rated) tr("Rated game", "Partie classée") else tr("Unrated game", "Partie non classée"),
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (q in MoveQuality.entries) QualityCount(q, counts[q] ?: 0)
        }
    }
}

@Composable
private fun QualityCount(quality: MoveQuality, count: Int) {
    val style = QualityStyle.of(quality)
    val faded = count == 0
    // One line per quality, as a table: its name, how many, its mark.
    Row(
        Modifier.fillMaxWidth().height(36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            quality.label(LocalLanguage.current),
            style = ArcadeType.Body,
            color = if (faded) Arcade.Faint else Arcade.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            count.toString(),
            style = ArcadeType.TitleSmall,
            color = if (faded) Arcade.Faint else style.text,
            textAlign = TextAlign.End,
            modifier = Modifier.width(36.dp),
        )
        QualityDot(quality, Modifier.size(26.dp), faded)
    }
}

@Composable
private fun QualityDot(quality: MoveQuality, modifier: Modifier, faded: Boolean = false) {
    val style = QualityStyle.of(quality)
    Box(
        modifier
            .clip(CircleShape)
            .background(if (faded) Arcade.Surface2 else style.color),
        contentAlignment = Alignment.Center,
    ) {
        Text(quality.symbol, style = ArcadeType.Label.copy(fontWeight = FontWeight.Bold), color = if (faded) Arcade.Faint else style.ink, maxLines = 1)
    }
}

/** The player's winning chances along the game; tap to jump to a move. */
@Composable
private fun EvalPanel(
    record: GameRecord,
    curve: List<Pair<Int, Double>>,
    moments: List<KeyMoment>,
    selected: Int,
    select: (Int) -> Unit,
) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Your advantage", "Ton avantage"), style = ArcadeType.Label, color = Arcade.CobaltLight, modifier = Modifier.weight(1f))
            Text(tr("move by move", "coup par coup"), style = ArcadeType.Caption, color = Arcade.Muted)
        }
        if (curve.size < 2) {
            Text(tr("No graph for this game.", "Pas de courbe pour cette partie."), style = ArcadeType.BodySmall, color = Arcade.Muted)
            return@Panel
        }
        val plies = record.moves.size.coerceAtLeast(1)
        val line = Arcade.CobaltLight
        val area = Arcade.CobaltLight.copy(alpha = 0.22f)
        val mid = Arcade.Line
        val cursor = Arcade.Yellow
        val dots = moments.map { m -> m to QualityStyle.of(m.quality).color }
        val description = tr("Evaluation graph", "Graphique d'évaluation")
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Arcade.Surface2)
                .semantics { contentDescription = description }
                .pointerInput(plies) {
                    detectTapGestures { offset ->
                        select(((offset.x / size.width) * plies).toInt().coerceIn(0, plies - 1))
                    }
                },
        ) {
            fun x(ply: Int) = (ply + 0.5f) / plies * size.width
            fun y(win: Double) = (size.height * (1.0 - win / 100.0)).toFloat().coerceIn(2f, size.height - 2f)
            drawLine(mid, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            val path = Path().apply {
                moveTo(x(curve.first().first), y(curve.first().second))
                for ((ply, win) in curve.drop(1)) lineTo(x(ply), y(win))
            }
            val fill = Path().apply {
                addPath(path)
                lineTo(x(curve.last().first), size.height)
                lineTo(x(curve.first().first), size.height)
                close()
            }
            drawPath(fill, area)
            drawPath(path, line, style = Stroke(width = 2.dp.toPx()))
            if (selected >= 0) {
                drawLine(cursor, Offset(x(selected), 0f), Offset(x(selected), size.height), strokeWidth = 2.dp.toPx())
            }
            for ((moment, color) in dots) {
                val win = curve.firstOrNull { it.first == moment.ply }?.second ?: continue
                drawCircle(Arcade.Surface2, radius = 6.dp.toPx(), center = Offset(x(moment.ply), y(win)))
                drawCircle(color, radius = 4.5.dp.toPx(), center = Offset(x(moment.ply), y(win)))
            }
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
        Text(tr("Key moments", "Moments clés"), style = ArcadeType.Label, color = Arcade.CobaltLight)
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
                    Text(moment.quality.label(language), style = ArcadeType.Caption, color = style.text, maxLines = 1)
                }
                moment.swing?.let { swing ->
                    val points = swing.roundToInt()
                    if (abs(points) >= 1) {
                        Text(
                            (if (points > 0) "+" else "−") + percent(abs(points).toDouble(), language),
                            style = ArcadeType.Label,
                            color = if (points > 0) Arcade.GreenLight else Arcade.RedLight,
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

private fun accuracyColor(accuracy: Double?): Color = when {
    accuracy == null -> Arcade.Muted
    accuracy >= 85 -> Arcade.GreenLight
    accuracy >= 65 -> Arcade.Yellow
    else -> Arcade.RedLight
}

private val EVAL_BAR_WIDTH = 12.dp
