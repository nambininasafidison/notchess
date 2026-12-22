package app.notchess.ui.puzzles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Language
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.puzzle.PuzzleThemes
import app.notchess.data.ProfileRepository
import app.notchess.data.PuzzleRepository
import app.notchess.data.PuzzleRun
import app.notchess.data.SoundPlayer
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.PieceVectors
import app.notchess.ui.board.SquareTint
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.Appear
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardTextAction
import app.notchess.ui.components.BrowsableMoveList
import app.notchess.ui.components.BrowseActions
import app.notchess.ui.components.Chip
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.Panel
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.components.moveAt
import app.notchess.ui.components.positionAfter
import app.notchess.ui.components.rememberMoveBrowsing
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * Tactics tab: the puzzle rating and the ways to train, as on chess sites: rated puzzles
 * (with the next one waiting), by theme, survival and against the clock. [onStart] opens
 * the puzzles full screen ([PuzzleScreen]) once the view model is set for them.
 */
@Composable
fun TacticsHome(
    puzzles: PuzzleRepository,
    profiles: ProfileRepository,
    sounds: SoundPlayer = SoundPlayer.SILENT,
    onStart: () -> Unit,
    viewModel: PuzzleViewModel = viewModel { PuzzleViewModel(puzzles, profiles, sounds) },
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding(),
    ) {
        // "By theme" opens its own page in the tab; Back comes back here.
        var themesOpen by rememberSaveable { mutableStateOf(false) }
        PlatformBackHandler(enabled = themesOpen) { themesOpen = false }
        val start = { run: PuzzleRun? ->
            viewModel.start(run)
            onStart()
        }
        if (themesOpen) {
            ThemesPage(
                puzzles = puzzles,
                onBack = { themesOpen = false },
                onTheme = { theme ->
                    viewModel.startTheme(theme)
                    onStart()
                },
            )
            return@Box
        }
        val available = viewModel.stage != PuzzleStage.UNAVAILABLE
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag("tactics"),
        ) {
            Header(viewModel, puzzles)
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!available) {
                    Unavailable()
                    return@Column
                }
                Appear(0) { RatedCard(viewModel, onStart = { start(null) }) }
                Appear(1) { ModeRow(
                    AppIcons.Themes,
                    Arcade.CobaltLight,
                    tr("By theme", "Par thème"),
                    tr("Forks, pins, mates in 2… pick what to work on.", "Fourchettes, clouages, mats en 2… choisis quoi travailler."),
                    onClick = { themesOpen = true },
                ) }
                Appear(2) { ModeRow(
                    AppIcons.Heart,
                    Arcade.CoralLight,
                    tr("Survival", "Survie"),
                    tr("Harder and harder. One mistake and it's over.", "De plus en plus dur. Une erreur et c'est fini."),
                    best = puzzles.bestSurvival,
                    onClick = { start(PuzzleRun.SURVIVAL) },
                ) }
                Appear(3) { ModeRow(
                    AppIcons.Timer,
                    Arcade.Yellow,
                    tr("Against the clock", "Contre la montre"),
                    tr("3 minutes to solve as many as you can.", "3 minutes pour en résoudre un maximum."),
                    best = puzzles.bestRush,
                    onClick = { start(PuzzleRun.RUSH) },
                ) }
            }
        }
    }
}

/**
 * The themes to train one at a time, as a page of the tab (not a window over it), as on
 * Lichess: a search, then the families, each folding open, with every theme's icon, what
 * it is about and how many puzzles the pack has. Rated puzzles and the runs take every theme.
 */
