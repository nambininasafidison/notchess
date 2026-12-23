package app.notchess.ui.reviews

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Move
import app.notchess.core.Notation
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares
import app.notchess.core.coach.MoveQuality
import app.notchess.core.review.ReviewStatus
import app.notchess.data.ProfileRepository
import app.notchess.data.SoundPlayer
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.PlayerProfile
import app.notchess.ui.StoredReview
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ActionPicture
import app.notchess.ui.art.MoveMark
import app.notchess.ui.art.Scene
import app.notchess.ui.art.ScoreMedal
import app.notchess.ui.art.hourglassEmblem
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.SquareTint
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.Emblem
import app.notchess.ui.components.Panel
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.ScenePage
import app.notchess.ui.components.appear
import app.notchess.ui.components.confetti
import app.notchess.ui.components.formatNumber
import app.notchess.ui.game.QualityStyle
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.report.QualityDot
import app.notchess.ui.report.backText
import app.notchess.ui.report.daysBetween
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Example shown while there are no mistakes: the Blackburne Shilling trap. */
private val ExamplePosition = Position.fromFen("r1bqkbnr/pppp1ppp/8/4p3/2BnP3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")

/**
 * "Reviews" tab: the player's mistakes come back until they are learned. "Review now"
 * drills the due positions; "Retry my mistakes" replays any of them (by kind), and a tap on
 * one replays it alone. With [openings], a second page holds the opening repertoire.
 */
@Composable
fun ReviewsScreen(
    profiles: ProfileRepository,
    sounds: SoundPlayer = SoundPlayer.SILENT,
    onPlay: () -> Unit,
    /** Opens the drill started from the list ([ReviewDrillScreen]). */
    onOpenDrill: () -> Unit = {},
    viewModel: ReviewDrillViewModel = viewModel { ReviewDrillViewModel(profiles, sounds) },
    /** The opening repertoire's page, beside the mistakes; null: the mistakes alone. */
    openings: (@Composable () -> Unit)? = null,
) {
    val profile = profiles.profile
    // The time of the list, read again whenever the reviews change.
    val now = remember(profile.reviews, viewModel.stage) { profiles.now() }
    val due = profile.reviewsDueAt(now)
    var page by rememberSaveable { mutableStateOf(0) }
    val onOpenings = openings != null && page == 1
    ScenePage(
        if (onOpenings) Scene.OPENINGS else Scene.REVIEWS,
        title = tr("Reviews", "Révisions"),
        subtitle = if (onOpenings) tr("Your openings, by heart", "Tes ouvertures, par cœur") else tr("Your mistakes, at the right time", "Tes erreurs, au bon moment"),
        modifier = Modifier
            .testTag("reviews")
            .semantics { stateDescription = "${viewModel.stage.name}:${viewModel.number}/${viewModel.total}:due=$due" },
    ) {
        if (openings != null) {
            PageSwitch(
                listOf(tr("Mistakes", "Erreurs"), tr("Openings", "Ouvertures")),
                page,
                onSelect = { page = it },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 12.dp),
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth().appear(1)) {
            when {
                openings != null && page == 1 -> openings()
                profile.reviews.isEmpty() -> EmptyReviews(onPlay)
                else -> ReviewList(
                    profile,
                    now,
                    onStart = {
                        viewModel.start()
                        onOpenDrill()
                    },
                    onPractise = { reviews ->
                        viewModel.practise(reviews)
                        onOpenDrill()
                    },
                )
            }
        }
    }
}

