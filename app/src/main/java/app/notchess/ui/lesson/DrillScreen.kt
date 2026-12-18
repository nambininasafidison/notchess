package app.notchess.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Side
import app.notchess.core.course.DrillRule
import app.notchess.core.course.Stage
import app.notchess.data.AppServices
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.SquareTint
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.Chip
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.Panel
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** A practice or review stage: its positions one after the other, like the Tactics tab. */
@Composable
fun DrillScreen(
    services: AppServices,
    stage: Stage,
    onClose: () -> Unit,
    viewModel: DrillViewModel = viewModel {
        DrillViewModel(services.puzzles, services.profiles, services.activity, services.sounds, stage)
    },
) {
    LaunchedEffect(stage.id) { viewModel.open(stage) }
    val score = viewModel.score
    if (viewModel.state == DrillStage.FAILED) {
        TestFailed(viewModel.stage, score.clean, score.passMark, score.played, onRetry = viewModel::restart, onClose = onClose)
        return
    }
    if (viewModel.state == DrillStage.CLEARED) {
        val language = LocalLanguage.current
        StageCleared(
            stage = viewModel.stage,
            stats = buildList {
                add(tr("${score.solved} solved", "${score.solved} résolues"))
                if (score.solved > 0) {
                    add(if (score.clean == score.solved) tr("All first try", "Tout du premier coup") else tr("${score.clean} first try", "${score.clean} du premier coup"))
                }
            }.takeIf { score.solved > 0 } ?: listOf(language.pick("Skipped", "Passée")),
            next = journeyNext(services.profiles.profile.progress.currentStage),
            onContinue = onClose,
        )
        return
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .testTag("drill")
                .semantics {
                    val id = when (val item = viewModel.item) {
                        is DrillItem.FromPack -> item.puzzle.id
                        is DrillItem.FromMistake -> "mistake"
                        null -> "-"
                    }
                    stateDescription = "${viewModel.state.name}:$id:${score.counted}/${score.goal}"
                },
        ) {
            StageTopBar(
                stage = viewModel.stage,
                progress = score.counted.toFloat() / score.goal,
                count = "${score.counted}/${score.goal}",
                onClose = onClose,
            ) {
                val change = viewModel.ratingChange
                if (score.rule == DrillRule.TEST) {
                    // First-try answers so far, against the test's mark.
                    Chip(
                        "${score.clean}/${score.passMark}",
                        color = Arcade.Surface2,
                        contentColor = if (score.clean >= score.passMark) Arcade.GreenLight else Arcade.Text,
                        dot = Arcade.GreenLight,
                    )
                } else if (viewModel.item is DrillItem.FromPack) {
                    Chip(
                        buildString {
                            append(formatNumber(services.puzzles.rating.elo))
                            if (change != null && change.delta != 0) append(if (change.delta > 0) " +${change.delta}" else " −${-change.delta}")
                        },
                        color = Arcade.Surface2,
                        contentColor = when {
                            change == null || change.delta == 0 -> Arcade.Text
                            change.delta > 0 -> Arcade.GreenLight
                            else -> Arcade.RedLight
                        },
                        dot = Arcade.Yellow,
                    )
                }
            }
            when {
                viewModel.state == DrillStage.UNAVAILABLE -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Panel {
                        Text(
                            tr("Puzzles aren't available right now.", "Les puzzles ne sont pas disponibles pour le moment."),
                            style = ArcadeType.Body,
                            color = Arcade.TextSoft,
                        )
                    }
                    ArcadeButton(tr("Skip this stage", "Passer cette étape"), onClick = viewModel::skip, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
                }
                viewModel.item == null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    LoadingEmblem(tr("Loading puzzles…", "Chargement des puzzles…"))
                }
                else -> {
                    val state = viewModel.state
                    // The prompt and the main button keep their room: the board never jumps.
                    BoardArea(reserve = 150.dp) { slot ->
                        Prompt(viewModel)
                        val side = viewModel.playerSide
                        ChessBoard(
                            position = viewModel.position,
                            orientation = side,
                            lastMove = viewModel.lastMove,
                            arrows = viewModel.wrongMove?.let { listOf(BoardArrow(it.from, it.to, Arcade.Red)) }.orEmpty(),
                            badges = badges(viewModel),
                            tints = viewModel.hintSquare?.let { listOf(SquareTint(it, Arcade.Yellow, 0.55f)) }.orEmpty(),
                            movableSide = if (state == DrillStage.SOLVING || state == DrillStage.WRONG) side else null,
                            cornerRadius = slot.corner,
                            onMove = viewModel::play,
                            modifier = Modifier.size(slot.size),
                        )
                        MainButton(viewModel)
                    }
                    BoardActionBar {
                        BoardAction(
                            tr("Hint", "Indice"),
                            AppIcons.Bulb,
                            viewModel::hint,
                            // A test is taken without help.
                            enabled = state == DrillStage.SOLVING && viewModel.score.rule != DrillRule.TEST,
                            highlight = if (viewModel.hintSquare != null) Arcade.Yellow else null,
                        )
                        BoardAction(
                            tr("Solution", "Solution"),
                            AppIcons.Eye,
                            viewModel::showSolution,
                            enabled = state == DrillStage.SOLVING || state == DrillStage.WRONG,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Prompt(viewModel: DrillViewModel) {
    val toPlay = if (viewModel.playerSide == Side.BLACK) tr("Black to play", "Aux Noirs de jouer") else tr("White to play", "Aux Blancs de jouer")
    val item = viewModel.item
    val (text, color) = when (viewModel.state) {
        DrillStage.REPLYING ->
            if (viewModel.found == 0) tr("Your opponent plays…", "L'adversaire joue…") to Arcade.Muted
            else tr("Good! Your opponent replies…", "Bien vu ! L'adversaire répond…") to Arcade.GreenLight
        DrillStage.SOLVING -> (if (viewModel.found == 0) toPlay else tr("Good, find the next move", "Bien vu, trouve la suite")) to Arcade.Text
        DrillStage.WRONG -> tr("Not that one", "Pas ce coup-là") to Arcade.RedLight
        DrillStage.SOLVED -> when {
            viewModel.solutionShown -> tr("Here's the solution", "Voilà la solution") to Arcade.Text
            item?.drill?.failed == true -> tr("Found it", "Trouvé") to Arcade.Text
            else -> tr("Solved!", "Résolu !") to Arcade.GreenLight
        }
        else -> tr("Next position…", "Position suivante…") to Arcade.Muted
    }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (item is DrillItem.FromMistake) {
            val played = item.played?.let { move -> runCatching { item.drill.position.toSan(move, LocalLanguage.current.notation) }.getOrNull() }
            Text(
                if (played != null) tr("From your games: you played $played here", "Tiré de tes parties : tu as joué $played ici") else tr("From your games", "Tiré de tes parties"),
                style = ArcadeType.Label,
                color = Arcade.CoralLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(text, style = ArcadeType.Title, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            when {
                viewModel.state != DrillStage.WRONG -> ""
                viewModel.score.rule == DrillRule.SOLVED -> tr("Look at what your opponent can reply.", "Regarde ce que l'adversaire peut répondre.")
                else -> tr("Only first tries count. Find it anyway.", "Seuls les premiers essais comptent. Trouve-le quand même.")
            },
            style = ArcadeType.BodySmall,
            color = Arcade.Muted,
            maxLines = 2,
        )
    }
}

private fun badges(viewModel: DrillViewModel): List<BoardBadge> {
    val last = viewModel.lastMove
    val wrong = viewModel.wrongMove
    return when {
        viewModel.state == DrillStage.SOLVED && last != null && !viewModel.solutionShown -> listOf(BoardBadge(last.to, "✓", Arcade.Green))
        viewModel.state == DrillStage.WRONG && wrong != null -> listOf(BoardBadge(wrong.to, "✗", Arcade.Red))
        else -> emptyList()
    }
}

/** The way on, under the board; its room is kept the rest of the time, so the board doesn't move. */
@Composable
private fun MainButton(viewModel: DrillViewModel) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        when (viewModel.state) {
            DrillStage.SOLVED -> ArcadeButton(
                if (viewModel.score.isComplete) tr("Finish", "Terminer") else tr("Next", "Suivante"),
                onClick = viewModel::next,
                icon = AppIcons.ArrowRight,
                modifier = Modifier.fillMaxWidth(),
            )
            DrillStage.WRONG ->
                ArcadeButton(tr("Try again", "Réessayer"), onClick = viewModel::retry, icon = AppIcons.Undo, modifier = Modifier.fillMaxWidth())
            else -> Unit
        }
    }
}