@Composable
private fun ThemesPage(puzzles: PuzzleRepository, onBack: () -> Unit, onTheme: (String) -> Unit) {
    val language = LocalLanguage.current
    val counts by produceState<Map<String, Int>?>(null) { value = puzzles.themeCounts() }
    var query by rememberSaveable { mutableStateOf("") }
    // Folded families, by index; the first is open.
    var open by rememberSaveable { mutableStateOf(setOf(0)) }
    Column(
        Modifier
            .fillMaxSize()
            .testTag("themes"),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
            Text(tr("Puzzle themes", "Thèmes de puzzles"), style = ArcadeType.Title, color = Arcade.Text, modifier = Modifier.weight(1f))
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SearchField(query, onChange = { query = it }, placeholder = tr("Search", "Rechercher"))
            val known = counts
            val needle = fold(query.trim())
            PuzzleThemes.families.forEachIndexed { index, family ->
                val themes = family.themes.filter { theme ->
                    (known == null || (known[theme] ?: 0) > 0) &&
                        (needle.isEmpty() || fold(PuzzleThemes.label(theme, language).orEmpty()).contains(needle) ||
                            fold(PuzzleThemes.description(theme, language).orEmpty()).contains(needle))
                }
                if (themes.isEmpty()) return@forEachIndexed
                val expanded = needle.isNotEmpty() || index in open
                FamilyHeader(family.name.get(language), expanded) {
                    open = if (index in open) open - index else open + index
                }
                if (expanded) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Arcade.Surface)
                            .padding(vertical = 6.dp),
                    ) {
                        for (theme in themes) ThemeRow(theme, known?.get(theme), onClick = { onTheme(theme) })
                    }
                }
            }
        }
    }
}

/** A family of themes, folded or open. */
@Composable
private fun FamilyHeader(name: String, expanded: Boolean, onToggle: () -> Unit) {
    val state = if (expanded) tr("open", "ouvert") else tr("folded", "replié")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = state }
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = ArcadeType.TitleSmall, color = Arcade.Text, modifier = Modifier.weight(1f))
        Icon(
            AppIcons.ChevronRight,
            contentDescription = null,
            tint = if (expanded) Arcade.CobaltLight else Arcade.Muted,
            modifier = Modifier.size(20.dp).rotate(if (expanded) -90f else 90f),
        )
    }
}

/** One theme: its icon, its name, what it is about, how many puzzles. */
@Composable
private fun ThemeRow(theme: String, count: Int?, onClick: () -> Unit) {
    val language = LocalLanguage.current
    val label = PuzzleThemes.label(theme, language) ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            when (val icon = themeIcon(theme)) {
                is ThemeIcon.Piece -> Image(icon.vector, contentDescription = null, modifier = Modifier.size(28.dp))
                is ThemeIcon.Line -> Icon(icon.vector, contentDescription = null, tint = Arcade.CobaltLight, modifier = Modifier.size(24.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = ArcadeType.Strong, color = Arcade.Text)
            PuzzleThemes.description(theme, language)?.let { Text(it, style = ArcadeType.Caption, color = Arcade.Muted) }
        }
        if (count != null) Text(formatNumber(count), style = ArcadeType.Label, color = Arcade.TextSoft, maxLines = 1)
    }
}

private sealed interface ThemeIcon {
    class Piece(val vector: ImageVector) : ThemeIcon
    class Line(val vector: ImageVector) : ThemeIcon
}

private fun themeIcon(theme: String): ThemeIcon = when (theme) {
    "opening" -> ThemeIcon.Line(AppIcons.Book)
    "middlegame" -> ThemeIcon.Line(AppIcons.Board)
    "endgame" -> ThemeIcon.Line(AppIcons.Flag)
    "rookEndgame" -> ThemeIcon.Piece(PieceVectors.WhiteRook)
    "bishopEndgame" -> ThemeIcon.Piece(PieceVectors.WhiteBishop)
    "pawnEndgame", "promotion", "underPromotion", "enPassant", "advancedPawn" -> ThemeIcon.Piece(PieceVectors.WhitePawn)
    "knightEndgame", "fork", "smotheredMate" -> ThemeIcon.Piece(PieceVectors.WhiteKnight)
    "queenEndgame", "queenRookEndgame" -> ThemeIcon.Piece(PieceVectors.WhiteQueen)
    "castling", "exposedKing" -> ThemeIcon.Piece(PieceVectors.WhiteKing)
    in PuzzleThemes.families.first { it.name.get(Language.ENGLISH) == "Checkmates" }.themes -> ThemeIcon.Line(AppIcons.Crown)
    "sacrifice", "attraction", "deflection" -> ThemeIcon.Line(AppIcons.Target)
    "quietMove", "defensiveMove", "zugzwang", "intermezzo", "clearance", "interference", "xRayAttack" -> ThemeIcon.Line(AppIcons.Bulb)
    else -> ThemeIcon.Line(AppIcons.Target)
}