/** Two or three pages of a screen, side by side; the one shown on a soft pill. */
@Composable
fun PageSwitch(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Arcade.Surface)
            .padding(4.dp)
            .testTag("pages")
            .semantics { stateDescription = "page=$selected" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (active) Arcade.Surface2 else Color.Transparent)
                    .selectable(selected = active, role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = ArcadeType.Strong, color = if (active) Arcade.Text else Arcade.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * The due positions one after the other, full screen, then how it went. Its own close button,
 * Back or the end of the drill go back to the list ([onClose]).
 */
@Composable
fun ReviewDrillScreen(
    profiles: ProfileRepository,
    sounds: SoundPlayer = SoundPlayer.SILENT,
    onClose: () -> Unit,
    viewModel: ReviewDrillViewModel = viewModel { ReviewDrillViewModel(profiles, sounds) },
) {
    val profile = profiles.profile
    val now = remember(profile.reviews, viewModel.stage) { profiles.now() }
    val due = profile.reviewsDueAt(now)
    LaunchedEffect(viewModel.stage) { if (viewModel.stage == DrillStage.IDLE) onClose() }
    PlatformBackHandler(enabled = viewModel.stage != DrillStage.IDLE, onBack = viewModel::close)
    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("reviews")
            .semantics { stateDescription = "${viewModel.stage.name}:${viewModel.number}/${viewModel.total}:due=$due" },
    ) {
        when (viewModel.stage) {
            DrillStage.IDLE -> Unit
            DrillStage.DONE -> Box(Modifier.navigationBarsPadding()) { DrillEnd(viewModel, profile, now) }
            else -> Drill(viewModel)
        }
    }
}

// --- The list ---

/** Which mistakes the list shows and the retry replays. */
private enum class MistakeFilter(val qualities: Set<MoveQuality>?) {
    ALL(null),
    BLUNDERS(setOf(MoveQuality.BLUNDER)),
    MISTAKES(setOf(MoveQuality.MISTAKE)),
    MISSES(setOf(MoveQuality.MISS)),
}

@Composable
private fun ReviewList(profile: PlayerProfile, now: Long, onStart: () -> Unit, onPractise: (List<StoredReview>) -> Unit) {
    var filter by rememberSaveable { mutableStateOf(MistakeFilter.ALL) }
    val sorted = remember(profile.reviews, now) {
        profile.reviews.sortedWith(
            compareBy<StoredReview>({ it.status(now).ordinal }, { if (it.isLearned) -(it.schedule.lastReviewedAt ?: it.createdAt) else it.schedule.dueAt }),
        )
    }
    val shown = remember(sorted, filter) { sorted.filter { filter.qualities == null || it.quality in filter.qualities!! } }
    val due = sorted.count { it.status(now) == ReviewStatus.DUE }
    val coming = sorted.count { it.status(now) == ReviewStatus.UPCOMING }
    val learned = sorted.count { it.isLearned }
    LazyColumn(
        Modifier.fillMaxSize().testTag("review-list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            if (due > 0) {
                DuePanel(due, onStart)
            } else {
                CaughtUpPanel(sorted.filter { !it.isLearned }.minOfOrNull { it.schedule.dueAt }, now)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CountTile(due, tr("due", "à revoir"), if (due > 0) Arcade.CoralInk else Arcade.Text, Modifier.weight(1f))
                CountTile(coming, tr("coming back", "à venir"), Arcade.CobaltInk, Modifier.weight(1f))
                CountTile(learned, tr("learned", "maîtrisées"), Arcade.GreenInk, Modifier.weight(1f))
            }
        }
        item { RetryPanel(sorted, filter, onFilter = { filter = it }, onRetry = { onPractise(shown.sortedByDescending { it.createdAt }.take(RETRY_MAX)) }) }
        items(shown, key = { it.key }) { review -> ReviewCard(review, now, onClick = { onPractise(listOf(review)) }) }
    }
}

/** Mistakes replayed in one "retry", at most: the latest first. */
private const val RETRY_MAX = 20

/**
 * "Retry my mistakes": the critical moments of the player's games again, any of them,
 * due or not; the kinds of mistakes to replay chosen above.
 */
