package app.notchess.ui.journey

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.core.Language
import app.notchess.core.coach.DailyPlan
import app.notchess.core.coach.DailyTask
import app.notchess.core.coach.EngineSettings
import app.notchess.core.coach.TaskKind
import app.notchess.core.course.CourseProgress
import app.notchess.core.course.Curriculum
import app.notchess.core.course.Stage
import app.notchess.core.course.StageKind
import app.notchess.core.course.StageState
import app.notchess.core.course.World
import app.notchess.core.course.boss
import app.notchess.ui.PlatformLightSystemBars
import app.notchess.ui.PlayerProfile
import app.notchess.ui.art.ArtBuilder
import app.notchess.ui.art.ArtPiece
import app.notchess.ui.art.ArtTones
import app.notchess.ui.art.GoldTones
import app.notchess.ui.art.drawArt
import app.notchess.ui.art.mapSky
import app.notchess.ui.art.piece
import app.notchess.ui.art.rememberArtTime
import app.notchess.ui.art.sparkle
import app.notchess.ui.art.vignette
import app.notchess.ui.art.wave
import app.notchess.ui.components.AnimatedNumber
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.ArcadeSurface
import app.notchess.ui.components.Chip
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.appear
import app.notchess.ui.components.formatNumber
import app.notchess.ui.components.popIn
import app.notchess.ui.components.popOn
import app.notchess.ui.components.semanticsLabel
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.JourneyPalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The main screen: today's plan, the next stage, and the arcade journey, world after
 * world, on a light or a dark page ([palette]). [onStartStage] opens a stage (a boss
 * game for a boss, also one challenged early).
 */
@Composable
fun JourneyScreen(
    profile: PlayerProfile,
    plan: DailyPlan? = null,
    onStartStage: (Stage) -> Unit = {},
    onTask: (TaskKind) -> Unit = {},
    onOpenHistory: () -> Unit = {},
    palette: JourneyPalette = JourneyPalette.LIGHT,
    walk: JourneyWalk = remember { JourneyWalk() },
) {
    CompositionLocalProvider(LocalJourneyPalette provides palette) {
        Journey(profile, plan, onStartStage, onTask, onOpenHistory, walk)
    }
}

/**
 * How far the player's piece has walked, kept while the app runs: back from a stage just
 * cleared, the journey shows it going on to the next one.
 */
@Stable
class JourneyWalk {
    internal var at: String? = null

    /** The stage of [current]'s world just cleared, when the piece has yet to walk from it. */
    internal fun from(current: Stage?, progress: CourseProgress): Stage? {
        val left = at ?: return null
        val stages = Curriculum.allStages
        val index = stages.indexOfFirst { it.id == left }
        val stage = stages.getOrNull(index) ?: return null
        if (current == null || stage.id !in progress.completed || stages.getOrNull(index + 1)?.id != current.id) return null
        return stage.takeIf { Curriculum.worldOf(it) == Curriculum.worldOf(current) }
    }
}

/** One walk: [from] a stage, along the path as [steps] goes to 1, then a [burst] of sparkles; no walk without [from]. */
@Stable
private class WalkStep(val from: Stage?) {
    val steps = Animatable(if (from == null) 1f else 0f)
    val burst = Animatable(1f)
}