/** Lower case, without accents: "Échec" matches "echec". */
private fun fold(text: String): String =
    java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

/** The search field of the themes page. */
@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String) {
    BasicTextField(
        value = value,
        onValueChange = { onChange(it.take(40)) },
        singleLine = true,
        textStyle = ArcadeType.Body.copy(color = Arcade.Text),
        cursorBrush = SolidColor(Arcade.Coral),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .testTag("theme-search"),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(Arcade.Surface2)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(AppIcons.Search, contentDescription = null, tint = Arcade.Muted, modifier = Modifier.size(20.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = ArcadeType.Body, color = Arcade.Faint, maxLines = 1)
                    inner()
                }
                if (value.isNotEmpty()) {
                    Icon(
                        AppIcons.Close,
                        contentDescription = tr("Clear", "Effacer"),
                        tint = Arcade.Muted,
                        modifier = Modifier.size(20.dp).clip(CircleShape).clickable(role = Role.Button) { onChange("") },
                    )
                }
            }
        },
    )
}

/** Rated puzzles, every theme, the next one waiting on a small board. */
@Composable
private fun RatedCard(viewModel: PuzzleViewModel, onStart: () -> Unit) {
    val puzzle = viewModel.puzzle?.takeIf { viewModel.run == null && viewModel.theme == null }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Arcade.Surface)
            .clickable(role = Role.Button, onClick = onStart)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ChessBoard(
            position = if (puzzle != null) viewModel.position else Position.START,
            orientation = puzzle?.playerSide ?: Side.WHITE,
            lastMove = viewModel.lastMove.takeIf { puzzle != null },
            movableSide = null,
            showCoordinates = false,
            cornerRadius = 10.dp,
            onMove = {},
            modifier = Modifier.size(132.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tr("Puzzles", "Puzzles"), style = ArcadeType.TitleSmall, color = Arcade.Text)
            Text(
                tr("Rated, a notch above your level", "Classés, un cran au-dessus de ton niveau"),
                style = ArcadeType.Caption,
                color = Arcade.Muted,
                maxLines = 2,
            )
            Text(
                when {
                    puzzle == null -> tr("Loading…", "Chargement…")
                    puzzle.playerSide == Side.BLACK -> tr("Black to play", "Aux Noirs de jouer")
                    else -> tr("White to play", "Aux Blancs de jouer")
                },
                style = ArcadeType.Label,
                color = Arcade.TextSoft,
            )
            ArcadeButton(
                tr("Solve", "Résoudre"),
                onClick = onStart,
                height = 44.dp,
                modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
            )
        }
    }
}

/** A way to train: its icon, what it is, the best score if it keeps one. */
@Composable
private fun ModeRow(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String,
    best: Int? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Arcade.Surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = ArcadeType.Strong, color = Arcade.Text, maxLines = 1)
            Text(subtitle, style = ArcadeType.Caption, color = Arcade.Muted, maxLines = 2)
        }
        if (best != null && best > 0) {
            Column(horizontalAlignment = Alignment.End) {
                Text(formatNumber(best), style = ArcadeType.TitleSmall, color = color)
                Text(tr("Best", "Record"), style = ArcadeType.Caption, color = Arcade.Faint)
            }
        }
        Icon(AppIcons.ChevronRight, contentDescription = null, tint = Arcade.Faint, modifier = Modifier.size(18.dp))
    }
}