@Composable
private fun RetryPanel(reviews: List<StoredReview>, filter: MistakeFilter, onFilter: (MistakeFilter) -> Unit, onRetry: () -> Unit) {
    val language = LocalLanguage.current
    Panel(Modifier.testTag("retry")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionPicture(ActionIcon.TARGET, Modifier.size(48.dp), moves = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(tr("Retry my mistakes", "Refaire mes erreurs"), style = ArcadeType.TitleSmall, color = Arcade.Text)
                Text(
                    tr("Replay the critical moments of your games and find a better move.", "Rejoue les moments critiques de tes parties et trouve un meilleur coup."),
                    style = ArcadeType.BodySmall,
                    color = Arcade.Muted,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (f in MistakeFilter.entries) {
                val count = reviews.count { f.qualities == null || it.quality in f.qualities }
                val active = f == filter
                val name = when (f) {
                    MistakeFilter.ALL -> tr("All", "Toutes")
                    else -> f.qualities!!.single().label(language)
                }
                Row(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(if (active) Arcade.Surface2 else Color.Transparent)
                        .selectable(selected = active, role = Role.Tab) { onFilter(f) }
                        .semantics { contentDescription = "$name: $count" },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (f == MistakeFilter.ALL) {
                        Text(tr("All", "Toutes"), style = ArcadeType.Label, color = if (active) Arcade.Text else Arcade.Muted, maxLines = 1)
                    } else {
                        QualityDot(f.qualities!!.single(), Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(formatNumber(count), style = ArcadeType.Label, color = if (active) Arcade.Text else Arcade.Muted, maxLines = 1)
                }
            }
        }
        val count = reviews.count { filter.qualities == null || it.quality in filter.qualities }
        ArcadeButton(
            tr("Replay", "Rejouer") + " (${formatNumber(minOf(count, RETRY_MAX))})",
            onRetry,
            icon = ActionIcon.RESTART,
            enabled = count > 0,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DuePanel(due: Int, onStart: () -> Unit) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(formatNumber(due), style = ArcadeType.Display, color = Arcade.CoralInk)
            Column(Modifier.weight(1f)) {
                Text(
                    if (due == 1) tr("position due today", "position à revoir aujourd'hui") else tr("positions due today", "positions à revoir aujourd'hui"),
                    style = ArcadeType.TitleSmall,
                    color = Arcade.Text,
                )
                Text(
                    if (due == 1) tr("Find the best move.", "Trouve le meilleur coup.") else tr("Find the best move in each one.", "Trouve le meilleur coup dans chacune."),
                    style = ArcadeType.BodySmall,
                    color = Arcade.Muted,
                )
            }
        }
        ArcadeButton(tr("Review now", "Réviser maintenant"), onStart, icon = ActionIcon.PLAY, modifier = Modifier.fillMaxWidth())
    }
}

/** Nothing due: when the next one comes back. */
@Composable
private fun CaughtUpPanel(nextDue: Long?, now: Long) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Emblem(Scene.REVIEWS.world) { hourglassEmblem() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tr("Nothing due today", "Rien à revoir aujourd'hui"), style = ArcadeType.TitleSmall, color = Arcade.Text)
                Text(
                    when {
                        nextDue == null -> tr("Every position is learned.", "Toutes tes positions sont maîtrisées.")
                        daysBetween(now, nextDue) <= 0 -> tr("Next one later today.", "La prochaine plus tard aujourd'hui.")
                        daysBetween(now, nextDue) == 1 -> tr("Next one tomorrow.", "La prochaine demain.")
                        else -> {
                            val days = daysBetween(now, nextDue)
                            tr("Next one in $days days.", "La prochaine dans $days jours.")
                        }
                    },
                    style = ArcadeType.BodySmall,
                    color = Arcade.Muted,
                )
            }
        }
    }
}

