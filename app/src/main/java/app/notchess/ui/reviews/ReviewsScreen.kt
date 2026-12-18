package app.notchess.ui.reviews

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Move
import app.notchess.core.Notation
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares
import app.notchess.core.review.ReviewStatus
import app.notchess.data.ProfileRepository
import app.notchess.data.SoundPlayer
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.PlayerProfile
import app.notchess.ui.StoredReview
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.Panel
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.game.QualityStyle
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.report.backText
import app.notchess.ui.report.daysBetween
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Example shown while there are no mistakes: the Blackburne Shilling trap. */
private val ExamplePosition = Position.fromFen("r1bqkbnr/pppp1ppp/8/4p3/2BnP3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")

/**
 * "Reviews" tab: the player's mistakes come back until they are learned. "Review now"
 * drills the due positions; the list shows what is due, coming back and learned.
 */
@Composable
fun ReviewsScreen(
    profiles: ProfileRepository,
    sounds: SoundPlayer = SoundPlayer.SILENT,
    onPlay: () -> Unit,
    /** Opens the drill started from the list ([ReviewDrillScreen]). */
    onOpenDrill: () -> Unit = {},
    viewModel: ReviewDrillViewModel = viewModel { ReviewDrillViewModel(profiles, sounds) },
) {
    val profile = profiles.profile
    // The time of the list, read again whenever the reviews change.
    val now = remember(profile.reviews, viewModel.stage) { profiles.now() }
    val due = profile.reviewsDueAt(now)
    Box(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding()
            .testTag("reviews")
            .semantics { stateDescription = "${viewModel.stage.name}:${viewModel.number}/${viewModel.total}:due=$due" },
    ) {
        if (profile.reviews.isEmpty()) {
            EmptyReviews(onPlay)
        } else {
            ReviewList(
                profile,
                now,
                onStart = {
                    viewModel.start()
                    onOpenDrill()
                },
            )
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
            .background(Arcade.Background)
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

@Composable
private fun ReviewList(profile: PlayerProfile, now: Long, onStart: () -> Unit) {
    val sorted = remember(profile.reviews, now) {
        profile.reviews.sortedWith(
            compareBy<StoredReview>({ it.status(now).ordinal }, { if (it.isLearned) -(it.schedule.lastReviewedAt ?: it.createdAt) else it.schedule.dueAt }),
        )
    }
    val due = sorted.count { it.status(now) == ReviewStatus.DUE }
    val coming = sorted.count { it.status(now) == ReviewStatus.UPCOMING }
    val learned = sorted.count { it.isLearned }
    LazyColumn(
        Modifier.fillMaxSize().testTag("review-list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(tr("Reviews", "Révisions"), style = ArcadeType.Headline, color = Arcade.Text, modifier = Modifier.padding(horizontal = 4.dp))
        }
        item {
            if (due > 0) {
                DuePanel(due, onStart)
            } else {
                CaughtUpPanel(sorted.filter { !it.isLearned }.minOfOrNull { it.schedule.dueAt }, now)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CountTile(due, tr("due", "à revoir"), if (due > 0) Arcade.CoralLight else Arcade.Text, Modifier.weight(1f))
                CountTile(coming, tr("coming back", "à venir"), Arcade.CobaltLight, Modifier.weight(1f))
                CountTile(learned, tr("learned", "maîtrisées"), Arcade.GreenLight, Modifier.weight(1f))
            }
        }
        items(sorted, key = { it.key }) { review -> ReviewCard(review, now) }
    }
}

@Composable
private fun DuePanel(due: Int, onStart: () -> Unit) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(formatNumber(due), style = ArcadeType.Display, color = Arcade.CoralLight)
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
        ArcadeButton(tr("Review now", "Réviser maintenant"), onStart, icon = AppIcons.Play, modifier = Modifier.fillMaxWidth())
    }
}

/** Nothing due: when the next one comes back. */
@Composable
private fun CaughtUpPanel(nextDue: Long?, now: Long) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Arcade.Green),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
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
private fun ReviewCard(review: StoredReview, now: Long) {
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
    Panel {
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
                badges = listOfNotNull(review.played?.let { BoardBadge(it.to, review.quality.symbol, style.color, style.ink) }),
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
                            withStyle(SpanStyle(color = Arcade.GreenLight, fontWeight = FontWeight.Bold)) { append(best) }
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
        ReviewStatus.DUE -> tr("Due today", "À revoir aujourd'hui") to Arcade.CoralLight
        ReviewStatus.UPCOMING -> backText(review.schedule.dueAt, now) to Arcade.CobaltLight
        ReviewStatus.LEARNED -> tr("Learned", "Maîtrisée") to Arcade.GreenLight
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
    val notation = LocalLanguage.current.notation
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(AppIcons.Close, tr("Stop the review", "Arrêter la révision"), viewModel::close)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row {
                    Text(tr("Review", "Révision"), style = ArcadeType.Label, color = Arcade.CobaltLight, modifier = Modifier.weight(1f))
                    Text("${viewModel.number} / ${viewModel.total}", style = ArcadeType.Label, color = Arcade.Muted)
                }
                val answered = if (stage == DrillStage.ASKING) viewModel.number - 1 else viewModel.number
                ProgressBar(answered.toFloat() / viewModel.total.coerceAtLeast(1), color = Arcade.Coral)
            }
        }
        BoardArea(reserve = 150.dp) { slot ->
            DrillPrompt(viewModel, review, position, notation)
            val best = review.best
            val answer = viewModel.answer
            val right = stage == DrillStage.RIGHT && answer != null
            ChessBoard(
                position = if (right) position.play(answer!!) else position,
                orientation = side,
                lastMove = if (right) answer else null,
                arrows = if (stage == DrillStage.WRONG) {
                    listOfNotNull(answer?.let { BoardArrow(it.from, it.to, Arcade.Red) }, BoardArrow(best.from, best.to, Arcade.Green))
                } else {
                    emptyList()
                },
                badges = when {
                    right -> listOf(BoardBadge(answer!!.to, "✓", Arcade.Green))
                    stage == DrillStage.WRONG && answer != null -> listOf(BoardBadge(answer.to, "✗", Arcade.Red))
                    else -> emptyList()
                },
                movableSide = if (stage == DrillStage.ASKING) side else null,
                cornerRadius = slot.corner,
                onMove = viewModel::play,
                modifier = Modifier.size(slot.size),
            )
            // The room of the button is kept while the player looks for the move: the board stays put.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (stage == DrillStage.RIGHT || stage == DrillStage.WRONG) {
                    val last = viewModel.number >= viewModel.total
                    val nextLabel = if (last) tr("See the results", "Voir le bilan") else tr("Next", "Suivant")
                    ArcadeButton(nextLabel, viewModel::next, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        BoardActionBar {
            BoardAction(tr("Solution", "Solution"), AppIcons.Eye, viewModel::reveal, enabled = stage == DrillStage.ASKING)
        }
    }
}

