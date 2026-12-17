package app.notchess.ui.puzzles

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Side
import app.notchess.core.puzzle.PuzzleThemes
import app.notchess.data.ProfileRepository
import app.notchess.data.PuzzleRepository
import app.notchess.data.SoundPlayer
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.SquareTint
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BrowsableMoveList
import app.notchess.ui.components.Chip
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.components.moveAt
import app.notchess.ui.components.positionAfter
import app.notchess.ui.components.rememberMoveBrowsing
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Themes offered for targeted training, in this order. */
private val trainingThemes = listOf(
    "fork", "pin", "skewer", "discoveredAttack", "doubleCheck", "hangingPiece", "trappedPiece",
    "capturingDefender", "deflection", "attraction", "sacrifice", "intermezzo", "quietMove",
    "mateIn1", "mateIn2", "mateIn3", "backRankMate", "smotheredMate", "promotion", "zugzwang",
    "endgame", "rookEndgame", "pawnEndgame",
)

/** Tactics tab: puzzles one after the other, with the coach. */
@Composable
fun PuzzleScreen(
    puzzles: PuzzleRepository,
    profiles: ProfileRepository,
    sounds: SoundPlayer = SoundPlayer.SILENT,
    viewModel: PuzzleViewModel = viewModel { PuzzleViewModel(puzzles, profiles, sounds) },
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding(),
    ) {
        var themesOpen by rememberSaveable { mutableStateOf(false) }
        val boardSize = min(maxWidth - 32.dp, maxHeight - 380.dp).coerceAtLeast(200.dp)
        Column(
            Modifier
                .fillMaxSize()
                .testTag("puzzles")
                .semantics { stateDescription = "${viewModel.stage.name}:${viewModel.puzzle?.id ?: "-"}" },
        ) {
            Header(viewModel, puzzles)
            ThemeRow(viewModel.theme, onOpen = { themesOpen = true })
            when {
                viewModel.stage == PuzzleStage.UNAVAILABLE -> Unavailable()
                // First load (the pack is read once); between puzzles the board stays.
                viewModel.stage == PuzzleStage.LOADING && viewModel.puzzle == null -> Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingEmblem(tr("Loading puzzles…", "Chargement des puzzles…"))
                }
                else -> {
                    Prompt(viewModel)
                    val browsing = rememberMoveBrowsing(viewModel.moves.size)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.Center) {
                        val puzzle = viewModel.puzzle
                        // Looking back at an earlier position: nothing to play there, no mark drawn.
                        val shown = browsing.shown
                        ChessBoard(
                            position = viewModel.moves.positionAfter(shown) ?: viewModel.position,
                            orientation = puzzle?.playerSide ?: Side.WHITE,
                            lastMove = if (shown == null) viewModel.lastMove else viewModel.moves.moveAt(shown),
                            arrows = if (shown == null) arrows(viewModel) else emptyList(),
                            badges = if (shown == null) badges(viewModel) else emptyList(),
                            tints = viewModel.hintSquare?.takeIf { shown == null }?.let { listOf(SquareTint(it, Arcade.Yellow, 0.55f)) }.orEmpty(),
                            movableSide = if (shown == null && (viewModel.stage == PuzzleStage.SOLVING || viewModel.stage == PuzzleStage.WRONG)) puzzle?.playerSide else null,
                            onMove = viewModel::play,
                            modifier = Modifier.size(boardSize),
                        )
                    }
                    BrowsableMoveList(
                        moves = viewModel.moves,
                        browsing = browsing,
                        emptyHint = "",
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        liveLabel = tr("Back to the puzzle", "Revenir au puzzle"),
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BottomPanel(viewModel, onLive = browsing::live)
                    }
                }
            }
        }
        if (themesOpen) {
            ThemePicker(
                viewModel.theme,
                onSelect = {
                    viewModel.selectTheme(it)
                    themesOpen = false
                },
                onDismiss = { themesOpen = false },
            )
        }
    }
}