@Composable
private fun CountTile(count: Int, label: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Arcade.Surface)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(formatNumber(count), style = ArcadeType.Title, color = color, maxLines = 1)
        Text(label, style = ArcadeType.Caption, color = Arcade.Muted, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ReviewCard(review: StoredReview, now: Long, onClick: () -> Unit) {
    val position = remember(review.fen) { runCatching { Position.fromFen(review.fen) }.getOrNull() } ?: return
    val style = QualityStyle.of(review.quality)
    val status = review.status(now)
    val notation = LocalLanguage.current.notation
    val played = remember(review, notation) { review.played?.let { sanOrUci(position, it, notation) } }
    val best = remember(review, notation) { sanOrUci(position, review.best, notation) }
    val youPlayed = tr("You played ", "Tu as joué ")
    val bestWas = tr("Best: ", "Il fallait ")
    val solutionAsked = tr("Solution asked. ", "Solution demandée. ")
    // The answer stays hidden until the position is learned: it is the question of the drill.
    val showBest = status == ReviewStatus.LEARNED
    Panel(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClickLabel = tr("Replay", "Rejouer"), onClick = onClick),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ChessBoard(
                position = position,
                orientation = position.sideToMove,
                movableSide = null,
                showCoordinates = false,
                cornerRadius = 10.dp,
                arrows = listOfNotNull(
                    review.played?.let { BoardArrow(it.from, it.to, style.color) },
                    if (showBest) BoardArrow(review.best.from, review.best.to, Arcade.Green) else null,
                ),
                badges = listOfNotNull(review.played?.let { BoardBadge(it.to, MoveMark.of(review.quality)) }),
                modifier = Modifier.width(104.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusLabel(review, status, now)
                Text(review.quality.label(LocalLanguage.current), style = ArcadeType.TitleSmall, color = style.text)
                Text(
                    buildAnnotatedString {
                        if (played != null) {
                            append(youPlayed)
                            withStyle(SpanStyle(color = style.text, fontWeight = FontWeight.Bold)) { append(played) }
                            append(". ")
                        } else {
                            append(solutionAsked)
                        }
                        if (showBest) {
                            append(bestWas)
                            withStyle(SpanStyle(color = Arcade.GreenInk, fontWeight = FontWeight.Bold)) { append(best) }
                            append(".")
                        }
                    },
                    style = ArcadeType.BodySmall,
                    color = Arcade.TextSoft,
                )
            }
        }
    }
}

@Composable
private fun StatusLabel(review: StoredReview, status: ReviewStatus, now: Long) {
    val (text, color) = when (status) {
        ReviewStatus.DUE -> tr("Due today", "À revoir aujourd'hui") to Arcade.CoralInk
        ReviewStatus.UPCOMING -> backText(review.schedule.dueAt, now) to Arcade.CobaltInk
        ReviewStatus.LEARNED -> tr("Learned", "Maîtrisée") to Arcade.GreenInk
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text, style = ArcadeType.Caption, color = color, maxLines = 1)
    }
}

private fun sanOrUci(position: Position, move: Move, notation: Notation): String =
    runCatching { position.toSan(move, notation) }.getOrDefault(move.uci)

// --- The drill ---

