package app.notchess.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Language
import app.notchess.core.Side
import app.notchess.core.coach.Placement
import app.notchess.core.coach.SelfAssessedLevel
import app.notchess.core.course.Curriculum
import app.notchess.data.PuzzleRepository
import app.notchess.data.SettingsRepository
import app.notchess.data.SoundPlayer
import app.notchess.ui.art.ArtPiece
import app.notchess.ui.art.ArtTones
import app.notchess.ui.art.Scene
import app.notchess.ui.art.pieceEmblem
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardTextAction
import app.notchess.ui.components.Emblem
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.RisingKing
import app.notchess.ui.components.ScenePage
import app.notchess.ui.components.confetti
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.journey.LandscapeBanner
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.WorldColors

private enum class OnboardingStep { WELCOME, LEVEL, TEST, RESULT }

/**
 * First launch: language, then the player's level (chosen, or measured by the
 * placement test). [onDone] receives where the player starts.
 */
@Composable
fun OnboardingScreen(
    settings: SettingsRepository,
    puzzles: PuzzleRepository,
    sounds: SoundPlayer,
    onDone: (Placement) -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME) }
    Box(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("onboarding")
            .semantics { stateDescription = step.name },
    ) {
        when (step) {
            OnboardingStep.WELCOME -> Welcome(settings, onNext = { step = OnboardingStep.LEVEL })
            OnboardingStep.LEVEL -> LevelChoice(
                onLevel = { onDone(Placement.forLevel(it)) },
                onTest = { step = OnboardingStep.TEST },
            )
            OnboardingStep.TEST, OnboardingStep.RESULT -> PlacementRun(
                puzzles = puzzles,
                sounds = sounds,
                showResult = step == OnboardingStep.RESULT,
                onFinished = { step = OnboardingStep.RESULT },
                onDone = onDone,
            )
        }
    }
}

@Composable
private fun Welcome(settings: SettingsRepository, onNext: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val scene = (maxHeight * 0.3f).coerceIn(130.dp, 280.dp)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            WorldScene(1, scene)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            ) {
                RisingKing(Modifier.size(104.dp))
                Text("Notchess", style = ArcadeType.Display, color = Arcade.Text)
                Text(
                    tr(
                        "Your chess coach. Always one notch above your level, at your own pace.",
                        "Ton coach d'échecs. Toujours un cran au-dessus de ton niveau, à ton rythme.",
                    ),
                    style = ArcadeType.Body,
                    color = Arcade.TextSoft,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (language in Language.entries) {
                        val selected = language == settings.language
                        Text(
                            language.nativeName,
                            style = ArcadeType.Strong,
                            color = if (selected) Arcade.Text else Arcade.Muted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) Arcade.CobaltSoft else Arcade.Surface2)
                                .semantics { this.selected = selected }
                                .clickable(role = Role.RadioButton) { settings.selectLanguage(language) }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            ArcadeButton(
                tr("Let's go", "C'est parti"),
                onClick = onNext,
                icon = AppIcons.ArrowRight,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            )
        }
    }
}

/** World [number]'s landscape across the top of the screen, its sky behind the status bar. */
@Composable
private fun WorldScene(number: Int, height: Dp) {
    val sky = ArtTones.sky(WorldColors.of(number), Arcade.palette)
    Box(Modifier.fillMaxWidth().background(sky).statusBarsPadding()) { LandscapeBanner(number, height) }
}

@Composable
private fun LevelChoice(onLevel: (SelfAssessedLevel) -> Unit, onTest: () -> Unit) {
    ScenePage(Scene.COACH, title = tr("Where do you start?", "Tu pars d'où ?")) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ArcadeButton(
                tr("Take the placement test · 2 min", "Passer le test de niveau · 2 min"),
                onClick = onTest,
                icon = AppIcons.Target,
                modifier = Modifier.fillMaxWidth(),
            )
            LevelCard(ArtPiece.PAWN, tr("I'm new to chess", "Je découvre les échecs"), tr("Start from the rules", "On part des règles")) {
                onLevel(SelfAssessedLevel.NEW)
            }
            LevelCard(ArtPiece.KNIGHT, tr("I know the rules", "Je connais les règles"), tr("I play now and then", "Je joue de temps en temps")) {
                onLevel(SelfAssessedLevel.KNOWS_RULES)
            }
            LevelCard(ArtPiece.ROOK, tr("Club player", "Joueur de club"), tr("Around 1400 online", "Environ 1400 en ligne")) {
                onLevel(SelfAssessedLevel.CLUB)
            }
            LevelCard(ArtPiece.QUEEN, tr("Strong player", "Joueur confirmé"), tr("1900 or more", "1900 ou plus")) {
                onLevel(SelfAssessedLevel.STRONG)
            }
        }
    }
}