/**
 * Puzzles one after the other, full screen: the board edge to edge, the tools along the
 * bottom. Rated puzzles can change theme from the header; a run shows its score (and its
 * clock) there and goes on by itself until it is over.
 */
@Composable
fun PuzzleScreen(
    puzzles: PuzzleRepository,
    profiles: ProfileRepository,
    sounds: SoundPlayer = SoundPlayer.SILENT,
    onBack: () -> Unit,
    viewModel: PuzzleViewModel = viewModel { PuzzleViewModel(puzzles, profiles, sounds) },
) {
    // Leaving a run gives it up; the tab then shows rated puzzles again.
    val back = {
        viewModel.leaveRun()
        onBack()
    }
    PlatformBackHandler(enabled = true, onBack = back)
    Box(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background),
    ) {
        val run = viewModel.run
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("puzzles")
                .semantics {
                    stateDescription = "${viewModel.stage.name}:${viewModel.puzzle?.id ?: "-"}" +
                        if (run != null) " ${run.name}=${viewModel.runScore}" else ""
                },
        ) {
            SolvingHeader(viewModel, puzzles, back)
            when {
                viewModel.stage == PuzzleStage.UNAVAILABLE -> Unavailable()
                // First load (the pack is read once); between puzzles the board stays.
                viewModel.stage == PuzzleStage.LOADING && viewModel.puzzle == null -> Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingEmblem(tr("Loading puzzles…", "Chargement des puzzles…"))
                }
                run != null -> RunBoard(viewModel, puzzles, run)
                else -> RatedBoard(viewModel)
            }
        }
    }
}

/** Rated puzzles: the moves can be looked back at; hint and solution along the bottom. */
@Composable
private fun ColumnScope.RatedBoard(viewModel: PuzzleViewModel) {
    val browsing = rememberMoveBrowsing(viewModel.moves.size)
    val stage = viewModel.stage
    // The prompt, the moves and the main button keep their room: the board never jumps.
    BoardArea(reserve = 156.dp) { slot ->
        Prompt(viewModel, best = null)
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
            movableSide = if (shown == null && (stage == PuzzleStage.SOLVING || stage == PuzzleStage.WRONG)) puzzle?.playerSide else null,
            cornerRadius = slot.corner,
            onMove = viewModel::play,
            modifier = Modifier.size(slot.size),
        )
        BrowsableMoveList(
            moves = viewModel.moves,
            browsing = browsing,
            modifier = Modifier.padding(horizontal = 16.dp),
            height = 36.dp,
        )
        MainButton(viewModel, onLive = browsing::live)
    }
    BoardActionBar {
        BoardAction(
            tr("Hint", "Indice"),
            AppIcons.Bulb,
            onClick = {
                browsing.live()
                viewModel.hint()
            },
            enabled = stage == PuzzleStage.SOLVING,
            highlight = if (viewModel.hintSquare != null) Arcade.Yellow else null,
        )
        BoardAction(
            tr("Solution", "Solution"),
            AppIcons.Eye,
            onClick = {
                browsing.live()
                viewModel.showSolution()
            },
            enabled = stage == PuzzleStage.SOLVING || stage == PuzzleStage.WRONG,
        )
        BrowseActions(browsing)
    }
}