/** The journey's page colours, for its parts. */
private val LocalJourneyPalette = staticCompositionLocalOf { JourneyPalette.LIGHT }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Journey(
    profile: PlayerProfile,
    plan: DailyPlan?,
    onStartStage: (Stage) -> Unit,
    onTask: (TaskKind) -> Unit,
    onOpenHistory: () -> Unit,
    walk: JourneyWalk,
) {
    val day = LocalJourneyPalette.current
    val progress = profile.progress
    val current = progress.currentStage
    var openStage by remember { mutableStateOf<Stage?>(null) }
    val density = LocalDensity.current

    if (day.isLight) PlatformLightSystemBars()
    BoxWithConstraints(Modifier.fillMaxSize().background(day.page)) {
        // On a short screen, the cards and the landscapes leave more room to the map.
        val compact = maxHeight < 620.dp
        val panorama = (maxHeight * 0.21f).coerceIn(100.dp, 200.dp)

        // Opens the map on the current stage, a little below the world's title: from the
        // start (no scroll while the screen slides in), then on every change of stage.
        fun anchorOf(stage: Stage?): Pair<Int, Int> {
            if (stage == null) return 0 to 0
            val world = Curriculum.worldOf(stage)
            val index = Curriculum.worlds.indexOf(world)
            val nodeY = panorama + MapTop + NodeSpacing * world.stages.indexOf(stage)
            // The first stage shows with the whole landscape above it.
            if (stage == world.stages.first()) return 2 * index to 0
            return 2 * index + 1 to with(density) { (nodeY - 200.dp).roundToPx() }
        }
        val step = remember(current?.id) { WalkStep(walk.from(current, progress)) }
        val anchor = remember { anchorOf(step.from ?: current) }
        val listState = rememberLazyListState(anchor.first, anchor.second)
        var anchoredOn by remember { mutableStateOf((step.from ?: current)?.id) }
        LaunchedEffect(current?.id) {
            if (anchoredOn != (step.from ?: current)?.id) {
                val (item, offset) = anchorOf(step.from ?: current)
                listState.scrollToItem(item, offset)
            }
            anchoredOn = current?.id
            if (step.from != null) {
                // The map follows the piece to the next stage.
                delay(WALK_DELAY_MS)
                launch {
                    val (item, offset) = anchorOf(current)
                    val map = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == item } ?: return@launch
                    listState.animateScrollBy((map.offset + offset).toFloat(), tween(WALK_MS + FOLLOW_LAG_MS, easing = FastOutSlowInEasing))
                }
                step.steps.animateTo(1f, tween(WALK_MS, easing = LinearEasing))
                walk.at = current?.id
                step.burst.snapTo(0f)
                step.burst.animateTo(1f, tween(BURST_MS, easing = FastOutSlowInEasing))
            }
            walk.at = current?.id
        }

        val openWorlds = Curriculum.worlds.count { progress.isOpen(it) }
        val scroll = remember(listState, day, openWorlds) {
            JourneyScroll(listState, skies({ number -> progress.isOpen(Curriculum.worlds[number - 1]) }, day))
        }
        val time = rememberArtTime()

        // The top of the page is the sky of the world on show.
        Spacer(Modifier.fillMaxSize().drawBehind { drawRect(scroll.sky()) })
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Header(profile, onOpenHistory)
            if (plan != null && plan.tasks.isNotEmpty()) TodayCard(plan, onTask)
            if (current != null) {
                NextStepCard(current, Curriculum.worldOf(current), compact, onStart = { onStartStage(current) })
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().background(day.page),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                for ((index, world) in Curriculum.worlds.withIndex()) {
                    val dimmed = !progress.isOpen(world)
                    stickyHeader(key = "title-${world.number}") {
                        WorldHeader(world, progress, dimmed, sky = { scroll.bannerSky(index) }, onChallenge = { openStage = world.boss })
                    }
                    item(key = "map-${world.number}") {
                        StageMap(world, index, panorama, progress, profile.rating.nextOpponent, scroll, time, step, onStage = { openStage = it })
                    }
                }
                item {
                    Text(
                        tr(
                            "The last boss is Stockfish at full strength.",
                            "Le dernier boss est Stockfish à pleine puissance.",
                        ),
                        style = ArcadeType.Caption,
                        color = day.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    )
                }
            }
        }

        StageSheet(
            stage = openStage,
            profile = profile,
            onClose = { openStage = null },
            onStart = { stage ->
                openStage = null
                onStartStage(stage)
            },
        )
    }
}

@Composable
private fun Header(profile: PlayerProfile, onOpenHistory: () -> Unit) {
    val day = LocalJourneyPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .appear(0)
            .padding(start = 20.dp, end = 20.dp, top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AnimatedNumber(profile.elo, style = ArcadeType.Display, color = day.ink)
            Text(
                when {
                    profile.isProvisional -> tr("Provisional Elo", "Elo provisoire")
                    else -> {
                        val games = formatNumber(profile.gamesPlayed)
                        tr("Elo · $games games", "Elo · $games parties")
                    }
                },
                style = ArcadeType.Caption,
                color = day.inkSoft,
            )
        }
        if (profile.reviewsDue > 0) {
            val due = formatNumber(profile.reviewsDue)
            Chip(
                tr("$due to review", "$due à réviser"),
                color = day.raised,
                contentColor = day.ink,
                dot = Arcade.Coral,
            )
        }
        RoundIconButton(
            AppIcons.Crown,
            tr("History: the world champions", "Histoire : les champions du monde"),
            onOpenHistory,
            color = day.raised,
            contentColor = day.inkSoft,
        )
    }
}

