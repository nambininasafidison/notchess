package app.notchess.ui.report

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.Panel
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.game.QualityStyle
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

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
    var selected by rememberSaveable(record.id) { mutableStateOf(playable - 1) }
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
    val controls = ReplayControls(
        canBack = selected > -1,
        canForward = selected < playable - 1,
        playing = playing,
        previousMoment = keyPlies.lastOrNull { it < selected },
        nextMoment = keyPlies.firstOrNull { it > selected },
        onFirst = { select(-1) },
        onPrevious = { select(selected - 1) },
        onPlay = {
            if (playing) {
                playing = false
            } else {
                // From the end, the replay starts again from the beginning.
                if (selected >= playable - 1) selected = -1
                playing = true
            }
        },
        onNext = { select(selected + 1) },
        onLast = { select(playable - 1) },
        onMoment = { select(it) },
    )

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding(),
    ) {
        val boardSize = min(maxWidth - 32.dp - 18.dp, maxHeight * 0.42f).coerceAtLeast(180.dp)
        Column(
            Modifier
                .fillMaxSize()
                .testTag("report")
                .semantics { stateDescription = "ply=$selected/$playable" + if (playing) " playing" else "" },
        ) {
            Header(record, onBack)
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                ReportEvalBar(record, selected, Modifier.width(12.dp).height(boardSize))
                ReportBoard(record, positions, selected, Modifier.size(boardSize))
            }
            MoveCaption(record, positions, sans, selected)
            ReplayBar(controls)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (record.analysed) {
                    CoachNote(record, positions, selected)
                    SummaryPanel(record, counts)
                    EvalPanel(record, curve, moments, selected, select)
                    MomentsPanel(record, positions, sans, moments, select)
                } else {
                    Panel {
                        if (analysisFailed && analysisProgress == null) {
                            AnalysisFailed(onAnalyse)
                        } else {
                            AnalysisBar(analysisProgress ?: 0f)
                            Text(
                                tr("Meanwhile, you can already replay the moves.", "En attendant, tu peux déjà rejouer les coups."),
                                style = ArcadeType.Caption,
                                color = Arcade.Muted,
                            )
                        }
                    }
                }
                MovesPanel(record, positions, sans, selected, select)
                Spacer(Modifier.height(8.dp))
            }
        }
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
private fun ReportBoard(record: GameRecord, positions: List<Position>, selected: Int, modifier: Modifier) {
    if (selected < 0) {
        ChessBoard(positions.first(), orientation = record.playerSide, movableSide = null, modifier = modifier)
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
            modifier = modifier,
        )
    } else {
        ChessBoard(
            positions[selected + 1],
            orientation = record.playerSide,
            movableSide = null,
            lastMove = move,
            badges = badges,
            modifier = modifier,
        )
    }
}