/** A run: puzzle after puzzle with no tool but survival's skip, then the score and another go. */
@Composable
private fun ColumnScope.RunBoard(viewModel: PuzzleViewModel, puzzles: PuzzleRepository, run: PuzzleRun) {
    val stage = viewModel.stage
    val best = when (run) {
        PuzzleRun.SURVIVAL -> puzzles.bestSurvival
        PuzzleRun.RUSH -> puzzles.bestRush
    }
    BoardArea(reserve = 156.dp) { slot ->
        Prompt(viewModel, best)
        ChessBoard(
            position = viewModel.position,
            orientation = viewModel.puzzle?.playerSide ?: Side.WHITE,
            lastMove = viewModel.lastMove,
            arrows = arrows(viewModel),
            badges = badges(viewModel),
            movableSide = if (stage == PuzzleStage.SOLVING) viewModel.puzzle?.playerSide else null,
            cornerRadius = slot.corner,
            onMove = viewModel::play,
            modifier = Modifier.size(slot.size),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (stage == PuzzleStage.OVER) {
                ArcadeButton(
                    tr("Play again", "Rejouer"),
                    onClick = { viewModel.start(run) },
                    icon = AppIcons.Restart,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    if (run == PuzzleRun.SURVIVAL) {
        BoardTextAction(
            tr("Skip this puzzle", "Passer ce puzzle"),
            viewModel::skip,
            enabled = stage == PuzzleStage.SOLVING && viewModel.skipsLeft > 0,
        )
    } else {
        Spacer(Modifier.navigationBarsPadding().height(60.dp))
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
        RatingChip(viewModel, puzzles)
    }
}

/** The puzzle rating, with its last change. */
@Composable
private fun RatingChip(viewModel: PuzzleViewModel, puzzles: PuzzleRepository) {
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

/** Back to the tab, then the theme trained (if any) and the rating, or the run's score and clock. */
@Composable
private fun SolvingHeader(viewModel: PuzzleViewModel, puzzles: PuzzleRepository, onBack: () -> Unit) {
    val run = viewModel.run
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
        if (run != null) {
            Text(
                when (run) {
                    PuzzleRun.SURVIVAL -> tr("Survival", "Survie")
                    PuzzleRun.RUSH -> tr("Against the clock", "Contre la montre")
                },
                style = ArcadeType.Strong,
                color = Arcade.Text,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (run == PuzzleRun.RUSH) ClockChip(viewModel.timeLeftMs)
            Chip(formatNumber(viewModel.runScore), color = Arcade.Surface2, contentColor = Arcade.Text, dot = Arcade.Green)
            return@Row
        }
        val theme = viewModel.theme
        Column(Modifier.weight(1f)) {
            Text(if (theme != null) tr("By theme", "Par thème") else tr("Puzzles", "Puzzles"), style = ArcadeType.Strong, color = Arcade.Text, maxLines = 1)
            Text(
                theme?.let { PuzzleThemes.label(it, LocalLanguage.current) } ?: tr("Rated", "Classés"),
                style = ArcadeType.Caption,
                color = Arcade.CobaltLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RatingChip(viewModel, puzzles)
    }
}

/** The time left against the clock, red in the last half minute. */
@Composable
private fun ClockChip(timeLeftMs: Long) {
    val seconds = ((timeLeftMs + 999) / 1000).toInt()
    Chip(
        "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}",
        color = if (seconds <= 30) Arcade.Red.copy(alpha = 0.2f) else Arcade.Surface2,
        contentColor = if (seconds <= 30) Arcade.RedLight else Arcade.Text,
    )
}

/**
 * Above the board, on two lines that are always there: what to do, then how it went. In a
 * run, the second line says the rule, then the score against the [best] one.
 */
@Composable
private fun Prompt(viewModel: PuzzleViewModel, best: Int?) {
    val side = viewModel.puzzle?.playerSide
    val run = viewModel.run
    val toPlay = if (side == Side.BLACK) tr("Black to play", "Aux Noirs de jouer") else tr("White to play", "Aux Blancs de jouer")
    val inReviews = tr("This position is now in your reviews.", "Cette position est maintenant dans tes révisions.")
    val score = viewModel.runScore
    val (title, color) = when (viewModel.stage) {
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
            run != null -> tr("Solved!", "Résolu !") to Arcade.GreenLight
            viewModel.solutionShown -> tr("Here's the solution", "Voilà la solution") to Arcade.Text
            viewModel.failed -> tr("Found it, on the second try", "Trouvé, au deuxième essai") to Arcade.Text
            else -> tr("Solved!", "Résolu !") to Arcade.GreenLight
        }
        PuzzleStage.OVER ->
            (if (score == 1) tr("1 puzzle solved", "1 puzzle résolu") else tr("$score puzzles solved", "$score puzzles résolus")) to
                (if (viewModel.newBest) Arcade.GreenLight else Arcade.Text)
        PuzzleStage.UNAVAILABLE -> "" to Arcade.Muted
    }
    val detail = when {
        viewModel.stage == PuzzleStage.OVER -> {
            val notation = LocalLanguage.current.notation
            val missed = viewModel.missedMove?.let { move -> runCatching { viewModel.position.toSan(move, notation) }.getOrNull() }
            listOfNotNull(
                missed?.let { tr("The move was $it.", "Il fallait jouer $it.") },
                when {
                    viewModel.newBest -> tr("New best!", "Nouveau record !")
                    best != null && best > 0 -> tr("Best: ${formatNumber(best)}", "Record : ${formatNumber(best)}")
                    else -> null
                },
            ).joinToString(" ")
        }
        run == PuzzleRun.RUSH && viewModel.stage == PuzzleStage.WRONG -> tr("−10 seconds", "−10 secondes")
        run == PuzzleRun.RUSH -> tr("A mistake costs 10 seconds.", "Une erreur coûte 10 secondes.")
        run == PuzzleRun.SURVIVAL -> tr("One mistake and it's over.", "Une erreur et c'est fini.")
        viewModel.stage == PuzzleStage.WRONG -> tr("Look at what your opponent can reply.", "Regarde ce que l'adversaire peut répondre.")
        viewModel.stage == PuzzleStage.SOLVED -> if (viewModel.failed) {
            inReviews
        } else {
            viewModel.puzzle?.let { tr("Puzzle rated ${formatNumber(it.rating)}", "Puzzle classé ${formatNumber(it.rating)}") }.orEmpty()
        }
        else -> ""
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
    ) {
        Text(title, style = ArcadeType.Title, color = color, maxLines = 1)
        Text(detail, style = ArcadeType.BodySmall, color = Arcade.Muted, maxLines = 2)
    }
}

private fun arrows(viewModel: PuzzleViewModel): List<BoardArrow> = listOfNotNull(
    viewModel.wrongMove?.let { BoardArrow(it.from, it.to, Arcade.Red) },
    viewModel.missedMove?.takeIf { viewModel.stage == PuzzleStage.OVER }?.let { BoardArrow(it.from, it.to, Arcade.Green) },
)

private fun badges(viewModel: PuzzleViewModel): List<BoardBadge> {
    val last = viewModel.lastMove
    val wrong = viewModel.wrongMove
    return when {
        viewModel.stage == PuzzleStage.SOLVED && last != null && !viewModel.failed ->
            listOf(BoardBadge(last.to, "✓", Arcade.Green))
        (viewModel.stage == PuzzleStage.WRONG || viewModel.stage == PuzzleStage.OVER) && wrong != null ->
            listOf(BoardBadge(wrong.to, "✗", Arcade.Red))
        else -> emptyList()
    }
}

/**
 * The way on, under the moves: the next puzzle once this one is over, another try after a
 * wrong move. Its room is kept the rest of the time, so the board doesn't move.
 * [onLive] brings the board back from an earlier position first.
 */
@Composable
private fun MainButton(viewModel: PuzzleViewModel, onLive: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        when (viewModel.stage) {
            PuzzleStage.SOLVED ->
                ArcadeButton(tr("Next puzzle", "Puzzle suivant"), onClick = viewModel::next, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
            PuzzleStage.WRONG ->
                ArcadeButton(
                    tr("Try again", "Réessayer"),
                    onClick = {
                        onLive()
                        viewModel.retry()
                    },
                    icon = AppIcons.Undo,
                    modifier = Modifier.fillMaxWidth(),
                )
            else -> Unit
        }
    }
}

@Composable
private fun Unavailable() {
    Column(Modifier.padding(16.dp)) {
        Panel {
            Text(tr("Puzzles aren't available right now.", "Les puzzles ne sont pas disponibles pour le moment."), style = ArcadeType.Body, color = Arcade.TextSoft)
        }
    }
}