@Composable
private fun Drill(viewModel: ReviewDrillViewModel) {
    val review = viewModel.current ?: return
    val position = viewModel.position
    val side = position.sideToMove
    val stage = viewModel.stage
    val shownLine = viewModel.line
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(ActionIcon.CLOSE, tr("Stop the review", "Arrêter la révision"), viewModel::close)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row {
                    Text(
                        when (viewModel.mode) {
                            DrillMode.DUE -> tr("Review", "Révision")
                            DrillMode.PRACTICE -> tr("Retry my mistakes", "Refaire mes erreurs")
                            DrillMode.GAME -> tr("Mistakes of the game", "Erreurs de la partie")
                        },
                        style = ArcadeType.Label,
                        color = Arcade.CobaltInk,
                        modifier = Modifier.weight(1f),
                    )
                    Text("${viewModel.number} / ${viewModel.total}", style = ArcadeType.Label, color = Arcade.Muted)
                }
                val answered = if (stage == DrillStage.RIGHT || stage == DrillStage.WRONG) viewModel.number else viewModel.number - 1
                ProgressBar(answered.toFloat() / viewModel.total.coerceAtLeast(1), color = Arcade.Coral)
            }
        }
        BoardArea(reserve = 150.dp) { slot ->
            DrillPrompt(viewModel, review, position)
            val best = review.best
            val answer = viewModel.answer
            val right = stage == DrillStage.RIGHT && answer != null
            val lastTry = viewModel.lastTry
            when {
                shownLine != null -> ChessBoard(
                    position = shownLine.position,
                    orientation = side,
                    lastMove = shownLine.lastMove,
                    arrows = listOfNotNull(
                        shownLine.moves.getOrNull(shownLine.shown)?.let {
                            BoardArrow(it.from, it.to, if (shownLine.kind == LineKind.BEST) Arcade.Green else Arcade.Red)
                        },
                    ),
                    movableSide = null,
                    cornerRadius = slot.corner,
                    modifier = Modifier.size(slot.size).testTag("drill-line"),
                )
                stage == DrillStage.CONTEXT -> ChessBoard(
                    position = viewModel.contextPosition ?: position,
                    orientation = side,
                    lastMove = viewModel.contextMove,
                    movableSide = null,
                    cornerRadius = slot.corner,
                    modifier = Modifier.size(slot.size),
                )
                else -> ChessBoard(
                    position = if (right) position.play(answer!!) else position,
                    orientation = side,
                    lastMove = if (right) answer else viewModel.contextMove,
                    arrows = when {
                        stage == DrillStage.WRONG -> listOfNotNull(
                            answer?.let { BoardArrow(it.from, it.to, Arcade.Red) },
                            BoardArrow(best.from, best.to, Arcade.Green),
                        )
                        stage == DrillStage.CHECKING && answer != null -> listOf(BoardArrow(answer.from, answer.to, Arcade.Blue))
                        stage == DrillStage.ASKING && lastTry != null -> listOf(BoardArrow(lastTry.from, lastTry.to, Arcade.Red.copy(alpha = 0.55f)))
                        else -> emptyList()
                    },
                    badges = when {
                        right -> listOf(BoardBadge(answer!!.to, MoveMark.RIGHT))
                        stage == DrillStage.WRONG && answer != null -> listOf(BoardBadge(answer.to, MoveMark.WRONG))
                        stage == DrillStage.ASKING && lastTry != null -> listOf(BoardBadge(lastTry.to, MoveMark.WRONG))
                        else -> emptyList()
                    },
                    tints = if (viewModel.hinted && stage == DrillStage.ASKING) listOf(SquareTint(best.from, Arcade.Green, 0.55f)) else emptyList(),
                    movableSide = if (stage == DrillStage.ASKING) side else null,
                    cornerRadius = slot.corner,
                    onMove = viewModel::play,
                    modifier = Modifier.size(slot.size),
                )
            }
            // The room of the button is kept while the player looks for the move: the board stays put.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    shownLine != null -> ArcadeButton(
                        tr("Back to the position", "Retour à la position"),
                        viewModel::closeLine,
                        icon = ActionIcon.PREVIOUS,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    stage == DrillStage.RIGHT || stage == DrillStage.WRONG -> {
                        val last = viewModel.number >= viewModel.total
                        val nextLabel = if (last) tr("See the results", "Voir le bilan") else tr("Next", "Suivant")
                        ArcadeButton(nextLabel, viewModel::next, icon = ActionIcon.CONTINUE, modifier = Modifier.fillMaxWidth())
                    }
                    stage == DrillStage.CONTEXT -> QuietButton(tr("Skip", "Passer"), viewModel::skipContext, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        BoardActionBar {
            when {
                shownLine != null -> {
                    BoardAction(tr("Previous", "Précédent"), ActionIcon.PREVIOUS, { viewModel.stepLine(forward = false) }, enabled = shownLine.shown > 0)
                    BoardAction(tr("Next", "Suivant"), ActionIcon.NEXT, { viewModel.stepLine(forward = true) }, enabled = shownLine.shown < shownLine.moves.size)
                }
                stage == DrillStage.RIGHT || stage == DrillStage.WRONG -> {
                    BoardAction(
                        tr("Why was it a mistake?", "Pourquoi était-ce une erreur ?"),
                        ActionIcon.WHY,
                        viewModel::showWhy,
                        enabled = review.played != null && position.isLegal(review.played),
                    )
                    BoardAction(tr("Best line", "La bonne suite"), ActionIcon.PLAY, viewModel::showBest)
                }
                else -> {
                    val asking = stage == DrillStage.ASKING
                    BoardAction(tr("Hint", "Indice"), ActionIcon.HINT, viewModel::hint, enabled = asking && !viewModel.hinted, lit = viewModel.hinted)
                    BoardAction(tr("Why not this move?", "Pourquoi pas ce coup ?"), ActionIcon.WHY, viewModel::showWhyTry, enabled = asking && viewModel.lastTry != null)
                    BoardAction(tr("Solution", "Solution"), ActionIcon.SOLUTION, viewModel::reveal, enabled = asking)
                }
            }
        }
    }
}