@Composable
private fun Header(viewModel: PuzzleViewModel, puzzles: PuzzleRepository) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr("Tactics", "Tactiques"), style = ArcadeType.Headline, color = Arcade.Text)
            val solved = puzzles.solvedToday
            Text(
                if (solved > 0) tr("$solved solved today", "$solved résolus aujourd'hui") else tr("Find the winning move", "Trouve le coup qui gagne"),
                style = ArcadeType.BodySmall,
                color = Arcade.Muted,
            )
        }
        val change = viewModel.ratingChange
        Chip(
            buildString {
                append(formatNumber(puzzles.rating.elo))
                if (change != null && change.delta != 0) append(if (change.delta > 0) "  +${change.delta}" else "  −${-change.delta}")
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

/** The theme being trained, on one line: a tap opens the [ThemePicker]. */
@Composable
private fun ThemeRow(selected: String?, onOpen: () -> Unit) {
    val current = themeName(selected)
    val description = tr("Theme: $current", "Thème : $current")
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(50))
            .background(Arcade.Surface2)
            .clickable(onClickLabel = tr("Choose a theme", "Choisir un thème"), onClick = onOpen)
            .semantics { contentDescription = description }
            .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(tr("Theme", "Thème"), style = ArcadeType.Label, color = Arcade.Muted)
        Text(current, style = ArcadeType.Label, color = Arcade.Text)
        Icon(AppIcons.ChevronRight, contentDescription = null, tint = Arcade.TextSoft, modifier = Modifier.size(18.dp).rotate(90f))
    }
}

@Composable
private fun themeName(theme: String?): String =
    theme?.let { PuzzleThemes.label(it, LocalLanguage.current) } ?: tr("All themes", "Tous les thèmes")

