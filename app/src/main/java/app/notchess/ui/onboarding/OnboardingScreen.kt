package app.notchess.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Language
import app.notchess.core.coach.Placement
import app.notchess.core.coach.SelfAssessedLevel
import app.notchess.data.PuzzleRepository
import app.notchess.data.SoundPlayer
import app.notchess.data.SettingsRepository
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RisingKing
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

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
            .background(Arcade.Background)
            .statusBarsPadding()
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
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
        RisingKing(Modifier.size(132.dp))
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
                        .background(if (selected) Arcade.CobaltDeep else Arcade.Surface2)
                        .border(1.dp, if (selected) Arcade.Cobalt else Arcade.Line, RoundedCornerShape(14.dp))
                        .semantics { this.selected = selected }
                        .clickable(role = Role.RadioButton) { settings.selectLanguage(language) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
        }
        }
        Spacer(Modifier.height(16.dp))
        ArcadeButton(tr("Let's go", "C'est parti"), onClick = onNext, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LevelChoice(onLevel: (SelfAssessedLevel) -> Unit, onTest: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(tr("Where do you start?", "Tu pars d'où ?"), style = ArcadeType.Headline, color = Arcade.Text)
        Text(
            tr(
                "The coach adjusts after every game anyway: this is only the starting point.",
                "Le coach s'ajuste après chaque partie de toute façon : c'est juste le point de départ.",
            ),
            style = ArcadeType.BodySmall,
            color = Arcade.Muted,
        )
        ArcadeButton(
            tr("Take the placement test · 2 min", "Passer le test de niveau · 2 min"),
            onClick = onTest,
            icon = AppIcons.Target,
            modifier = Modifier.fillMaxWidth(),
        )
        LevelCard(tr("I'm new to chess", "Je découvre les échecs"), tr("Start from the rules", "On part des règles")) {
            onLevel(SelfAssessedLevel.NEW)
        }
        LevelCard(tr("I know the rules", "Je connais les règles"), tr("I play now and then", "Je joue de temps en temps")) {
            onLevel(SelfAssessedLevel.KNOWS_RULES)
        }
        LevelCard(tr("Club player", "Joueur de club"), tr("Around 1400 online", "Environ 1400 en ligne")) {
            onLevel(SelfAssessedLevel.CLUB)
        }
        LevelCard(tr("Strong player", "Joueur confirmé"), tr("1900 or more", "1900 ou plus")) {
            onLevel(SelfAssessedLevel.STRONG)
        }
    }
}

@Composable
private fun LevelCard(title: String, detail: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Arcade.Surface)
            .border(1.dp, Arcade.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
    BoxWithConstraints(Modifier.fillMaxSize().testTag("placement").semantics { stateDescription = "${viewModel.stage.name}:${viewModel.puzzle?.id.orEmpty()}" }) {
        val boardSize = min(maxWidth - 32.dp, maxHeight - 260.dp).coerceAtLeast(200.dp)
        Column(
            Modifier.fillMaxSize().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Placement test", "Test de niveau"), style = ArcadeType.Headline, color = Arcade.Text)
                ProgressBar(viewModel.answered / viewModel.total.toFloat())
            }
            when (viewModel.stage) {
                PlacementStage.LOADING, PlacementStage.DONE -> LoadingEmblem(
                    tr("Picking a position…", "Je choisis une position…"),
                    Modifier.padding(top = 80.dp),
                )
                PlacementStage.UNAVAILABLE -> {
                    Text(
                        tr(
                            "Puzzles are not included in this version: pick your level instead.",
                            "Les puzzles ne sont pas inclus dans cette version : choisis plutôt ton niveau.",
                        ),
                        style = ArcadeType.Body,
                        color = Arcade.TextSoft,
                        modifier = Modifier.padding(20.dp),
                    )
                    ArcadeButton(
                        tr("Continue", "Continuer"),
                        onClick = { onDone(Placement.forLevel(SelfAssessedLevel.KNOWS_RULES)) },
                        modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
                    )
                }
                else -> {
                    val puzzle = viewModel.puzzle
                    val side = puzzle?.playerSide
                    val (prompt, color) = when (viewModel.stage) {
                        PlacementStage.RIGHT -> tr("Right!", "Juste !") to Arcade.GreenLight
                        PlacementStage.WRONG -> tr("Not this one", "Pas celui-là") to Arcade.RedLight
                        else -> (if (side == app.notchess.core.Side.BLACK) tr("Black to play", "Aux Noirs de jouer") else tr("White to play", "Aux Blancs de jouer")) to Arcade.Text
                    }
                    Text(prompt, style = ArcadeType.Title, color = color)
                    ChessBoard(
                        position = viewModel.position,
                        orientation = side ?: app.notchess.core.Side.WHITE,
                        lastMove = viewModel.lastMove,
                        arrows = viewModel.expected?.let { listOf(BoardArrow(it.from, it.to, Arcade.Green)) }.orEmpty(),
                        movableSide = if (viewModel.stage == PlacementStage.SOLVING) side else null,
                        onMove = viewModel::play,
                        modifier = Modifier.size(boardSize),
                    )
                    QuietButton(
                        tr("I don't know", "Je ne sais pas"),
                        onClick = viewModel::giveUp,
                        modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlacementResult(placement: Placement, onDone: (Placement) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp)
            .testTag("placement-result"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(32.dp))
        RisingKing(Modifier.size(96.dp), animated = false)
        Text(tr("Your starting level", "Ton niveau de départ"), style = ArcadeType.Label, color = Arcade.CobaltLight)
        Text(formatNumber(placement.gameElo), style = ArcadeType.Display, color = Arcade.Text)
        Text(
            tr(
                "Stockfish will play a notch above that, and follow you as you climb.",
                "Stockfish jouera un cran au-dessus, et te suivra à mesure que tu montes.",
            ),
            style = ArcadeType.Body,
            color = Arcade.TextSoft,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1f))
        ArcadeButton(tr("Start training", "Commencer"), onClick = { onDone(placement) }, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
    }
}
