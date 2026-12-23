package app.notchess.ui.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Move
import app.notchess.core.Squares
import app.notchess.core.course.History
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep
import app.notchess.core.course.PlayGoal
import app.notchess.core.course.PlayOutReason
import app.notchess.core.course.Stage
import app.notchess.core.course.StepPhase
import app.notchess.data.AppServices
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.MoveMark
import app.notchess.ui.art.championEmblem
import app.notchess.ui.art.championWorld
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.SquareTint
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardOption
import app.notchess.ui.components.Chip
import app.notchess.ui.components.Emblem
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.OptionsAction
import app.notchess.ui.components.OptionsSheet
import app.notchess.ui.components.Panel
import app.notchess.ui.history.championLabel
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.localized
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * A lesson (or an authored practice stage), full screen: the board does the talking,
 * one short line per step; Continue or Try again under the board, the tools along the bottom.
 */
@Composable
fun LessonScreen(
    services: AppServices,
    stage: Stage,
    onClose: () -> Unit,
    lesson: Lesson? = services.lessons(stage.id),
    viewModel: LessonViewModel = viewModel { LessonViewModel(services.engines, services.profiles, services.sounds, stage, lesson) },
) {
    LaunchedEffect(stage.id) { viewModel.open(stage, lesson) }
    val ui = viewModel.ui
    if (viewModel.finished) {
        val progress = services.profiles.profile.progress
        val chapter = History.champion(viewModel.stage.id)
        val language = LocalLanguage.current
        StageCleared(
            stage = viewModel.stage,
            stats = listOf(
                when (val mistakes = ui?.mistakes ?: 0) {
                    0 -> tr("No mistakes", "Sans faute")
                    1 -> tr("1 mistake", "1 erreur")
                    else -> tr("$mistakes mistakes", "$mistakes erreurs")
                },
            ),
            next = if (chapter == null) {
                journeyNext(progress.currentStage)
            } else {
                History.next(chapter.id)?.let {
                    UpNext(championLabel(it.number), it.name.get(language), championWorld(it.number)) {
                        Emblem(championWorld(it.number), size = 52.dp) { championEmblem(it.number) }
                    }
                }
            },
            onContinue = onClose,
            headline = if (chapter == null) tr("Stage cleared!", "Étape validée !") else tr("Chapter read!", "Chapitre lu !"),
        )
        return
    }
    var optionsOpen by rememberSaveable { mutableStateOf(false) }
    var promptPx by remember(stage.id) { mutableIntStateOf(0) }
    var panelPx by remember(stage.id) { mutableIntStateOf(0) }
    var roomPx by remember(stage.id) { mutableIntStateOf(0) }
    Box(
        Modifier
            .fillMaxSize(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("lesson")
                .semantics {
                    stateDescription = ui?.let { "${it.phase.name}:${it.index + 1}/${it.count}:${it.stars.size}:${it.lastMove?.uci ?: "-"}" } ?: "EMPTY"
                },
        ) {
            val done = ui?.let { it.index + if (it.phase == StepPhase.DONE) 1 else 0 } ?: 0
            StageTopBar(
                stage = viewModel.stage,
                progress = if (ui == null) 0f else done.toFloat() / ui.count,
                count = ui?.let { "${it.index + 1}/${it.count}" }.orEmpty(),
                onClose = onClose,
            )
            if (ui == null) {
                Column(Modifier.padding(16.dp)) {
                    Panel {
                        Text(
                            tr("This lesson is coming soon.", "Cette leçon arrive bientôt."),
                            style = ArcadeType.Body,
                            color = Arcade.TextSoft,
                        )
                    }
                }
                return@Column
            }
            // The board leaves room for the line above it and the panel below it, as they
            // measure: a long text and its button stay on screen. The room only grows during
            // the lesson, so the board moves at most once, and only on a short screen.
            BoardArea(reserve = maxOf(200.dp, with(LocalDensity.current) { roomPx.toDp() })) { slot ->
                Prompt(
                    ui,
                    Modifier.onSizeChanged {
                        promptPx = it.height
                        roomPx = maxOf(roomPx, promptPx + panelPx)
                    },
                )
                Box(Modifier.size(slot.size)) {
                    ChessBoard(
                        position = ui.position,
                        orientation = ui.orientation,
                        lastMove = ui.lastMove,
                        arrows = arrows(ui),
                        badges = badges(ui),
                        tints = tints(ui, viewModel.hintSquare),
                        movableSide = ui.movableSide,
                        cornerRadius = slot.corner,
                        onMove = viewModel::play,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (ui.stars.isNotEmpty()) StarsOverlay(ui.stars, ui.orientation, Modifier.fillMaxSize())
                }
                Column(
                    Modifier
                        .onSizeChanged {
                            panelPx = it.height
                            roomPx = maxOf(roomPx, promptPx + panelPx)
                        }
                        .fillMaxWidth()
                        .heightIn(min = 150.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BottomPanel(ui, viewModel)
                }
            }
            LessonActions(ui, viewModel, onOptions = { optionsOpen = true })
        }
        if (optionsOpen && ui != null) {
            OptionsSheet(
                listOf(
                    BoardOption(
                        tr("Give up", "Abandonner"),
                        ActionIcon.RESIGN,
                        viewModel::resign,
                        enabled = ui.step is LessonStep.PlayOut && ui.phase == StepPhase.PLAY,
                        danger = true,
                    ),
                ),
                onDismiss = { optionsOpen = false },
            )
        }
    }
}

/** The step's line, above the board. */
@Composable
private fun Prompt(ui: LessonUi, modifier: Modifier = Modifier) {
    val step = ui.step
    val text = when (step) {
        is LessonStep.Show -> null
        is LessonStep.FindMove -> step.prompt.localized()
        is LessonStep.Collect -> step.prompt.localized()
        is LessonStep.PlayOut -> step.prompt.localized()
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text ?: tr("Look", "Regarde"),
            style = ArcadeType.TitleSmall,
            color = Arcade.Text,
            modifier = Modifier.weight(1f),
        )
        when (step) {
            is LessonStep.Collect -> Chip(
                if (ui.movesLeft == 1) tr("1 move", "1 coup") else tr("${ui.movesLeft} moves", "${ui.movesLeft} coups"),
                color = Arcade.Surface2,
                contentColor = Arcade.Text,
                dot = Arcade.Yellow,
            )
            is LessonStep.PlayOut -> if (step.goal != PlayGoal.DRAW || ui.movesLeft < step.maxMoves) {
                Chip(
                    if (ui.movesLeft == 1) tr("1 move", "1 coup") else tr("${ui.movesLeft} moves", "${ui.movesLeft} coups"),
                    color = Arcade.Surface2,
                    contentColor = Arcade.Text,
                    dot = Arcade.Coral,
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun BottomPanel(ui: LessonUi, viewModel: LessonViewModel) {
    val step = ui.step
    val notation = LocalLanguage.current.notation
    if (viewModel.engineStatus == EngineStatus.STARTING && (step is LessonStep.PlayOut || ui.phase == StepPhase.CHECKING)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            LoadingEmblem(tr("Getting ready…", "Préparation…"), size = 64.dp)
        }
        return
    }
    if (viewModel.engineStatus == EngineStatus.ERROR && (step is LessonStep.PlayOut || ui.phase == StepPhase.CHECKING)) {
        Panel {
            Text(
                tr("Stockfish stopped. Try again to go on.", "Stockfish s'est arrêté. Réessaie pour continuer."),
                style = ArcadeType.Body,
                color = Arcade.TextSoft,
            )
        }
        ArcadeButton(tr("Try again", "Réessayer"), onClick = viewModel::retryEngine, icon = ActionIcon.RESTART, modifier = Modifier.fillMaxWidth())
        return
    }
    val continueLabel = if (ui.isLastStep) tr("Finish", "Terminer") else tr("Continue", "Continuer")
    when (ui.phase) {
        StepPhase.WATCH -> {
            val show = step as LessonStep.Show
            Panel {
                Text(show.text.localized(), style = ArcadeType.Body, color = Arcade.Text)
            }
            ArcadeButton(continueLabel, onClick = viewModel::next, icon = ActionIcon.CONTINUE, modifier = Modifier.fillMaxWidth())
        }
        StepPhase.PLAY -> when (step) {
            is LessonStep.FindMove -> {
                val hint = step.hint
                if (viewModel.hintSquare != null && hint != null) {
                    Text(hint.localized(), style = ArcadeType.Body, color = Arcade.YellowInk)
                }
                if (ui.found > 0) {
                    Text(tr("Good. Keep going.", "Bien. Continue."), style = ArcadeType.Body, color = Arcade.GreenInk)
                }
            }
            is LessonStep.Collect -> {
                if (viewModel.notice == LessonNotice.NO_CHECKS) {
                    Text(tr("No checks here: the king stays in peace.", "Pas d'échec ici : le roi reste tranquille."), style = ArcadeType.Body, color = Arcade.OrangeInk)
                } else {
                    val left = ui.stars.size
                    Text(
                        if (left == 1) tr("1 star left.", "Encore 1 étoile.") else tr("$left stars left.", "Encore $left étoiles."),
                        style = ArcadeType.Body,
                        color = Arcade.TextSoft,
                    )
                }
            }
            is LessonStep.PlayOut -> {
                Text(goalText(step), style = ArcadeType.Body, color = Arcade.TextSoft)
            }
            is LessonStep.Show -> Unit
        }
        StepPhase.ENGINE -> {
            Text(tr("Stockfish thinks…", "Stockfish réfléchit…"), style = ArcadeType.Body, color = Arcade.CobaltInk)
        }
        StepPhase.CHECKING -> {
            Text(tr("Let's see that move…", "Voyons ce coup…"), style = ArcadeType.Body, color = Arcade.Muted)
        }
        StepPhase.OFF_BOOK -> {
            val expected = ui.repertoireMove
            val san = expected?.let { ui.position.toSan(it, notation) }.orEmpty()
            Panel {
                Text(tr("Good move, but your repertoire plays $san.", "Bon coup, mais ton répertoire joue $san."), style = ArcadeType.Body, color = Arcade.Text)
            }
        }
        StepPhase.WRONG -> {
            val hint = (step as? LessonStep.FindMove)?.hint
            Panel {
                Text(tr("Not that one", "Pas ce coup-là"), style = ArcadeType.TitleSmall, color = Arcade.RedInk)
                Text(
                    hint?.localized() ?: tr("Look at what your opponent can reply.", "Regarde ce que l'adversaire peut répondre."),
                    style = ArcadeType.Body,
                    color = Arcade.TextSoft,
                )
            }
            ArcadeButton(tr("Try again", "Réessayer"), onClick = viewModel::retry, icon = ActionIcon.UNDO, modifier = Modifier.fillMaxWidth())
        }
        StepPhase.FAILED -> {
            Panel {
                Text(failureText(ui), style = ArcadeType.Body, color = Arcade.Text)
            }
            ArcadeButton(tr("Try again", "Réessayer"), onClick = viewModel::retry, icon = ActionIcon.RESTART, modifier = Modifier.fillMaxWidth())
        }
        StepPhase.DONE -> {
            Panel {
                Text(successTitle(ui), style = ArcadeType.TitleSmall, color = Arcade.GreenInk)
                if (step is LessonStep.FindMove) Text(step.explanation.localized(), style = ArcadeType.Body, color = Arcade.Text)
            }
            ArcadeButton(continueLabel, onClick = viewModel::next, icon = ActionIcon.CONTINUE, modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * The step's tools, along the bottom: the hint and, after two wrong tries, the solution; the
 * options give up a game against Stockfish. The bar is always there, so the board never moves.
 */
@Composable
private fun LessonActions(ui: LessonUi, viewModel: LessonViewModel, onOptions: () -> Unit) {
    BoardActionBar {
        val step = ui.step
        OptionsAction(onClick = onOptions, enabled = step is LessonStep.PlayOut && ui.phase == StepPhase.PLAY)
        val finding = step is LessonStep.FindMove
        BoardAction(
            tr("Hint", "Indice"),
            ActionIcon.HINT,
            viewModel::hint,
            enabled = finding && ui.phase == StepPhase.PLAY,
            lit = viewModel.hintSquare != null,
        )
        BoardAction(
            tr("Solution", "Solution"),
            ActionIcon.SOLUTION,
            viewModel::showSolution,
            enabled = finding && ui.phase == StepPhase.WRONG && ui.stepMistakes >= 2,
        )
    }
}

@Composable
private fun goalText(step: LessonStep.PlayOut): String = when (step.goal) {
    PlayGoal.MATE -> tr("Checkmate Stockfish.", "Mate Stockfish.")
    PlayGoal.PROMOTE -> tr("Promote a pawn and keep it.", "Promeus un pion et garde-le.")
    PlayGoal.DRAW -> tr("Hold for ${step.maxMoves} moves without losing.", "Tiens ${step.maxMoves} coups sans perdre.")
}

@Composable
private fun successTitle(ui: LessonUi): String = when (ui.step) {
    is LessonStep.Collect -> tr("All the stars!", "Toutes les étoiles !")
    is LessonStep.PlayOut -> when (ui.outcome) {
        PlayOutReason.PROMOTED -> tr("Promoted!", "Promu !")
        PlayOutReason.HELD -> tr("Held!", "Tenu !")
        else -> tr("Checkmate!", "Échec et mat !")
    }
    else -> if (ui.stepMistakes == 0) tr("Right!", "Bien vu !") else tr("That's it", "C'est ça")
}

@Composable
private fun failureText(ui: LessonUi): String = when (ui.outcome) {
    PlayOutReason.MATED -> tr("Checkmated. Try again.", "Mat. On recommence.")
    PlayOutReason.DRAWN -> tr("A draw: you needed to win.", "Nulle : il fallait gagner.")
    PlayOutReason.OUT_OF_MOVES -> tr("Out of moves.", "Plus de coups.")
    PlayOutReason.PIECE_LOST -> tr("Your new piece was taken.", "Ta nouvelle pièce a été prise.")
    PlayOutReason.NO_PAWNS -> tr("No pawn left to promote.", "Plus de pion à promouvoir.")
    PlayOutReason.OPPONENT_PROMOTED -> tr("Stockfish promoted: too late.", "Stockfish a promu : trop tard.")
    PlayOutReason.RESIGNED -> tr("You gave up. Another go?", "Tu as abandonné. On remet ça ?")
    else -> if (ui.step is LessonStep.Collect) {
        tr("Out of moves: some stars are left.", "Plus de coups : il reste des étoiles.")
    } else {
        tr("Not this time.", "Pas cette fois.")
    }
}

private fun arrows(ui: LessonUi): List<BoardArrow> {
    val arrows = mutableListOf<BoardArrow>()
    val step = ui.step
    if (step is LessonStep.Show) {
        step.arrows.forEach { arrows += BoardArrow(Squares.parse(it.substring(0, 2)), Squares.parse(it.substring(2, 4)), Arcade.Blue) }
    }
    if (ui.phase == StepPhase.WRONG || ui.phase == StepPhase.CHECKING) {
        ui.rejectedMove?.let { arrows += BoardArrow(it.from, it.to, if (ui.phase == StepPhase.WRONG) Arcade.Red else Arcade.Muted) }
    }
    if (ui.phase == StepPhase.OFF_BOOK) {
        ui.rejectedMove?.let { arrows += BoardArrow(it.from, it.to, Arcade.Muted) }
        ui.repertoireMove?.let { arrows += BoardArrow(it.from, it.to, Arcade.Blue) }
    }
    return arrows
}

private fun badges(ui: LessonUi): List<BoardBadge> {
    val last: Move? = ui.lastMove
    return when {
        ui.phase == StepPhase.WRONG && ui.rejectedMove != null -> listOf(BoardBadge(ui.rejectedMove.to, MoveMark.WRONG))
        ui.phase == StepPhase.DONE && last != null && ui.step !is LessonStep.Show -> listOf(BoardBadge(last.to, MoveMark.RIGHT))
        else -> emptyList()
    }
}

private fun tints(ui: LessonUi, hint: Int?): List<SquareTint> {
    val tints = mutableListOf<SquareTint>()
    val step = ui.step
    if (step is LessonStep.Show) step.highlights.forEach { tints += SquareTint(Squares.parse(it), Arcade.Yellow, 0.5f) }
    if (hint != null) tints += SquareTint(hint, Arcade.Yellow, 0.55f)
    return tints
}