@Composable
private fun NextStepCard(stage: Stage, world: World, compact: Boolean, onStart: () -> Unit) {
    val title = stage.title(LocalLanguage.current)
    val colors = WorldColors.of(world.number)
    ArcadeSurface(
        onClick = onStart,
        modifier = Modifier.appear(2).padding(start = 16.dp, end = 16.dp, top = if (compact) 12.dp else 16.dp),
        color = colors.face,
        shadow = colors.shadow,
        shape = RoundedCornerShape(22.dp),
        contentDescription = tr("Next stage: $title", "Prochaine étape : $title"),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 16.dp, top = if (compact) 12.dp else 16.dp, bottom = if (compact) 12.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tr("Your coach · next stage", "Ton coach · prochaine étape"), style = ArcadeType.Label, color = Color.White.copy(alpha = 0.85f))
                Text(title, style = ArcadeType.Title, color = Color.White)
                if (!compact) {
                    Text(
                        coachReason(stage, world),
                        style = ArcadeType.BodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
            Box(
                Modifier
                    .size(if (compact) 48.dp else 56.dp)
                    .drawBehind {
                        drawCircle(colors.shadow, radius = size.minDimension / 2, center = center + Offset(0f, 5.dp.toPx()))
                        drawCircle(Color.White, radius = size.minDimension / 2)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Play, contentDescription = null, tint = colors.face, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun coachReason(stage: Stage, world: World): String = when {
    world.number == 1 && stage == world.stages.first() ->
        tr("We start with the basics, right on the board.", "On commence par les bases, directement sur l'échiquier.")
    stage.kind == StageKind.BOSS -> {
        val elo = formatNumber(world.bossElo)
        tr(
            "Win ${Curriculum.BOSS_WINS} games out of ${Curriculum.BOSS_GAMES} against Stockfish $elo to open the next world.",
            "Gagne ${Curriculum.BOSS_WINS} parties sur ${Curriculum.BOSS_GAMES} contre Stockfish $elo pour ouvrir le monde suivant.",
        )
    }
    stage.kind == StageKind.GAME -> tr(
        "Beat Stockfish once: the world's boss comes next.",
        "Bats Stockfish une fois : le boss du monde arrive ensuite.",
    )
    stage.kind == StageKind.MASTERY -> tr(
        "The world's test: ${Curriculum.MASTERY_PASS} of ${stage.steps} positions at the first try.",
        "Le contrôle du monde : ${Curriculum.MASTERY_PASS} positions sur ${stage.steps} du premier coup.",
    )
    stage.kind == StageKind.REVIEW -> tr(
        "Your mistakes from world ${world.number}, to replay until you master them.",
        "Tes erreurs du monde ${world.number}, à rejouer jusqu'à les maîtriser.",
    )
    stage.kind == StageKind.PRACTICE ->
        tr("Over to you: ${stage.steps} positions to solve.", "À toi de trouver : ${stage.steps} positions.")
    else -> {
        val worldTitle = world.title(LocalLanguage.current)
        tr("World ${world.number} · $worldTitle", "Monde ${world.number} · $worldTitle")
    }
}

/** Today's plan: a few tasks, each one tap away. */
@Composable
private fun TodayCard(plan: DailyPlan, onTask: (TaskKind) -> Unit) {
    val day = LocalJourneyPalette.current
    Row(
        Modifier
            .appear(1)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(day.raised)
            .testTag("today")
            .semantics { stateDescription = plan.tasks.joinToString(" ") { "${it.kind}:${it.done}/${it.target}" } }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(AppIcons.Calendar, contentDescription = null, tint = day.accent, modifier = Modifier.size(18.dp))
        if (plan.isComplete) {
            Text(tr("Today: all done!", "Aujourd'hui : tout est fait !"), style = ArcadeType.Label, color = day.green, modifier = Modifier.weight(1f))
            Icon(AppIcons.Check, contentDescription = null, tint = day.green, modifier = Modifier.size(18.dp))
        } else {
            // The title gives way to the tasks when there are four of them.
            if (plan.tasks.size <= 3) {
                Text(tr("Today", "Aujourd'hui"), style = ArcadeType.Label, color = day.ink, maxLines = 1)
                Spacer(Modifier.width(2.dp))
            }
            for (task in plan.tasks) {
                TaskPill(task, Modifier.weight(1f), onClick = { onTask(task.kind) })
            }
        }
    }
}

/** One task of the day: the icon of the tab where it is done, and how far it is. */
@Composable
private fun TaskPill(task: DailyTask, modifier: Modifier, onClick: () -> Unit) {
    val day = LocalJourneyPalette.current
    val icon = when (task.kind) {
        TaskKind.STAGE -> AppIcons.Map
        TaskKind.REVIEWS -> AppIcons.Review
        TaskKind.PUZZLES -> AppIcons.Target
        TaskKind.GAME -> AppIcons.Board
    }
    val count = "${formatNumber(minOf(task.done, task.target))}/${formatNumber(task.target)}"
    val description = when (task.kind) {
        TaskKind.STAGE -> tr("Journey stages: $count", "Étapes du parcours : $count")
        TaskKind.REVIEWS -> tr("Mistakes to review: $count", "Erreurs à revoir : $count")
        TaskKind.PUZZLES -> tr("Puzzles: $count", "Puzzles : $count")
        TaskKind.GAME -> tr("Rated games: $count", "Parties classées : $count")
    }
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .height(34.dp)
            .clip(shape)
            .background(if (task.isDone) day.raised else day.todo)
            .clickable(onClick = onClick)
            .semanticsLabel(description)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            if (task.isDone) AppIcons.Check else icon,
            contentDescription = null,
            tint = if (task.isDone) day.green else day.accent,
            modifier = Modifier.size(15.dp),
        )
        Text(count, style = ArcadeType.Label, color = if (task.isDone) day.green else day.ink, maxLines = 1)
    }
}

/** An island beside the path: its [piece], the middle of its ground at ([x], [y]), [width] wide. */
private data class SceneSpot(val piece: ArtPiece, val x: Dp, val y: Dp, val width: Dp)

/**
 * Where a world's islands float: beside every few stages, on the side the path
 * leaves free, away from the labels of the stages that have one ([labelled]).
 */
private fun sceneSpots(
    world: World,
    width: Dp,
    amplitude: Dp,
    centerX: (Int) -> Dp,
    centerY: (Int) -> Dp,
    labelled: (Stage) -> Boolean,
): List<SceneSpot> {
    val stages = world.stages
    val spots = mutableListOf<SceneSpot>()
    var i = 1
    while (i < stages.size - 1) {
        val near = (i - 1..i + 1).map { stages[it] }
        val swing = centerX(i) - width / 2
        if (near.none(labelled) && swing.value.let { kotlin.math.abs(it) } >= amplitude.value * 0.45f) {
            // Free side: away from the path, past the nodes around this one.
            val onLeft = swing > 0.dp
            val edge = if (onLeft) {
                (i - 1..i + 1).minOf { centerX(it) } - NodeHalf - 10.dp
            } else {
                (i - 1..i + 1).maxOf { centerX(it) } + NodeHalf + 10.dp
            }
            val free = if (onLeft) edge - 12.dp else width - 12.dp - edge
            if (free >= 84.dp) {
                val x = if (onLeft) (12.dp + edge) / 2 else (edge + width - 12.dp) / 2
                val piece = ArtPiece.entries[(world.number + spots.size * 2) % ArtPiece.entries.size]
                spots += SceneSpot(piece, x, centerY(i) + 22.dp, minOf(136.dp, free * 1.04f))
                i += 3
                continue
            }
        }
        i++
    }
    return spots
}

private val NodeSpacing = 92.dp

/** Half the widest node but the boss's. */
private val NodeHalf = 38.dp

/** From the foot of the landscape to the first stage, and under the last one. */
private val MapTop = 44.dp
private val MapBottom = 104.dp

/** A world's banner, in its colours (grey while the world is closed), kept at the top while its stages scroll. */
@Composable
private fun WorldHeader(world: World, progress: CourseProgress, dimmed: Boolean, sky: () -> Color, onChallenge: () -> Unit) {
    val day = LocalJourneyPalette.current
    val done = progress.completedIn(world)
    val colors = WorldColors.of(world.number)
    val face = if (dimmed) day.locked else colors.face
    val ink = if (dimmed) day.muted else Color.White
    Column(
        Modifier
            .fillMaxWidth()
            // The world's sky behind the banner, its clouds hanging over the map.
            .drawBehind { drawCloudEdge(sky()) }
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArcadeSurface(
            onClick = null,
            color = face,
            shadow = if (dimmed) day.lockedShadow else colors.shadow,
            shape = RoundedCornerShape(18.dp),
            depth = 4.dp,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(tr("World ${world.number}", "Monde ${world.number}"), style = ArcadeType.Label, color = ink.copy(alpha = 0.85f))
                        Text(world.title(LocalLanguage.current), style = ArcadeType.Title, color = ink)
                    }
                    Text("$done / ${world.stages.size}", style = ArcadeType.Label, color = ink)
                }
                ProgressBar(
                    done.toFloat() / world.stages.size,
                    color = if (dimmed) day.lockedInk else Color.White,
                    track = when {
                        !dimmed -> Color.White.copy(alpha = 0.3f)
                        day.isLight -> day.raised.copy(alpha = 0.7f)
                        else -> day.page
                    },
                )
            }
        }
        if (progress.canChallengeEarly(world)) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(15.dp))
                    .background(day.raised)
                    .clickable(onClick = onChallenge)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(AppIcons.Crown, contentDescription = null, tint = day.deep(colors), modifier = Modifier.size(16.dp))
                Text(
                    tr("Skip ahead: challenge the boss", "Prends de l'avance : défie le boss"),
                    style = ArcadeType.Label,
                    color = day.deep(colors),
                    maxLines = 1,
                )
            }
        }
    }
}