/** The player's winning chances after the move shown, on White's side of the board. */
@Composable
private fun ReportEvalBar(record: GameRecord, selected: Int, modifier: Modifier) {
    val playerWin = record.notes[selected]?.eval?.winPercent() ?: 50.0
    val whiteWin = if (record.playerSide == Side.WHITE) playerWin else 100.0 - playerWin
    val fraction by animateFloatAsState((whiteWin / 100.0).toFloat().coerceIn(0.03f, 0.97f), tween(350), label = "eval")
    val score = record.notes[selected]?.eval?.display(LocalLanguage.current)
    val description = if (score != null) tr("Evaluation $score", "Évaluation $score") else tr("Evaluation unknown", "Évaluation inconnue")
    Column(
        modifier
            .clip(RoundedCornerShape(6.dp))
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

/** The move shown: its number, its quality and, for an error, the move to play instead. */
@Composable
private fun MoveCaption(record: GameRecord, positions: List<Position>, sans: List<String>, selected: Int) {
    val language = LocalLanguage.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (selected < 0) {
            Text(tr("Start", "Départ"), style = ArcadeType.Strong, color = Arcade.Text)
            Text(tr("Tap a move to see it", "Touche un coup pour le voir"), style = ArcadeType.Caption, color = Arcade.Muted)
            return@Column
        }
        val quality = record.notes[selected]?.quality?.takeIf { record.isPlayerMove(selected) }
        Text(
            moveLabel(positions[selected], sans[selected]) + quality?.symbol.orEmpty(),
            style = ArcadeType.Strong,
            color = quality?.let { QualityStyle.of(it).text } ?: Arcade.Text,
            maxLines = 1,
        )
        val best = record.notes[selected]?.best?.takeIf { quality?.isError == true }
        val caption = when {
            quality == null -> if (record.isPlayerMove(selected)) tr("Your move", "Ton coup") else "Stockfish"
            best != null -> {
                val bestSan = runCatching { positions[selected].toSan(best, language.notation) }.getOrDefault(best.uci)
                quality.label(language) + tr(" · best was $bestSan", " · il fallait $bestSan")
            }
            else -> quality.label(language)
        }
        Text(caption, style = ArcadeType.Caption, color = Arcade.Muted, textAlign = TextAlign.Center)
    }
}

/** What the replay buttons can do, and what they do. */
private class ReplayControls(
    val canBack: Boolean,
    val canForward: Boolean,
    val playing: Boolean,
    /** The key moments before and after the move shown, if any. */
    val previousMoment: Int?,
    val nextMoment: Int?,
    val onFirst: () -> Unit,
    val onPrevious: () -> Unit,
    val onPlay: () -> Unit,
    val onNext: () -> Unit,
    val onLast: () -> Unit,
    val onMoment: (Int) -> Unit,
)

/** Replay: start, previous, play or pause, next, end; then the previous and next key moments. */
@Composable
private fun ReplayBar(c: ReplayControls) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReplayButton(AppIcons.First, tr("First move", "Premier coup"), c.canBack, c.onFirst, Modifier.weight(1f))
            ReplayButton(AppIcons.Back, tr("Previous move", "Coup précédent"), c.canBack, c.onPrevious, Modifier.weight(1f))
            val playLabel = if (c.playing) tr("Pause", "Pause") else tr("Play the game", "Rejouer la partie")
            Box(
                Modifier
                    .weight(1.4f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (c.playing) Arcade.CobaltDeep else Arcade.Coral)
                    .clickable(role = Role.Button, onClick = c.onPlay)
                    .semantics { contentDescription = playLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (c.playing) AppIcons.Pause else AppIcons.Play,
                    contentDescription = null,
                    tint = if (c.playing) Color.White else Arcade.OnCoral,
                    modifier = Modifier.size(22.dp),
                )
            }
            ReplayButton(AppIcons.ChevronRight, tr("Next move", "Coup suivant"), c.canForward, c.onNext, Modifier.weight(1f))
            ReplayButton(AppIcons.Last, tr("Last move", "Dernier coup"), c.canForward, c.onLast, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MomentButton(
                tr("Key moment", "Moment fort"),
                tr("Previous key moment", "Moment fort précédent"),
                c.previousMoment,
                forward = false,
                onMoment = c.onMoment,
                modifier = Modifier.weight(1f),
            )
            MomentButton(
                tr("Key moment", "Moment fort"),
                tr("Next key moment", "Moment fort suivant"),
                c.nextMoment,
                forward = true,
                onMoment = c.onMoment,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ReplayButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Arcade.Surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) Arcade.TextSoft else Arcade.Faint.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
    }
}

