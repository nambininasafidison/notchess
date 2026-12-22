package app.notchess.ui.journey

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import app.notchess.ui.components.popOn
import app.notchess.ui.components.semanticsLabel
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.JourneyPalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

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
) {
    CompositionLocalProvider(LocalJourneyPalette provides palette) {
        Journey(profile, plan, onStartStage, onTask, onOpenHistory)
    }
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
) {
    val day = LocalJourneyPalette.current
    val progress = profile.progress
    val current = progress.currentStage
    var openStage by remember { mutableStateOf<Stage?>(null) }
    val density = LocalDensity.current

    // Opens the map on the current stage, a little below the world's title: from the
    // start (no scroll while the screen slides in), then on every change of stage.
    val anchor = remember(current?.id) {
        val stage = current ?: return@remember 0 to 0
        val world = Curriculum.worldOf(stage)
        val index = Curriculum.worlds.indexOf(world)
        val nodeY = MapTop + NodeSpacing * world.stages.indexOf(stage)
        val offset = with(density) { (nodeY - 200.dp).roundToPx() }
        if (offset > 0) 2 * index + 1 to offset else 2 * index to 0
    }
    val listState = rememberLazyListState(anchor.first, anchor.second)
    var anchoredOn by remember { mutableStateOf(current?.id) }
    LaunchedEffect(current?.id) {
        if (anchoredOn == current?.id) return@LaunchedEffect
        anchoredOn = current?.id
        listState.scrollToItem(anchor.first, anchor.second)
    }

    if (day.isLight) PlatformLightSystemBars()
    BoxWithConstraints(Modifier.fillMaxSize().background(day.page)) {
        // On a short screen, the cards leave more room to the map.
        val compact = maxHeight < 620.dp
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Header(profile, onOpenHistory)
            if (plan != null && plan.tasks.isNotEmpty()) TodayCard(plan, onTask)
            if (current != null) {
                NextStepCard(current, Curriculum.worldOf(current), compact, onStart = { onStartStage(current) })
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                for (world in Curriculum.worlds) {
                    val dimmed = !progress.isOpen(world)
                    stickyHeader(key = "title-${world.number}") {
                        WorldHeader(world, progress, dimmed, onChallenge = { openStage = world.boss })
                    }
                    item(key = "map-${world.number}") {
                        StageMap(world, progress, profile.rating.nextOpponent, onStage = { openStage = it })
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
                color = day.muted,
            )
        }
        if (profile.reviewsDue > 0) {
            val due = formatNumber(profile.reviewsDue)
            Chip(
                tr("$due to review", "$due à réviser"),
                color = day.surface,
                contentColor = day.ink,
                dot = Arcade.Coral,
            )
        }
        RoundIconButton(
            AppIcons.Crown,
            tr("History: the world champions", "Histoire : les champions du monde"),
            onOpenHistory,
            color = day.surface,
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
            .background(day.surface)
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
            .background(if (task.isDone) day.surface else day.raised)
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

/** Stars on the dark page, per world. */
private const val STARS = 22

/** Floating tiles on the map, per stage. */
private const val TILES_PER_STAGE = 2

/** One loop of the scenes' float and twinkle. */
private const val SCENE_LOOP_MS = 6_000

/** An illustration beside the path: its [piece], standing on ([x], [y]), [height] tall. */
private data class SceneSpot(val piece: ScenePiece, val x: Dp, val y: Dp, val height: Dp)

/**
 * Where a world's illustrations stand: beside every few stages, on the side the path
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
                val height = minOf(76.dp, free * 0.62f)
                val piece = ScenePiece.entries[(world.number + spots.size * 2) % ScenePiece.entries.size]
                spots += SceneSpot(piece, x, centerY(i) + 26.dp, height)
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
private val MapTop = 46.dp

/** A world's banner, in its colours (grey while the world is closed), kept at the top while its stages scroll. */
@Composable
private fun WorldHeader(world: World, progress: CourseProgress, dimmed: Boolean, onChallenge: () -> Unit) {
    val day = LocalJourneyPalette.current
    val done = progress.completedIn(world)
    val colors = WorldColors.of(world.number)
    val face = if (dimmed) day.locked else colors.face
    val ink = if (dimmed) day.muted else Color.White
    Column(
        Modifier
            .fillMaxWidth()
            // The page under the banner, fading out below it over the stages.
            .background(day.page)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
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
                        day.isLight -> day.raised.copy(alpha = 0.6f)
                        else -> day.page
                    },
                )
            }
        }
        if (progress.canChallengeEarly(world)) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(15.dp))
                    .background(day.tint(colors))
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

/** A world's stages, linked by a winding path. */
@Composable
private fun StageMap(world: World, progress: CourseProgress, nextOpponent: Int, onStage: (Stage) -> Unit) {
    val day = LocalJourneyPalette.current
    val stages = world.stages
    val height = MapTop + NodeSpacing * (stages.size - 1) + 70.dp
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val width = maxWidth
        val amplitude = (width * 0.24f).coerceAtMost(110.dp)
        fun centerX(i: Int): Dp = width / 2 + amplitude * sin(i * 0.9 + world.number * 1.3).toFloat()
        fun centerY(i: Int): Dp = MapTop + NodeSpacing * i

        val states = stages.map { progress.stateOf(it) }
        val pick = progress.currentStage
        val colors = WorldColors.of(world.number)
        val open = progress.isOpen(world)
        val scenes = remember(world.number, width, pick?.id) {
            sceneSpots(world, width, amplitude, ::centerX, ::centerY) { stage ->
                stage.kind == StageKind.REVIEW || stage.kind == StageKind.GAME || stage.kind == StageKind.BOSS || stage == pick
            }
        }
        val sceneColors = remember(world.number, day) { SceneColors(colors, day) }
        // One clock for the scenes and the stars: read while drawing only.
        val time by rememberInfiniteTransition(label = "scenery").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SCENE_LOOP_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "time",
        )

        Canvas(Modifier.fillMaxSize()) {
            // On the dark page, a few stars.
            if (!day.isLight) {
                val stars = Random(world.number)
                repeat(STARS) {
                    val twinkle = (sin(2 * PI * (time * 3 + stars.nextFloat())).toFloat() + 1f) / 2f
                    drawCircle(
                        Color.White.copy(alpha = 0.04f + twinkle * (0.06f + stars.nextFloat() * 0.12f)),
                        radius = (1f + stars.nextFloat() * 1.4f) * density,
                        center = Offset(stars.nextFloat() * size.width, stars.nextFloat() * size.height),
                    )
                }
            }
            // Tiles float everywhere but on the path and its nodes.
            val nodeRadius = 48.dp.toPx()
            drawFloatingTiles(TILES_PER_STAGE * stages.size, world.number * 31, sceneColors, time) { at ->
                stages.indices.any { i -> (Offset(centerX(i).toPx(), centerY(i).toPx()) - at).getDistance() < nodeRadius } ||
                    scenes.any { (Offset(it.x.toPx(), it.y.toPx() - it.height.toPx() * 0.4f) - at).getDistance() < it.height.toPx() * 0.95f }
            }
            scenes.forEachIndexed { n, scene ->
                drawScene(scene.piece, scene.x.toPx(), scene.y.toPx(), scene.height.toPx(), sceneColors, time, phase = n * 0.37f)
            }
            val stroke = 10.dp.toPx()
            for (i in 0 until stages.size - 1) {
                val a = Offset(centerX(i).toPx(), centerY(i).toPx())
                val b = Offset(centerX(i + 1).toPx(), centerY(i + 1).toPx())
                val midY = (a.y + b.y) / 2
                val path = Path().apply {
                    moveTo(a.x, a.y)
                    cubicTo(a.x, midY, b.x, midY, b.x, b.y)
                }
                val walked = states[i] == StageState.DONE && states[i + 1] != StageState.LOCKED
                if (walked) {
                    drawPath(path, colors.face.copy(alpha = 0.3f), style = Stroke(width = stroke, cap = StrokeCap.Round))
                } else {
                    drawPath(
                        path,
                        day.path,
                        style = Stroke(
                            width = stroke,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 16.dp.toPx())),
                        ),
                    )
                }
            }
        }

        stages.forEachIndexed { i, stage ->
            val state = states[i]
            val picked = state == StageState.CURRENT && stage == pick
            val size = nodeSize(stage, picked)
            val cx = centerX(i)
            val cy = centerY(i)
            StageNode(
                stage = stage,
                state = state,
                picked = picked,
                index = i,
                colors = colors,
                modifier = Modifier.offset(x = cx - size / 2, y = cy - size / 2),
                onClick = { onStage(stage) },
            )
            val onRight = cx < width / 2
            when {
                picked -> CurrentBubble(
                    stage = stage,
                    index = i,
                    colors = colors,
                    modifier = Modifier
                        .offset(
                            x = if (onRight) cx + size / 2 + 16.dp else 16.dp,
                            y = cy - 30.dp,
                        )
                        .width(if (onRight) width - cx - size / 2 - 32.dp else cx - size / 2 - 32.dp),
                    pointerOnLeft = onRight,
                )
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
    }
}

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
        StageState.CURRENT -> if (picked) {
            tr("$kind: $title, up next", "$kind : $title, à faire maintenant")
        } else {
            tr("$kind: $title, open", "$kind : $title, ouverte")
        }
        StageState.LOCKED -> tr("$kind: $title, locked", "$kind : $title, verrouillée")
    }
    val depth = if (picked || isBoss) 7.dp else 6.dp
    Box(modifier.size(width = size, height = size + depth).popOn(state)) {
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
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                val icon = if (state == StageState.DONE && !isBoss) AppIcons.Check else kindIcon(stage.kind)
                Icon(
                    icon,
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(if (picked || isBoss) 32.dp else 26.dp),
                )
            }
        }
    }
}

@Composable
private fun CurrentBubble(stage: Stage, index: Int, colors: WorldColors, modifier: Modifier, pointerOnLeft: Boolean) {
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val detail = when (stage.kind) {
                StageKind.BOSS -> tr("Match against Stockfish", "Match contre Stockfish")
                StageKind.GAME -> tr("Game against Stockfish", "Partie contre Stockfish")
                StageKind.MASTERY -> tr("${stage.steps} positions", "${stage.steps} positions")
                else -> tr("${stage.steps} steps", "${stage.steps} étapes")
            }
            Text("${kindLabel(stage.kind, LocalLanguage.current)} ${index + 1} · $detail", style = ArcadeType.Label, color = day.deep(colors))
            Text(stage.title(LocalLanguage.current), style = ArcadeType.TitleSmall, color = day.ink)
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