/**
 * Every theme, over the screen: the chips wrap onto as many lines as needed (nothing scrolls
 * sideways) and the board below does not move. A tap outside or Back closes it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePicker(selected: String?, onSelect: (String?) -> Unit, onDismiss: () -> Unit) {
    PlatformBackHandler(enabled = true, onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
    ) {
        Column(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Arcade.Surface)
                // Taps inside the panel stay inside.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Choose a theme", "Choisis un thème"), style = ArcadeType.TitleSmall, color = Arcade.Text, modifier = Modifier.weight(1f))
                RoundIconButton(AppIcons.Close, tr("Close", "Fermer"), onDismiss)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeChip(tr("All", "Tous"), selected == null) { onSelect(null) }
                for (theme in trainingThemes) {
                    val label = PuzzleThemes.label(theme, LocalLanguage.current) ?: continue
                    ThemeChip(label, selected == theme) { onSelect(theme) }
                }
            }
        }
    }
}

/** The puzzle's themes, wrapped onto several lines when needed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeChips(labels: List<String>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (label in labels) Chip(label, color = Arcade.Surface2, contentColor = Arcade.Text)
    }
}

@Composable
private fun ThemeChip(label: String, active: Boolean, onClick: () -> Unit) {
    Text(
        label,
        style = ArcadeType.Label,
        color = if (active) Arcade.OnCoral else Arcade.TextSoft,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Arcade.Coral else Arcade.Surface2)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun Prompt(viewModel: PuzzleViewModel) {
    val side = viewModel.puzzle?.playerSide
    val toPlay = if (side == Side.BLACK) tr("Black to play", "Aux Noirs de jouer") else tr("White to play", "Aux Blancs de jouer")
    val (text, color) = when (viewModel.stage) {
        PuzzleStage.LOADING -> tr("Next puzzle…", "Puzzle suivant…") to Arcade.Muted
        PuzzleStage.REPLYING ->
            if (viewModel.found == 0) {
                tr("Your opponent plays…", "L'adversaire joue…") to Arcade.Muted
            } else {
                tr("Good! Your opponent replies…", "Bien vu ! L'adversaire répond…") to Arcade.GreenLight
            }
        PuzzleStage.SOLVING ->
            (if (viewModel.found == 0) toPlay else tr("Good, find the next move", "Bien vu, trouve la suite")) to Arcade.Text
        PuzzleStage.WRONG -> tr("Not that one", "Pas ce coup-là") to Arcade.RedLight
        PuzzleStage.SOLVED -> when {
            viewModel.solutionShown -> tr("Here's the solution", "Voilà la solution") to Arcade.Text
            viewModel.failed -> tr("Found it, on the second try", "Trouvé, au deuxième essai") to Arcade.Text
            else -> tr("Solved!", "Résolu !") to Arcade.GreenLight
        }
        PuzzleStage.UNAVAILABLE -> "" to Arcade.Muted
    }
    Text(
        text,
        style = ArcadeType.Title,
        color = color,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
    )
}

private fun arrows(viewModel: PuzzleViewModel): List<BoardArrow> {
    val wrong = viewModel.wrongMove ?: return emptyList()
    return listOf(BoardArrow(wrong.from, wrong.to, Arcade.Red))
}

private fun badges(viewModel: PuzzleViewModel): List<BoardBadge> {
    val last = viewModel.lastMove
    return when {
        viewModel.stage == PuzzleStage.SOLVED && last != null && !viewModel.failed ->
            listOf(BoardBadge(last.to, "✓", Arcade.Green))
        viewModel.stage == PuzzleStage.WRONG && viewModel.wrongMove != null ->
            listOf(BoardBadge(viewModel.wrongMove!!.to, "✗", Arcade.Red))
        else -> emptyList()
    }
}

/** What to do now; [onLive] brings the board back from an earlier position before acting. */
@Composable
private fun BottomPanel(viewModel: PuzzleViewModel, onLive: () -> Unit) {
    val puzzle = viewModel.puzzle
    when (viewModel.stage) {
        PuzzleStage.SOLVED -> {
            Panel(accent = if (viewModel.failed) Arcade.Orange else Arcade.Green) {
                Text(
                    if (viewModel.failed) {
                        tr("Replay it in your reviews: the position is already there.", "Rejoue-le dans tes révisions : la position y est déjà.")
                    } else {
                        tr("Well played, you found the whole combination.", "Bien joué, tu as trouvé toute la combinaison.")
                    },
                    style = ArcadeType.Body,
                    color = Arcade.TextSoft,
                )
                val language = LocalLanguage.current
                val labels = puzzle?.let { PuzzleThemes.labels(it.themes, language) }.orEmpty()
                if (labels.isNotEmpty()) {
                    ThemeChips(labels)
                }
                puzzle?.let {
                    Text(tr("Puzzle rated ${formatNumber(it.rating)}", "Puzzle classé ${formatNumber(it.rating)}"), style = ArcadeType.Caption, color = Arcade.Muted)
                }
            }
            ArcadeButton(tr("Next puzzle", "Puzzle suivant"), onClick = viewModel::next, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
        }
        PuzzleStage.WRONG -> {
            Panel(accent = Arcade.Red) {
                Text(
                    tr(
                        "That move doesn't work: look at what your opponent can reply. You can try again, but the puzzle already counts as missed.",
                        "Ce coup ne marche pas : regarde ce que l'adversaire peut répondre. Tu peux réessayer, le puzzle compte déjà comme raté.",
                    ),
                    style = ArcadeType.Body,
                    color = Arcade.TextSoft,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ArcadeButton(
                    tr("Try again", "Réessayer"),
                    onClick = {
                        onLive()
                        viewModel.retry()
                    },
                    icon = AppIcons.Undo,
                    modifier = Modifier.weight(1f),
                )
                QuietButton(tr("Solution", "Solution"), onClick = viewModel::showSolution, modifier = Modifier.weight(1f))
            }
        }
        PuzzleStage.LOADING -> Unit
        PuzzleStage.UNAVAILABLE -> Unit
        else -> {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietButton(
                    tr("Hint", "Indice"),
                    onClick = {
                        onLive()
                        viewModel.hint()
                    },
                    icon = AppIcons.Bulb,
                    modifier = Modifier.weight(1f),
                )
                QuietButton(tr("Solution", "Solution"), onClick = viewModel::showSolution, modifier = Modifier.weight(1f))
            }
            if (viewModel.hintSquare != null) {
                Text(
                    tr(
                        "Hint: the piece to move is in yellow. This puzzle no longer counts toward your rating.",
                        "Indice : la pièce à jouer est en jaune. Ce puzzle ne compte plus pour ton classement.",
                    ),
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                )
            }
        }
    }
}

@Composable
private fun Unavailable() {
    Column(Modifier.padding(16.dp)) {
        Panel {
            Text(tr("Puzzles aren't included in this version of the app.", "Les puzzles ne sont pas inclus dans cette version de l'app."), style = ArcadeType.Body, color = Arcade.TextSoft)
        }
    }
}