/** A world: its landscape, then its stages linked by a winding path, down to the next world's sky. */
@Composable
private fun StageMap(
    world: World,
    worldIndex: Int,
    panorama: Dp,
    progress: CourseProgress,
    nextOpponent: Int,
    scroll: JourneyScroll,
    time: State<Float>,
    step: WalkStep,
    onStage: (Stage) -> Unit,
) {
    val day = LocalJourneyPalette.current
    val stages = world.stages
    val height = panorama + MapTop + NodeSpacing * (stages.size - 1) + MapBottom
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val width = maxWidth
        val amplitude = (width * 0.24f).coerceAtMost(110.dp)
        fun centerX(i: Int): Dp = width / 2 + amplitude * sin(i * 0.9 + world.number * 1.3).toFloat()
        fun centerY(i: Int): Dp = panorama + MapTop + NodeSpacing * i

        val states = stages.map { progress.stateOf(it) }
        val pick = progress.currentStage
        val colors = WorldColors.of(world.number)
        val open = progress.isOpen(world)
        val sceneColors = remember(world.number, open, day) { sceneColors(world.number, open, day) }
        val density = LocalDensity.current
        val dp = density.density
        val spots = remember(world.number, width, pick?.id) {
            sceneSpots(world, width, amplitude, ::centerX, ::centerY) { stage ->
                stage.kind == StageKind.REVIEW || stage.kind == StageKind.GAME || stage.kind == StageKind.BOSS || stage == pick
            }
        }
        val islands = remember(spots, sceneColors, dp) {
            spots.map { vignette(world.number, it.piece, sceneColors, it.width.value / ISLAND_UNITS * dp, day) }
        }
        val nextSky = scroll.nextSky(worldIndex)
        val floating = remember(world.number, width, sceneColors, nextSky, spots, dp) {
            val body = height - panorama
            mapSky(world.number, sceneColors, dp, width.value, body.value, day, nextSky) { at ->
                stages.indices.any { i ->
                    val x = at.x - centerX(i).value
                    val y = at.y - (centerY(i) - panorama).value
                    // Its node, and its label or bubble beside it.
                    val labelled = stages[i] == pick || stages[i].kind == StageKind.REVIEW || stages[i].kind == StageKind.GAME || stages[i].kind == StageKind.BOSS
                    val beside = (x > 0) == (centerX(i) < width / 2)
                    x * x + y * y < 54f * 54f || labelled && beside && y > -50f && y < 74f
                } ||
                    spots.any { (Offset(it.x.value, (it.y - panorama).value - 24f) - at).getDistance() < it.width.value * 0.66f }
            }
        }

        // The player's piece: on its stage, or walking to it from the one just cleared.
        val pickIndex = stages.indexOf(pick)
        val cameFrom = step.from?.let(stages::indexOf) ?: -1
        val steps = step.steps
        val arrived by remember(step) { derivedStateOf { step.steps.value >= 1f } }
        val left by remember(step) { derivedStateOf { step.steps.value > 0f } }

        Landscape(
            number = world.number,
            colors = sceneColors,
            palette = day,
            time = time,
            width = with(density) { width.toPx() },
            height = with(density) { panorama.toPx() },
            scrolled = { scroll.under(worldIndex) },
            modifier = Modifier.fillMaxWidth().height(panorama),
        )
        Spacer(
            Modifier.fillMaxSize().clipToBounds().drawWithCache {
                val stroke = 12.dp.toPx()
                val segments = (0 until stages.size - 1).map { i ->
                    val a = Offset(centerX(i).toPx(), centerY(i).toPx())
                    val b = Offset(centerX(i + 1).toPx(), centerY(i + 1).toPx())
                    val midY = (a.y + b.y) / 2
                    Path().apply {
                        moveTo(a.x, a.y)
                        cubicTo(a.x, midY, b.x, midY, b.x, b.y)
                    }
                }
                val solid = Stroke(width = stroke, cap = StrokeCap.Round)
                val dotted = Stroke(
                    width = stroke * 0.8f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 17.dp.toPx())),
                )
                val walkedTone = if (day.isLight) lerp(day.page, colors.face, 0.34f) else lerp(day.page, colors.face, 0.5f)
                val measure = PathMeasure()
                val top = panorama.toPx()
                onDrawBehind {
                    translate(top = top) { drawArt(floating, time.value) }
                    segments.forEachIndexed { i, segment ->
                        val walked = states[i] == StageState.DONE && states[i + 1] != StageState.LOCKED
                        when {
                            i == cameFrom && steps.value < 1f -> {
                                drawPath(segment, day.path, style = dotted)
                                measure.setPath(segment, false)
                                val done = Path()
                                measure.getSegment(0f, measure.length * steps.value, done, true)
                                drawPath(done, walkedTone, style = solid)
                            }
                            walked -> drawPath(segment, walkedTone, style = solid)
                            else -> drawPath(segment, day.path, style = dotted)
                        }
                    }
                    spots.forEachIndexed { n, spot ->
                        val x = spot.x.toPx()
                        val y = spot.y.toPx()
                        val reach = spot.width.toPx()
                        if (scroll.shows(worldIndex, y - reach, y + reach * 0.5f)) {
                            // Each island floats at its own moment.
                            translate(x, y) { drawArt(islands[n], (time.value + n * 0.37f) % 1f) }
                        }
                    }
                }
            },
        )

        stages.forEachIndexed { i, stage ->
            val state = states[i]
            val current = state == StageState.CURRENT && stage == pick
            val picked = current && arrived
            val size = nodeSize(stage, picked)
            val cx = centerX(i)
            val cy = centerY(i)
            StageNode(
                stage = stage,
                state = state,
                picked = picked,
                current = current,
                hidesIcon = picked || i == cameFrom && !left,
                index = i,
                colors = colors,
                modifier = Modifier.offset(x = cx - size / 2, y = cy - size / 2),
                onClick = { onStage(stage) },
            )
            val onRight = cx < width / 2
            when {
                current -> if (picked) {
                    val room = (if (onRight) width - cx else cx) - size / 2 - 26.dp
                    CurrentBubble(
                        stage = stage,
                        index = i,
                        colors = colors,
                        narrow = room < 180.dp,
                        modifier = Modifier
                            .offset(
                                x = if (onRight) cx + size / 2 + 14.dp else 12.dp,
                                y = cy - 30.dp,
                            )
                            .width(room)
                            .popIn(),
                        pointerOnLeft = onRight,
                    )
                }
                stage.kind == StageKind.REVIEW || stage.kind == StageKind.BOSS || stage.kind == StageKind.GAME -> SideLabel(
                    title = kindLabel(stage.kind, LocalLanguage.current),
                    subtitle = if (stage.kind == StageKind.REVIEW) {
                        tr("Your mistakes", "Tes erreurs")
                    } else {
                        stockfishLabel(Curriculum.opponentFor(stage, nextOpponent))
                    },
                    color = if (open) day.deep(colors) else day.muted,
                    alignEnd = !onRight,
                    modifier = Modifier
                        .offset(
                            x = if (onRight) cx + size / 2 + 14.dp else 16.dp,
                            y = cy - 20.dp,
                        )
                        .width(if (onRight) width - cx - size / 2 - 30.dp else cx - size / 2 - 30.dp),
                )
            }
        }

        if (pickIndex >= 0) {
            Walker(
                piece = walker(world.number),
                steps = steps,
                burst = step.burst,
                time = time,
                from = cameFrom.takeIf { it >= 0 }?.let { centerX(it) to centerY(it) },
                to = centerX(pickIndex) to centerY(pickIndex),
                shade = colors.shadow,
            )
        }
    }
}