/** What to do, then how it went: the move found, or the one that had to be played. */
@Composable
private fun DrillPrompt(viewModel: ReviewDrillViewModel, review: StoredReview, position: Position, notation: Notation) {
    val stage = viewModel.stage
    val (title, color) = when (stage) {
        DrillStage.RIGHT -> tr("Right!", "Bien vu !") to Arcade.GreenLight
        DrillStage.WRONG -> tr("Not this time", "Pas cette fois") to Arcade.RedLight
        else -> tr("Find the best move", "Trouve le meilleur coup") to Arcade.Text
    }
    val detail = when (stage) {
        DrillStage.RIGHT -> {
            val san = remember(review, notation) { sanOrUci(position, viewModel.answer ?: review.best, notation) }
            buildAnnotatedString {
                withStyle(SpanStyle(color = Arcade.GreenLight, fontWeight = FontWeight.Bold)) { append(san) }
                append(tr(": that's the move.", " : c'est le coup."))
            }
        }
        DrillStage.WRONG -> {
            val san = remember(review, notation) { sanOrUci(position, review.best, notation) }
            buildAnnotatedString {
                append(tr("The move was ", "Il fallait "))
                withStyle(SpanStyle(color = Arcade.GreenLight, fontWeight = FontWeight.Bold)) { append(san) }
                append(".")
            }
        }
        else -> AnnotatedString(
            if (position.sideToMove == Side.WHITE) tr("White to play", "Aux Blancs de jouer") else tr("Black to play", "Aux Noirs de jouer"),
        )
    }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = ArcadeType.Title, color = color, maxLines = 1)
        Text(detail, style = ArcadeType.Body, color = Arcade.TextSoft, maxLines = 1)
    }
}

/** End of the drill: how it went, and when the next one is. */
@Composable
private fun DrillEnd(viewModel: ReviewDrillViewModel, profile: PlayerProfile, now: Long) {
    val stillDue = profile.reviewsDueAt(now)
    val nextDue = profile.reviews.filter { !it.isLearned && !it.schedule.isDue(now) }.minOfOrNull { it.schedule.dueAt }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp)) {
        Text(tr("Review done", "Révision terminée"), style = ArcadeType.Headline, color = Arcade.Text, modifier = Modifier.fillMaxWidth())
        // The results sit in the middle of the room left, and scroll on a short screen.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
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
    val all = viewModel.firstTry == viewModel.positions
    Box(
        Modifier
            .size(112.dp)
            .clip(CircleShape)
            .background(if (all) Arcade.Green else Arcade.Surface2),
        contentAlignment = Alignment.Center,
    ) {
        Text("${viewModel.firstTry}/${viewModel.positions}", style = ArcadeType.Display, color = if (all) Color.White else Arcade.Text)
    }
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
            color = Arcade.GreenLight,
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
        ArcadeButton(tr("Replay them", "Les rejouer"), viewModel::start, icon = AppIcons.Restart, modifier = Modifier.fillMaxWidth())
        QuietButton(tr("Done", "Terminé"), viewModel::close, modifier = Modifier.fillMaxWidth())
    } else {
        ArcadeButton(tr("Done", "Terminé"), viewModel::close, icon = AppIcons.Check, modifier = Modifier.fillMaxWidth())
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
        Text(tr("Reviews", "Révisions"), style = ArcadeType.Headline, color = Arcade.Text, modifier = Modifier.fillMaxWidth())
        ChessBoard(
            position = ExamplePosition,
            movableSide = null,
            lastMove = Move.fromUci("c6d4"),
            arrows = listOf(BoardArrow(Squares.parse("f3"), Squares.parse("e5"), Arcade.Red)),
            badges = listOf(BoardBadge(Squares.parse("e5"), "??", Arcade.Red)),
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
        ArcadeButton(tr("Play a game", "Jouer une partie"), onPlay, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}