/** Jumps to the previous or next key moment ([target]); dimmed when there is none that way. */
@Composable
private fun MomentButton(label: String, description: String, target: Int?, forward: Boolean, onMoment: (Int) -> Unit, modifier: Modifier) {
    val enabled = target != null
    val color = if (enabled) Arcade.Yellow else Arcade.Faint.copy(alpha = 0.6f)
    Row(
        modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(Arcade.Surface)
            .clickable(enabled = enabled, role = Role.Button) { target?.let(onMoment) }
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (!forward) Icon(AppIcons.Back, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Icon(AppIcons.Star, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(label, style = ArcadeType.Label, color = if (enabled) Arcade.TextSoft else Arcade.Faint, maxLines = 1)
        if (forward) Icon(AppIcons.ChevronRight, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
    }
}

/** The coach's words on the player's move shown, from the analysis. */
@Composable
private fun CoachNote(record: GameRecord, positions: List<Position>, selected: Int) {
    val language = LocalLanguage.current
    val quality = record.notes[selected]?.quality?.takeIf { record.isPlayerMove(selected) } ?: return
    val parts = remember(record, selected, language) { GameReport.explanation(record, positions, selected, language) } ?: return
    val style = QualityStyle.of(quality)
    Panel(Modifier.testTag("coach-note"), accent = style.color) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QualityDot(quality, Modifier.size(30.dp))
            Text(quality.label(language), style = ArcadeType.TitleSmall, color = style.text, modifier = Modifier.weight(1f))
            record.notes[selected]?.eval?.let {
                Text(it.display(language), style = ArcadeType.Label, color = Arcade.TextSoft)
            }
        }
        Text(coachText(parts), style = ArcadeType.Body, color = Arcade.TextSoft)
    }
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
                    if (record.rated) tr("Rated game", "Partie classée") else tr("Unrated: help taken", "Non classée : aide prise"),
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                )
            }
        }
        val qualities = MoveQuality.entries
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (column in listOf(qualities.take(4), qualities.drop(4))) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (q in column) QualityCount(q, counts[q] ?: 0)
                }
            }
        }
    }
}

@Composable
private fun QualityCount(quality: MoveQuality, count: Int) {
    val style = QualityStyle.of(quality)
    val faded = count == 0
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QualityDot(quality, Modifier.size(22.dp), faded)
        Text(
            quality.label(LocalLanguage.current),
            style = ArcadeType.Caption,
            color = if (faded) Arcade.Faint else Arcade.TextSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(count.toString(), style = ArcadeType.Strong, color = if (faded) Arcade.Faint else style.text)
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
            Text(tr("Not enough analysis for a graph.", "Pas assez d'analyse pour un graphique."), style = ArcadeType.BodySmall, color = Arcade.Muted)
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

@Composable
private fun MovesPanel(
    record: GameRecord,
    positions: List<Position>,
    sans: List<String>,
    selected: Int,
    select: (Int) -> Unit,
) {
    Panel {
        Text(tr("Moves", "Coups"), style = ArcadeType.Label, color = Arcade.CobaltLight)
        // Rows of a white move and a black move; a game started by Black opens with "1…".
        val rows = remember(sans, positions) {
            val list = ArrayList<Pair<Int?, Int?>>()
            var ply = 0
            while (ply < sans.size) {
                if (positions[ply].sideToMove == Side.BLACK) {
                    list += null to ply
                    ply++
                } else {
                    list += ply to (ply + 1).takeIf { it < sans.size }
                    ply += 2
                }
            }
            list
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for ((white, black) in rows) {
                val number = positions[white ?: black!!].fullmoveNumber
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("$number.", style = ArcadeType.Caption, color = Arcade.Faint, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
                    MoveCell(record, sans, white, selected, select, Modifier.weight(1f))
                    MoveCell(record, sans, black, selected, select, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MoveCell(record: GameRecord, sans: List<String>, ply: Int?, selected: Int, select: (Int) -> Unit, modifier: Modifier) {
    if (ply == null) {
        Text("…", style = ArcadeType.BodySmall, color = Arcade.Faint, modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        return
    }
    val quality = record.notes[ply]?.quality?.takeIf { record.isPlayerMove(ply) }
    val isSelected = ply == selected
    Text(
        sans[ply] + quality?.symbol.orEmpty(),
        style = ArcadeType.BodySmall.copy(fontWeight = if (isSelected || quality?.isError == true) FontWeight.Bold else FontWeight.Normal),
        color = when {
            isSelected -> Color.White
            quality != null && (quality.isError || quality == MoveQuality.BRILLIANT) -> QualityStyle.of(quality).text
            record.isPlayerMove(ply) -> Arcade.Text
            else -> Arcade.TextSoft
        },
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) Arcade.Cobalt else Color.Transparent)
            .clickable(role = Role.Button) { select(ply) }
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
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