/**
 * The player's piece, in gold, standing on [to]; hopping along the path [from] the stage
 * before while [steps] goes to 1, then met by a [burst] of sparkles.
 */
@Composable
private fun Walker(
    piece: ArtPiece,
    steps: Animatable<Float, AnimationVector1D>,
    burst: Animatable<Float, AnimationVector1D>,
    time: State<Float>,
    from: Pair<Dp, Dp>?,
    to: Pair<Dp, Dp>,
    shade: Color,
) {
    val palette = LocalJourneyPalette.current
    Spacer(
        Modifier.fillMaxSize().drawWithCache {
            val figure = ArtBuilder(WALKER_HEIGHT.toPx() / 100f, 0f, 0f, ArtTones.of(WorldColors.of(1), palette)).apply { piece(piece, GoldTones) }.build()
            val spark = ArtBuilder(1.dp.toPx(), 0f, 0f, ArtTones.of(WorldColors.of(1), palette)).apply { sparkle(GoldTones.base, 0f, 0f, 9f) }.build()
            val b = Offset(to.first.toPx(), to.second.toPx())
            val a = from?.let { Offset(it.first.toPx(), it.second.toPx()) } ?: b
            val foot = 19.dp.toPx()
            onDrawBehind {
                val t = steps.value
                // The same curve as the path between the two stages.
                val u = 1f - t
                val x = a.x * (u * u * u + 3 * u * u * t) + b.x * (3 * u * t * t + t * t * t)
                val midY = (a.y + b.y) / 2
                val y = a.y * u * u * u + midY * 3 * u * t * (u + t) + b.y * t * t * t
                val hop = abs(sin(PI * WALK_HOPS * t)).toFloat()
                val breath = if (t >= 1f) wave(time.value, 9) else 0f
                val shadow = 17.dp.toPx() * (1f - 0.35f * hop)
                drawOval(shade, topLeft = Offset(x - shadow, y + foot - shadow * 0.26f), size = Size(shadow * 2, shadow * 0.52f))
                val lift = 20.dp.toPx() * hop
                withTransform({
                    translate(x, y + foot - lift)
                    scale(1f - 0.012f * breath, 1f + 0.022f * breath + 0.05f * hop, Offset.Zero)
                }) { drawArt(figure, 0f) }
                val p = burst.value
                if (p < 1f) {
                    for (i in 0 until BURST_SPARKS) {
                        val angle = 2 * PI * i / BURST_SPARKS - PI / 2
                        val far = (30f + 44f * p) * density
                        withTransform({
                            translate(b.x + (cos(angle) * far).toFloat(), b.y + (sin(angle) * far).toFloat())
                            val size = (1f - p) * if (i % 2 == 0) 1f else 0.6f
                            scale(size, size, Offset.Zero)
                        }) { drawArt(spark, 0f) }
                    }
                }
            }
        },
    )
}

