package app.notchess.ui.repertoire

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
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.notchess.core.Move
import app.notchess.core.Notation
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.audio.Sound
import app.notchess.core.repertoire.RepertoireBuilder
import app.notchess.core.repertoire.RepertoireCard
import app.notchess.core.repertoire.RepertoireLine
import app.notchess.core.repertoire.RepertoireTraining
import app.notchess.core.review.GameRecord
import app.notchess.data.RepertoireRepository
import app.notchess.data.SoundPlayer
import app.notchess.ui.PlatformBackHandler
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
import app.notchess.ui.components.confetti
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.reviews.PageSwitch
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import kotlinx.coroutines.delay

/** "1.e4 e5 2.Nf3 Nc6": a line from the start, with its move numbers. */
fun lineText(moves: List<Move>, notation: Notation, start: Position = Position.START): String {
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

/**
 * The opening repertoire, beside the mistakes in the Reviews tab: what the player plays
 * with White and with Black, its training (spaced repetition) and lines drawn from their
 * games.
 */
@Composable
fun OpeningsPage(
    repertoire: RepertoireRepository,
    games: List<GameRecord>,
    /** Opens the analysis board to build a line for this side, from these moves. */
    onEdit: (Side, List<Move>) -> Unit,
    /** Starts the training: one side or both, every line or the due ones. */
    onTrain: (Side?, Boolean) -> Unit,
) {
    val language = LocalLanguage.current
    var side by rememberSaveable { mutableStateOf(Side.WHITE) }
    var suggesting by rememberSaveable { mutableStateOf(false) }
    val rep = repertoire.repertoire
    val schedules = repertoire.schedules
    val now = remember(rep, schedules) { repertoire.now() }
    val due = remember(rep, schedules, now) { RepertoireTraining.dueCards(rep, schedules, now) }
    val lines = rep.of(side)
    val suggestions = remember(games, rep, side, suggesting) {
        if (suggesting) RepertoireBuilder.fromGames(games, side, now, rep) else emptyList()
    }
    LazyColumn(
        Modifier.fillMaxSize().testTag("openings").semantics { stateDescription = "lines=${rep.lines.size}:due=$due" },
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Panel {
                if (rep.isEmpty) {
                    Text(tr("Your opening repertoire", "Ton répertoire d'ouvertures"), style = ArcadeType.TitleSmall, color = Arcade.Text)
                    Text(
                        tr(
                            "Save the moves you play with White and with Black; Notchess has you replay them until you know them by heart.",
                            "Enregistre les coups que tu joues avec les Blancs et avec les Noirs ; Notchess te les fait rejouer jusqu'à les connaître par cœur.",
                        ),
                        style = ArcadeType.BodySmall,
                        color = Arcade.Muted,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(formatNumber(due), style = ArcadeType.Display, color = if (due > 0) Arcade.CoralLight else Arcade.GreenLight)
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (due == 1) tr("move to review", "coup à réviser") else tr("moves to review", "coups à réviser"),
                                style = ArcadeType.TitleSmall,
                                color = Arcade.Text,
                            )
                            Text(
                                if (rep.lines.size == 1) {
                                    tr("1 line in your repertoire", "1 ligne dans ton répertoire")
                                } else {
                                    tr("${rep.lines.size} lines in your repertoire", "${rep.lines.size} lignes dans ton répertoire")
                                },
                                style = ArcadeType.BodySmall,
                                color = Arcade.Muted,
                            )
                        }
                    }
                    if (due > 0) {
                        ArcadeButton(tr("Train", "S'entraîner"), { onTrain(null, false) }, icon = AppIcons.Play, modifier = Modifier.fillMaxWidth())
                    } else {
                        QuietButton(tr("Train anyway", "S'entraîner quand même"), { onTrain(null, true) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        item {
            PageSwitch(listOf(tr("White", "Blancs"), tr("Black", "Noirs")), side.ordinal, onSelect = {
                side = Side.entries[it]
                suggesting = false
            })
        }
        items(lines, key = { "${it.side}:${it.moves.joinToString { m -> m.uci }}" }) { line ->
            LineCard(line, language.notation, onOpen = { onEdit(side, line.moves) }, onRemove = { repertoire.remove(line) })
        }
        if (lines.isEmpty()) {
            item {
                Text(
                    if (side == Side.WHITE) tr("No line with White yet.", "Aucune ligne avec les Blancs pour l'instant.") else tr("No line with Black yet.", "Aucune ligne avec les Noirs pour l'instant."),
                    style = ArcadeType.BodySmall,
                    color = Arcade.Muted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ArcadeButton(
                    tr("New line", "Nouvelle ligne"),
                    { onEdit(side, emptyList()) },
                    icon = AppIcons.Board,
                    color = Arcade.Cobalt,
                    shadow = Arcade.CobaltShadow,
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                )
                QuietButton(tr("From my games", "Depuis mes parties"), { suggesting = !suggesting }, modifier = Modifier.fillMaxWidth())
            }
        }
        if (suggesting) {
            if (suggestions.isEmpty()) {
                item {
                    Text(
                        tr(
                            "No habit found yet: play a few more games with this colour.",
                            "Pas encore d'habitude trouvée : joue quelques parties de plus avec cette couleur.",
                        ),
                        style = ArcadeType.BodySmall,
                        color = Arcade.Muted,
                        modifier = Modifier.padding(horizontal = 4.dp).testTag("no-suggestion"),
                    )
                }
            } else {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("What you play most", "Ce que tu joues le plus"), style = ArcadeType.Label, color = Arcade.Muted, modifier = Modifier.weight(1f).padding(start = 4.dp))
                        Text(
                            tr("Add all", "Tout ajouter"),
                            style = ArcadeType.Label,
                            color = Arcade.CobaltLight,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { suggestions.forEach { repertoire.add(it.side, it.moves) } }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                items(suggestions, key = { "s:" + it.moves.joinToString { m -> m.uci } }) { line ->
                    SuggestedLine(line, language.notation, onAdd = { repertoire.add(line.side, line.moves) })
                }
            }
        }
    }
}

@Composable
private fun LineCard(line: RepertoireLine, notation: Notation, onOpen: () -> Unit, onRemove: () -> Unit) {
    val opening = remember(line) { line.opening() }
    val text = remember(line, notation) { lineText(line.moves, notation) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Arcade.Surface)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
            .testTag("repertoire-line"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(opening?.name ?: tr("Your line", "Ta ligne"), style = ArcadeType.Strong, color = Arcade.Text)
            Text(text, style = ArcadeType.BodySmall, color = Arcade.TextSoft)
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(AppIcons.Close, contentDescription = tr("Remove the line", "Retirer la ligne"), tint = Arcade.Muted, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SuggestedLine(line: RepertoireLine, notation: Notation, onAdd: () -> Unit) {
    val opening = remember(line) { line.opening() }
    val text = remember(line, notation) { lineText(line.moves, notation) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Arcade.Surface2)
            .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 8.dp)
            .testTag("suggested-line"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(opening?.name ?: tr("Your line", "Ta ligne"), style = ArcadeType.Strong, color = Arcade.Text)
            Text(text, style = ArcadeType.BodySmall, color = Arcade.TextSoft)
        }
        Text(
            tr("Add", "Ajouter"),
            style = ArcadeType.Label,
            color = Arcade.CobaltLight,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onAdd)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

/** Where the player is in the training of a line. */
enum class TrainingStage {
    /** The opponent's prepared move is coming. */
    OPPONENT,

    /** The player has to play their move. */
    ASKING,

    /** Wrong move: the repertoire's move is shown. */
    WRONG,

    /** The line was played to its end. */
    LINE_DONE,

    /** Every line of the session is done. */
    DONE,
}

/**
 * A training session over repertoire lines: the app plays the opponent's prepared moves,
 * the player has to find theirs. A new move is shown first (an arrow), then asked. Each
 * answer moves the card's schedule ([RepertoireRepository.answer]).
 */
@Stable
class RepertoireTrainer(
    private val repository: RepertoireRepository,
    val lines: List<RepertoireLine>,
    private val sounds: SoundPlayer,
) {
    var lineIndex by mutableStateOf(0)
        private set
    var ply by mutableStateOf(0)
        private set
    var stage by mutableStateOf(if (lines.isEmpty()) TrainingStage.DONE else TrainingStage.OPPONENT)
        private set

    /** The move tried that was not the repertoire's. */
    var wrongMove by mutableStateOf<Move?>(null)
        private set

    /** The answer is shown on the board (a new move, the hint or a miss). */
    var showMove by mutableStateOf(false)
        private set

    /** Moves asked and found at the first try, over the session. */
    var asked by mutableStateOf(0)
        private set
    var found by mutableStateOf(0)
        private set

    private var answered = false

    val line: RepertoireLine? get() = lines.getOrNull(lineIndex)

    val position: Position get() = line?.moves?.take(ply)?.fold(Position.START) { p, m -> p.play(m) } ?: Position.START

    val lastMove: Move? get() = line?.moves?.getOrNull(ply - 1)

    /** The card asked now, while the player is to move. */
    val card: RepertoireCard?
        get() {
            val current = line ?: return null
            return repository.repertoire.cardsOf(current).firstOrNull { it.first == ply }?.second
        }

    /** True if the card asked was never trained: its move is shown first. */
    val isNew: Boolean
        get() {
            val current = line ?: return false
            val c = card ?: return false
            return repository.scheduleOf(c, current).answers == 0
        }

    /** Goes on from the current point: the opponent's move, the player's question or the end of the line. */
    suspend fun advance() {
        while (true) {
            val current = line ?: run {
                stage = TrainingStage.DONE
                return
            }
            if (ply >= current.moves.size) {
                stage = TrainingStage.LINE_DONE
                return
            }
            if (position.sideToMove != current.side) {
                stage = TrainingStage.OPPONENT
                delay(OPPONENT_DELAY_MS)
                ply++
                continue
            }
            answered = false
            wrongMove = null
            showMove = isNew
            stage = TrainingStage.ASKING
            return
        }
    }

    /** The player's move: one of the repertoire's moves here, or a miss. */
    fun play(move: Move) {
        val current = line ?: return
        val c = card ?: return
        if (stage != TrainingStage.ASKING) return
        val right = move in c.moves
        if (!answered) {
            answered = true
            asked++
            // A new move shown on the board is learned by playing it: it counts as found.
            if (right && (!showMove || isNew)) found++
            repository.answer(c, current, right && (!showMove || isNew))
        }
        if (right) {
            sounds.play(Sound.MOVE)
            ply++
            stage = TrainingStage.OPPONENT
        } else {
            sounds.play(Sound.WRONG)
            wrongMove = move
            showMove = true
            stage = TrainingStage.WRONG
        }
    }

    /** Shows the move to play; the card then counts as missed. */
    fun hint() {
        val current = line ?: return
        val c = card ?: return
        if (stage != TrainingStage.ASKING || showMove) return
        if (!answered) {
            answered = true
            asked++
            repository.answer(c, current, false)
        }
        showMove = true
    }

    /** After a miss: the repertoire's move is played and the line goes on. */
    fun continueLine() {
        if (stage != TrainingStage.WRONG) return
        wrongMove = null
        ply++
        stage = TrainingStage.OPPONENT
    }

    /** The next line of the session. */
    fun nextLine() {
        if (stage != TrainingStage.LINE_DONE) return
        lineIndex++
        ply = 0
        stage = if (line == null) TrainingStage.DONE else TrainingStage.OPPONENT
    }

    companion object {
        const val OPPONENT_DELAY_MS = 550L
    }
}

/** The training of the repertoire, full screen; closes itself at the end ([onClose]). */
@Composable
fun RepertoireTrainingScreen(
    repository: RepertoireRepository,
    side: Side?,
    all: Boolean,
    sounds: SoundPlayer,
    onClose: () -> Unit,
) {
    val trainer = remember(side, all) {
        RepertoireTrainer(repository, RepertoireTraining.plan(repository.repertoire, repository.schedules, repository.now(), side, all), sounds)
    }
    PlatformBackHandler(enabled = true, onBack = onClose)
    LaunchedEffect(trainer, trainer.lineIndex, trainer.ply, trainer.stage) {
        if (trainer.stage == TrainingStage.OPPONENT) trainer.advance()
    }
    val notation = LocalLanguage.current.notation
    Column(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding()
            .testTag("repertoire-training")
            .semantics { stateDescription = "${trainer.stage.name}:line=${trainer.lineIndex}/${trainer.lines.size}:ply=${trainer.ply}" },
    ) {
        if (trainer.stage == TrainingStage.DONE) {
            TrainingEnd(trainer, onClose)
            return@Column
        }
        val line = trainer.line ?: return@Column
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(AppIcons.Close, tr("Stop the training", "Arrêter l'entraînement"), onClose)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row {
                    Text(
                        remember(line) { line.opening()?.name } ?: tr("Your repertoire", "Ton répertoire"),
                        style = ArcadeType.Label,
                        color = Arcade.CobaltLight,
                        modifier = Modifier.weight(1f),
                    )
                    Text("${trainer.lineIndex + 1} / ${trainer.lines.size}", style = ArcadeType.Label, color = Arcade.Muted)
                }
                ProgressBar(trainer.lineIndex.toFloat() / trainer.lines.size.coerceAtLeast(1), color = Arcade.Cobalt)
            }
        }
        val position = trainer.position
        val card = trainer.card
        BoardArea(reserve = 150.dp) { slot ->
            val (title, color) = when (trainer.stage) {
                TrainingStage.ASKING -> (if (trainer.isNew) tr("New move: play it", "Nouveau coup : joue-le") else tr("Your move", "Ton coup")) to Arcade.Text
                TrainingStage.WRONG -> tr("Not this one", "Pas ce coup-là") to Arcade.RedLight
                TrainingStage.LINE_DONE -> tr("Line done", "Ligne terminée") to Arcade.GreenLight
                else -> tr("Your opponent plays…", "Ton adversaire joue…") to Arcade.TextSoft
            }
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = ArcadeType.Title, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val expected = tr("Your repertoire plays ", "Ton répertoire joue ")
                Text(
                    remember(line, trainer.ply, trainer.stage, notation, expected) {
                        if (trainer.stage == TrainingStage.WRONG && card != null) {
                            expected + card.moves.joinToString(" / ") { position.toSan(it, notation) }
                        } else {
                            // The last moves played: the line so far, never cut.
                            val played = line.moves.take(trainer.ply)
                            val from = (played.size - SHOWN_PLIES).coerceAtLeast(0)
                            val start = played.take(from).fold(Position.START) { p, m -> p.play(m) }
                            val text = lineText(played.drop(from), notation, start)
                            when {
                                text.isEmpty() -> "—"
                                from > 0 -> "… $text"
                                else -> text
                            }
                        }
                    },
                    style = ArcadeType.Body,
                    color = Arcade.TextSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val wrong = trainer.wrongMove
            ChessBoard(
                position,
                orientation = line.side,
                lastMove = trainer.lastMove,
                arrows = buildList {
                    if (trainer.showMove && card != null) card.moves.forEach { add(BoardArrow(it.from, it.to, Arcade.Green)) }
                    if (wrong != null) add(BoardArrow(wrong.from, wrong.to, Arcade.Red))
                },
                badges = listOfNotNull(wrong?.let { BoardBadge(it.to, "✗", Arcade.Red) }),
                movableSide = if (trainer.stage == TrainingStage.ASKING) line.side else null,
                cornerRadius = slot.corner,
                onMove = trainer::play,
                modifier = Modifier.size(slot.size),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (trainer.stage) {
                    TrainingStage.WRONG -> ArcadeButton(tr("Continue", "Continuer"), trainer::continueLine, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
                    TrainingStage.LINE_DONE -> {
                        val last = trainer.lineIndex >= trainer.lines.size - 1
                        ArcadeButton(
                            if (last) tr("See the results", "Voir le bilan") else tr("Next line", "Ligne suivante"),
                            trainer::nextLine,
                            icon = AppIcons.ArrowRight,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    else -> Unit
                }
            }
        }
        BoardActionBar {
            BoardAction(tr("Hint", "Indice"), AppIcons.Bulb, trainer::hint, enabled = trainer.stage == TrainingStage.ASKING && !trainer.showMove)
        }
    }
}

@Composable
private fun TrainingEnd(trainer: RepertoireTrainer, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize().navigationBarsPadding().confetti(seed = 9).padding(horizontal = 24.dp, vertical = 18.dp)) {
        Text(tr("Training done", "Entraînement terminé"), style = ArcadeType.Headline, color = Arcade.Text, modifier = Modifier.fillMaxWidth())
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
                val all = trainer.found == trainer.asked
                Box(
                    Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .background(if (all) Arcade.Green else Arcade.Surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${trainer.found}/${trainer.asked}", style = ArcadeType.Display, color = if (all) Color.White else Arcade.Text)
                }
                Text(tr("moves found", "coups trouvés"), style = ArcadeType.BodySmall, color = Arcade.Muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                ArcadeButton(tr("Done", "Terminé"), onClose, icon = AppIcons.Check, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** The last moves of the line shown above the training board. */
private const val SHOWN_PLIES = 6