@Composable
private fun LevelCard(piece: ArtPiece, title: String, detail: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Arcade.Surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Emblem(piece.ordinal % 5 + 2, size = 52.dp) { pieceEmblem(piece) }
        Column(Modifier.weight(1f)) {
            Text(title, style = ArcadeType.Strong, color = Arcade.Text)
            Text(detail, style = ArcadeType.Caption, color = Arcade.Muted)
        }
        androidx.compose.material3.Icon(AppIcons.ChevronRight, contentDescription = null, tint = Arcade.Muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PlacementRun(
    puzzles: PuzzleRepository,
    sounds: SoundPlayer,
    showResult: Boolean,
    onFinished: () -> Unit,
    onDone: (Placement) -> Unit,
    viewModel: PlacementViewModel = viewModel { PlacementViewModel(puzzles, sounds) },
) {
    LaunchedEffect(viewModel.stage) {
        if (viewModel.stage == PlacementStage.DONE && !showResult) onFinished()
    }
    if (showResult) {
        PlacementResult(viewModel.result, onDone)
        return
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().testTag("placement").semantics { stateDescription = "${viewModel.stage.name}:${viewModel.puzzle?.id.orEmpty()}" }) {
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(tr("Placement test", "Test de niveau"), style = ArcadeType.Headline, color = Arcade.Text)
            ProgressBar(viewModel.answered / viewModel.total.toFloat())
        }
        if (viewModel.stage == PlacementStage.UNAVAILABLE) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    tr(
                        "The placement test isn't available right now: pick your level instead.",
                        "Le test de placement n'est pas disponible pour le moment : choisis plutôt ton niveau.",
                    ),
                    style = ArcadeType.Body,
                    color = Arcade.TextSoft,
                )
                ArcadeButton(
                    tr("Continue", "Continuer"),
                    onClick = { onDone(Placement.forLevel(SelfAssessedLevel.KNOWS_RULES)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            return@Column
        }
        if (viewModel.stage == PlacementStage.LOADING || viewModel.stage == PlacementStage.DONE) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LoadingEmblem(tr("Picking a position…", "Je choisis une position…"))
            }
        } else {
            BoardArea(reserve = 64.dp) { slot ->
                val puzzle = viewModel.puzzle
                val side = puzzle?.playerSide
                val (prompt, color) = when (viewModel.stage) {
                    PlacementStage.RIGHT -> tr("Right!", "Juste !") to Arcade.GreenInk
                    PlacementStage.WRONG -> tr("Not this one", "Pas celui-là") to Arcade.RedInk
                    else -> (if (side == Side.BLACK) tr("Black to play", "Aux Noirs de jouer") else tr("White to play", "Aux Blancs de jouer")) to Arcade.Text
                }
                Text(
                    prompt,
                    style = ArcadeType.Title,
                    color = color,
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                )
                ChessBoard(
                    position = viewModel.position,
                    orientation = side ?: Side.WHITE,
                    lastMove = viewModel.lastMove,
                    arrows = viewModel.expected?.let { listOf(BoardArrow(it.from, it.to, Arcade.Green)) }.orEmpty(),
                    movableSide = if (viewModel.stage == PlacementStage.SOLVING) side else null,
                    cornerRadius = slot.corner,
                    onMove = viewModel::play,
                    modifier = Modifier.size(slot.size),
                )
            }
        }
        BoardTextAction(tr("I don't know", "Je ne sais pas"), viewModel::giveUp, enabled = viewModel.stage == PlacementStage.SOLVING)
    }
}

@Composable
private fun PlacementResult(placement: Placement, onDone: (Placement) -> Unit) {
    val world = Curriculum.worlds[Curriculum.placementWorld(placement.gameElo) - 1]
    BoxWithConstraints(Modifier.fillMaxSize().confetti(seed = 3).testTag("placement-result")) {
        val scene = (maxHeight * 0.32f).coerceIn(130.dp, 300.dp)
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WorldScene(world.number, scene)
            Text(tr("Your starting level", "Ton niveau de départ"), style = ArcadeType.Label, color = Arcade.CobaltInk)
            Text(formatNumber(placement.gameElo), style = ArcadeType.Display, color = Arcade.Text)
            val worldTitle = world.title(LocalLanguage.current)
            Text(
                tr(
                    "You start in world ${world.number}: $worldTitle.",
                    "Tu commences au monde ${world.number} : $worldTitle.",
                ),
                style = ArcadeType.Body,
                color = Arcade.TextSoft,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.weight(1f))
            ArcadeButton(
                tr("Start training", "Commencer"),
                onClick = { onDone(placement) },
                icon = AppIcons.ArrowRight,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            )
        }
    }
}