private val WALKER_HEIGHT = 60.dp

/** Width of an island, in the units it is drawn in. */
private const val ISLAND_UNITS = 116f

/** Letters past which a stage's title is long for a narrow bubble. */
private const val LONG_TITLE = 22

private const val WALK_DELAY_MS = 500L
private const val WALK_MS = 1_100

/** The map arrives a little after the piece, which stays in sight under the title. */
private const val FOLLOW_LAG_MS = 500
private const val WALK_HOPS = 3
private const val BURST_MS = 650
private const val BURST_SPARKS = 10

private fun nodeSize(stage: Stage, picked: Boolean): Dp = when {
    stage.kind == StageKind.BOSS -> 80.dp
    picked -> 76.dp
    else -> 60.dp
}

private fun kindIcon(kind: StageKind): ImageVector = when (kind) {
    StageKind.LESSON -> AppIcons.Book
    StageKind.PRACTICE -> AppIcons.Target
    StageKind.MASTERY -> AppIcons.Star
    StageKind.REVIEW -> AppIcons.Review
    StageKind.GAME -> AppIcons.Engine
    StageKind.BOSS -> AppIcons.Crown
}

fun kindLabel(kind: StageKind, language: Language): String = when (kind) {
    StageKind.LESSON -> language.pick("Lesson", "Leçon")
    StageKind.PRACTICE -> language.pick("Practice", "Exercices")
    StageKind.MASTERY -> language.pick("Test", "Contrôle")
    StageKind.REVIEW -> language.pick("Review", "Révision")
    StageKind.GAME -> language.pick("Game", "Partie")
    StageKind.BOSS -> "Boss"
}

/** "Stockfish 1,950"; the strongest level says so. */
@Composable
private fun stockfishLabel(elo: Int): String {
    val number = formatNumber(elo)
    return if (EngineSettings.isFullStrength(elo)) tr("Stockfish $number · max", "Stockfish $number · max") else "Stockfish $number"
}