/** What to do, then how it went: the move found, or the one that had to be played; or what the line shown explains. */
@Composable
private fun DrillPrompt(viewModel: ReviewDrillViewModel, review: StoredReview, position: Position) {
    val notation = LocalLanguage.current.notation
    val stage = viewModel.stage
    val shownLine = viewModel.line
    val playedSan = remember(review, notation) { review.played?.let { sanOrUci(position, it, notation) } }
    val title: String
    val color: Color
    val detail: AnnotatedString
    if (shownLine != null) {
        val words = remember(shownLine, notation) { lineText(shownLine.start, shownLine.moves, notation) }
        when (shownLine.kind) {
            LineKind.WHY -> {
                title = tr("Why not ${playedSan.orEmpty()}", "Pourquoi pas ${playedSan.orEmpty()}")
                color = Arcade.RedInk
            }
            LineKind.WHY_TRY -> {
                val tried = viewModel.lastTry?.let { sanOrUci(position, it, notation) }.orEmpty()
                title = tr("Why not $tried", "Pourquoi pas $tried")
                color = Arcade.RedInk
            }
            LineKind.BEST -> {
                title = tr("The best line", "La bonne suite")
                color = Arcade.GreenInk
            }
        }
        detail = AnnotatedString(
            when {
                viewModel.lineLoading -> tr("Stockfish is looking…", "Stockfish cherche…")
                words.isEmpty() -> tr("No line to show.", "Aucune suite à montrer.")
                shownLine.kind == LineKind.BEST -> words
                else -> tr("The answer: ", "La réponse : ") + words
            },
        )
    } else {
        when (stage) {
            DrillStage.CONTEXT -> {
                title = tr("In your game…", "Dans ta partie…")
                color = Arcade.CobaltInk
                detail = AnnotatedString(tr("Here is how the position came.", "Voici comment la position est arrivée."))
            }
            DrillStage.CHECKING -> {
                title = tr("Checking…", "Vérification…")
                color = Arcade.Text
                detail = AnnotatedString(tr("Stockfish compares your move with the best one.", "Stockfish compare ton coup au meilleur."))
            }
            DrillStage.RIGHT -> {
                title = tr("Right!", "Bien vu !")
                color = Arcade.GreenInk
                val san = remember(review, viewModel.answer, notation) { sanOrUci(position, viewModel.answer ?: review.best, notation) }
                detail = buildAnnotatedString {
                    withStyle(SpanStyle(color = Arcade.GreenInk, fontWeight = FontWeight.Bold)) { append(san) }
                    append(if (viewModel.alternative) tr(": as good as the best move.", " : aussi bon que le meilleur coup.") else tr(": that's the move.", " : c'est le coup."))
                }
            }
            DrillStage.WRONG -> {
                title = tr("The solution", "La solution")
                color = Arcade.RedInk
                val san = remember(review, notation) { sanOrUci(position, review.best, notation) }
                detail = buildAnnotatedString {
                    append(tr("The move was ", "Il fallait "))
                    withStyle(SpanStyle(color = Arcade.GreenInk, fontWeight = FontWeight.Bold)) { append(san) }
                    append(".")
                }
            }
            else -> {
                val turn = if (position.sideToMove == Side.WHITE) tr("White to play", "Aux Blancs de jouer") else tr("Black to play", "Aux Noirs de jouer")
                if (viewModel.lastTry != null) {
                    title = tr("Not this one", "Pas ce coup-là")
                    color = Arcade.RedInk
                    val left = viewModel.triesLeft
                    detail = AnnotatedString(
                        if (left == 1) tr("One more try.", "Encore un essai.") else tr("$left more tries.", "Encore $left essais."),
                    )
                } else if (review.fromGame && playedSan != null) {
                    title = tr("Find a better move", "Trouve un meilleur coup")
                    color = Arcade.Text
                    detail = buildAnnotatedString {
                        append(tr("You played ", "Tu avais joué "))
                        withStyle(SpanStyle(color = QualityStyle.of(review.quality).text, fontWeight = FontWeight.Bold)) { append(playedSan) }
                        append(" · ")
                        append(turn)
                    }
                } else {
                    title = tr("Find the best move", "Trouve le meilleur coup")
                    color = Arcade.Text
                    detail = AnnotatedString(turn)
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = ArcadeType.Title, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(detail, style = ArcadeType.Body, color = Arcade.TextSoft, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("drill-detail"))
    }
}

/** A line in figurine-free notation with its move numbers: "12…Nxe5 13.Qd4 c5". */
private fun lineText(start: Position, moves: List<Move>, notation: Notation): String {
    val words = ArrayList<String>()
    var position = start
    for ((i, move) in moves.withIndex()) {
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

/** End of the drill: how it went, and when the next one is. */
@Composable
private fun DrillEnd(viewModel: ReviewDrillViewModel, profile: PlayerProfile, now: Long) {
    val stillDue = profile.reviewsDueAt(now)
    val nextDue = profile.reviews.filter { !it.isLearned && !it.schedule.isDue(now) }.minOfOrNull { it.schedule.dueAt }
    ScenePage(Scene.REVIEWS, title = tr("Review done", "Révision terminée"), modifier = Modifier.confetti(seed = 5)) {
        // The results sit in the middle of the room left, and scroll on a short screen.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                DrillResults(viewModel, stillDue, nextDue, now)
            }
        }
    }
}

@Composable
private fun DrillResults(viewModel: ReviewDrillViewModel, stillDue: Int, nextDue: Long?, now: Long) {
    ScoreMedal(viewModel.firstTry, viewModel.positions)
    Text(
        tr("found at the first try", "trouvées du premier coup"),
        style = ArcadeType.BodySmall,
        color = Arcade.Muted,
    )
    val learned = viewModel.learned
    if (learned > 0) {
        Text(
            if (learned == 1) tr("1 position learned", "1 position maîtrisée") else tr("$learned positions learned", "$learned positions maîtrisées"),
            style = ArcadeType.TitleSmall,
            color = Arcade.GreenInk,
        )
    }
    Text(
        when {
            stillDue > 0 -> if (stillDue == 1) tr("1 to replay now.", "1 à rejouer maintenant.") else tr("$stillDue to replay now.", "$stillDue à rejouer maintenant.")
            nextDue == null -> tr("Everything is learned.", "Tout est maîtrisé.")
            daysBetween(now, nextDue) <= 0 -> tr("Back later today.", "Rendez-vous plus tard aujourd'hui.")
            daysBetween(now, nextDue) == 1 -> tr("Back tomorrow.", "Rendez-vous demain.")
            else -> {
                val days = daysBetween(now, nextDue)
                tr("Back in $days days.", "Rendez-vous dans $days jours.")
            }
        },
        style = ArcadeType.Title,
        color = Arcade.Text,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    if (stillDue > 0) {
        ArcadeButton(tr("Replay them", "Les rejouer"), viewModel::start, icon = ActionIcon.RESTART, modifier = Modifier.fillMaxWidth())
        QuietButton(tr("Done", "Terminé"), viewModel::close, modifier = Modifier.fillMaxWidth())
    } else {
        ArcadeButton(tr("Done", "Terminé"), viewModel::close, icon = ActionIcon.CHECK, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun EmptyReviews(onPlay: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ChessBoard(
            position = ExamplePosition,
            movableSide = null,
            lastMove = Move.fromUci("c6d4"),
            arrows = listOf(BoardArrow(Squares.parse("f3"), Squares.parse("e5"), Arcade.Red)),
            badges = listOf(BoardBadge(Squares.parse("e5"), MoveMark.BLUNDER)),
            modifier = Modifier.width(220.dp).padding(top = 8.dp),
        )
        Text(
            tr("No mistakes to review", "Aucune erreur à réviser"),
            style = ArcadeType.Title,
            color = Arcade.Text,
            textAlign = TextAlign.Center,
        )
        Text(
            tr("The mistakes from your games will show up here.", "Les erreurs de tes parties apparaîtront ici."),
            style = ArcadeType.Body,
            color = Arcade.Muted,
            textAlign = TextAlign.Center,
        )
        ArcadeButton(tr("Play a game", "Jouer une partie"), onPlay, icon = ActionIcon.CONTINUE, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}