@Composable
private fun StageNode(
    stage: Stage,
    state: StageState,
    picked: Boolean,
    current: Boolean,
    hidesIcon: Boolean,
    index: Int,
    colors: WorldColors,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val day = LocalJourneyPalette.current
    val size = nodeSize(stage, picked)
    val isBoss = stage.kind == StageKind.BOSS
    val shape = if (isBoss) RoundedCornerShape(26.dp) else CircleShape
    // Done and next in the world's colour, open in its soft tint, locked in grey.
    val (face, shadow, ink) = when (state) {
        StageState.DONE -> Triple(colors.face, colors.shadow, Color.White)
        StageState.CURRENT -> if (picked) {
            Triple(colors.face, colors.shadow, Color.White)
        } else {
            Triple(day.tint(colors), day.tintShadow(colors), day.deep(colors))
        }
        StageState.LOCKED -> Triple(day.locked, day.lockedShadow, if (isBoss) day.muted else day.lockedInk)
    }
    val pulse = if (picked) {
        val transition = rememberInfiniteTransition(label = "pulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
            label = "pulse",
        ).value
    } else {
        -1f
    }
    val language = LocalLanguage.current
    val kind = "${kindLabel(stage.kind, language)} ${index + 1}"
    val title = stage.title(language)
    val label = when (state) {
        StageState.DONE -> tr("$kind: $title, done", "$kind : $title, terminée")
        StageState.CURRENT -> if (current) {
            tr("$kind: $title, up next", "$kind : $title, à faire maintenant")
        } else {
            tr("$kind: $title, open", "$kind : $title, ouverte")
        }
        StageState.LOCKED -> tr("$kind: $title, locked", "$kind : $title, verrouillée")
    }
    val depth = if (picked || isBoss) 7.dp else 6.dp
    Box(modifier.size(width = size, height = size + depth).popOn(state to picked)) {
        if (pulse >= 0f) {
            Canvas(Modifier.size(size)) {
                val grow = 18.dp.toPx() * pulse
                drawCircle(
                    colors.face.copy(alpha = 0.35f * (1f - pulse)),
                    radius = this.size.minDimension / 2 + grow,
                    center = center,
                )
            }
        }
        ArcadeSurface(
            onClick = onClick,
            color = face,
            shadow = shadow,
            shape = shape,
            depth = depth,
            contentDescription = label,
        ) {
            Box(
                Modifier.size(size).drawBehind {
                    if (state == StageState.LOCKED) return@drawBehind
                    // A gleam along the upper left edge.
                    val inset = 7.dp.toPx()
                    val gleam = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    val tone = Color.White.copy(alpha = if (face == colors.face) 0.34f else 0.5f)
                    if (isBoss) {
                        drawArc(tone, 190f, 50f, false, Offset(inset, inset), Size(38.dp.toPx(), 38.dp.toPx()), style = gleam)
                    } else {
                        drawArc(tone, 196f, 58f, false, Offset(inset, inset), Size(this.size.width - inset * 2, this.size.height - inset * 2), style = gleam)
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                // The player's piece stands there instead.
                if (!hidesIcon) {
                    Icon(
                        if (state == StageState.DONE && !isBoss) AppIcons.Check else kindIcon(stage.kind),
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(if (isBoss) 32.dp else 26.dp),
                    )
                }
            }
        }
    }
}

/** The name of the stage up next, beside it; its length too, unless the bubble is [narrow]. */
@Composable
private fun CurrentBubble(
    stage: Stage,
    index: Int,
    colors: WorldColors,
    narrow: Boolean,
    modifier: Modifier,
    pointerOnLeft: Boolean,
) {
    val day = LocalJourneyPalette.current
    // Floats gently by its stage.
    val bob by rememberInfiniteTransition(label = "bubble").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_600, easing = LinearEasing)),
        label = "bob",
    )
    Box(modifier.graphicsLayer { translationY = sin(2 * PI * bob).toFloat() * 3.dp.toPx() }) {
        Column(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val s = 14.dp.toPx()
                    val x = if (pointerOnLeft) 0f else size.width
                    val path = Path().apply {
                        moveTo(x, 22.dp.toPx())
                        lineTo(x + if (pointerOnLeft) -s / 1.6f else s / 1.6f, 30.dp.toPx())
                        lineTo(x, 38.dp.toPx())
                        close()
                    }
                    drawPath(path, day.tint(colors))
                }
                .clip(RoundedCornerShape(16.dp))
                .background(day.tint(colors))
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val detail = when (stage.kind) {
                StageKind.BOSS -> tr("Match against Stockfish", "Match contre Stockfish")
                StageKind.GAME -> tr("Game against Stockfish", "Partie contre Stockfish")
                StageKind.MASTERY -> tr("${stage.steps} positions", "${stage.steps} positions")
                else -> tr("${stage.steps} steps", "${stage.steps} étapes")
            }
            val place = "${kindLabel(stage.kind, LocalLanguage.current)} ${index + 1}"
            Text(if (narrow) place else "$place · $detail", style = ArcadeType.Label, color = day.deep(colors))
            val title = stage.title(LocalLanguage.current)
            // A long title keeps to a few lines in the text font, narrower.
            Text(title, style = if (narrow && title.length > LONG_TITLE) ArcadeType.Strong else ArcadeType.TitleSmall, color = day.ink)
        }
    }
}

@Composable
private fun SideLabel(title: String, subtitle: String, color: Color, alignEnd: Boolean, modifier: Modifier) {
    val day = LocalJourneyPalette.current
    Column(
        modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(title, style = ArcadeType.Label, color = color)
        Text(subtitle, style = ArcadeType.BodySmall, color = day.muted)
    }
}

/** Details of a stage, at the bottom of the screen. */
@Composable
private fun StageSheet(stage: Stage?, profile: PlayerProfile, onClose: () -> Unit, onStart: (Stage) -> Unit) {
    val day = LocalJourneyPalette.current
    val progress = profile.progress
    var shown by remember { mutableStateOf<Stage?>(null) }
    if (stage != null) shown = stage
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = stage != null, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(day.scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
            )
        }
        AnimatedVisibility(
            visible = stage != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val s = shown ?: return@AnimatedVisibility
            val world = Curriculum.worldOf(s)
            val index = world.stages.indexOf(s)
            val state = progress.stateOf(s)
            val early = s.kind == StageKind.BOSS && state == StageState.LOCKED && progress.canChallengeEarly(world)
            val colors = WorldColors.of(world.number)
            Column(
                Modifier
                    .fillMaxWidth()
                    .testTag("stage-sheet")
                    .semantics { stateDescription = "${s.id}:$state${if (early) ":early" else ""}" }
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(day.sheet)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(day.locked),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(if (s.kind == StageKind.BOSS) RoundedCornerShape(18.dp) else CircleShape)
                            .background(
                                when (state) {
                                    StageState.CURRENT -> colors.face
                                    StageState.DONE -> day.tint(colors)
                                    StageState.LOCKED -> day.locked
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            kindIcon(s.kind),
                            contentDescription = null,
                            tint = when (state) {
                                StageState.CURRENT -> Color.White
                                StageState.DONE -> day.deep(colors)
                                StageState.LOCKED -> day.muted
                            },
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            run {
                                val kind = "${kindLabel(s.kind, LocalLanguage.current)} ${index + 1}"
                                tr("World ${world.number} · $kind", "Monde ${world.number} · $kind")
                            },
                            style = ArcadeType.Label,
                            color = day.deep(colors),
                        )
                        Text(s.title(LocalLanguage.current), style = ArcadeType.Title, color = day.ink)
                    }
                }
                Text(
                    when (s.kind) {
                        StageKind.LESSON -> tr(
                            "${s.steps} guided positions: the coach shows you, then you play the move.",
                            "${s.steps} positions guidées : le coach te montre, puis tu joues le coup.",
                        )
                        StageKind.PRACTICE -> tr(
                            "${s.steps} positions to solve on your own. Only those found at the first try count.",
                            "${s.steps} positions à résoudre seul. Seules celles trouvées du premier coup comptent.",
                        )
                        StageKind.MASTERY -> tr(
                            "${s.steps} positions on the world's themes, without hints. Pass with ${Curriculum.MASTERY_PASS} found at the first try.",
                            "${s.steps} positions sur les thèmes du monde, sans indice. Réussi avec ${Curriculum.MASTERY_PASS} trouvées du premier coup.",
                        )
                        StageKind.GAME -> {
                            val elo = formatNumber(Curriculum.opponentFor(s, profile.rating.nextOpponent))
                            tr(
                                "A real game against Stockfish $elo, rated. One win clears the stage.",
                                "Une vraie partie classée contre Stockfish $elo. Une victoire valide l'étape.",
                            )
                        }
                        StageKind.REVIEW -> tr(
                            "The positions you got wrong, until the right move becomes a reflex.",
                            "Les positions où tu t'es trompé, jusqu'à ce que le bon coup devienne un réflexe.",
                        )
                        StageKind.BOSS -> {
                            val elo = formatNumber(world.bossElo)
                            val wins = Curriculum.BOSS_WINS
                            val games = Curriculum.BOSS_GAMES
                            val match = profile.bossMatches[s.id]
                            when {
                                match != null -> tr(
                                    "Match in progress against Stockfish $elo: ${match.wins} of $wins wins, game ${match.nextGame} of $games next.",
                                    "Match en cours contre Stockfish $elo : ${match.wins} victoire${if (match.wins > 1) "s" else ""} sur $wins, partie ${match.nextGame} sur $games ensuite.",
                                )
                                early -> tr(
                                    "Skip ahead: win $wins games out of $games against Stockfish $elo to open world ${world.number} now.",
                                    "Prends de l'avance : gagne $wins parties sur $games contre Stockfish $elo pour ouvrir le monde ${world.number} tout de suite.",
                                )
                                else -> tr(
                                    "A match against Stockfish $elo: win $wins games out of $games, colours alternating, to open the next world.",
                                    "Un match contre Stockfish $elo : gagne $wins parties sur $games, en alternant les couleurs, pour ouvrir le monde suivant.",
                                )
                            }
                        }
                    },
                    style = ArcadeType.Body,
                    color = day.inkSoft,
                )
                if (state == StageState.LOCKED && !early) {
                    val all = Curriculum.allStages
                    val blocker = all.subList(0, all.indexOf(s)).lastOrNull { it.id !in progress.completed }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(day.well)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(AppIcons.Lock, contentDescription = null, tint = day.muted, modifier = Modifier.size(20.dp))
                        Text(
                            if (blocker != null) {
                                val blockerTitle = blocker.title(LocalLanguage.current)
                                tr("Opens after “$blockerTitle”.", "S'ouvre après « $blockerTitle ».")
                            } else {
                                tr("Locked", "Verrouillée")
                            },
                            style = ArcadeType.BodySmall,
                            color = day.muted,
                        )
                    }
                    if (progress.canChallengeEarly(world)) {
                        QuietButton(
                            tr("Skip ahead: challenge the boss", "Prends de l'avance : défie le boss"),
                            onClick = { onStart(world.boss) },
                            icon = AppIcons.Crown,
                            modifier = Modifier.fillMaxWidth(),
                            color = day.tint(colors),
                            contentColor = day.deep(colors),
                        )
                    }
                } else {
                    ArcadeButton(
                        text = when {
                            state == StageState.DONE -> tr("Replay", "Rejouer")
                            s.kind == StageKind.LESSON -> tr("Start the lesson", "Commencer la leçon")
                            s.kind == StageKind.PRACTICE -> tr("Start", "Commencer")
                            s.kind == StageKind.REVIEW -> tr("Review", "Réviser")
                            s.kind == StageKind.MASTERY -> tr("Take the test", "Passer le contrôle")
                            s.kind == StageKind.GAME -> tr("Play", "Jouer")
                            profile.bossMatches[s.id] != null -> tr("Next game", "Partie suivante")
                            else -> tr("Challenge the boss", "Défier le boss")
                        },
                        onClick = { onStart(s) },
                        icon = if (state == StageState.DONE) AppIcons.Restart else AppIcons.Play,
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.face,
                        shadow = colors.shadow,
                        contentColor = Color.White,
                    )
                }
                Spacer(Modifier.height(0.dp))
            }
        }
    }
}
