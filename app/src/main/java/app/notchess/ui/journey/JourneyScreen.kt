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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import app.notchess.ui.PlayerProfile
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.ArcadeSurface
import app.notchess.ui.components.Chip
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.components.semanticsLabel
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import kotlin.math.sin

/**
 * The main screen: today's plan, the next stage, and the arcade journey, world after
 * world. [onStartStage] opens a stage (a boss game for a boss, also one challenged early).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun JourneyScreen(
    profile: PlayerProfile,
    plan: DailyPlan? = null,
    onStartStage: (Stage) -> Unit = {},
    onTask: (TaskKind) -> Unit = {},
    onOpenHistory: () -> Unit = {},
) {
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
        val offset = with(density) { (nodeY - 150.dp).roundToPx() }
        if (offset > 0) 2 * index + 1 to offset else 2 * index to 0
    }
    val listState = rememberLazyListState(anchor.first, anchor.second)
    var anchoredOn by remember { mutableStateOf(current?.id) }
    LaunchedEffect(current?.id) {
        if (anchoredOn == current?.id) return@LaunchedEffect
        anchoredOn = current?.id
        listState.scrollToItem(anchor.first, anchor.second)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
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
                        Box(Modifier.graphicsLayer { alpha = if (dimmed) 0.6f else 1f }) {
                            StageMap(world, progress, profile.rating.nextOpponent, onStage = { openStage = it })
                        }
                    }
                }
                item {
                    Text(
                        tr(
                            "The last boss is Stockfish at full strength.",
                            "Le dernier boss est Stockfish à pleine puissance.",
                        ),
                        style = ArcadeType.Caption,
                        color = Arcade.Faint,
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
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(formatNumber(profile.elo), style = ArcadeType.Display, color = Arcade.Text)
            Text(
                when {
                    profile.isProvisional -> tr("Provisional Elo", "Elo provisoire")
                    else -> {
                        val games = formatNumber(profile.gamesPlayed)
                        tr("Elo · $games games", "Elo · $games parties")
                    }
                },
                style = ArcadeType.Caption,
                color = Arcade.Muted,
            )
        }
        if (profile.reviewsDue > 0) {
            val due = formatNumber(profile.reviewsDue)
            Chip(
                tr("$due to review", "$due à réviser"),
                color = Arcade.Surface,
                contentColor = Arcade.Text,
                dot = Arcade.Coral,
            )
        }
        RoundIconButton(AppIcons.Crown, tr("History: the world champions", "Histoire : les champions du monde"), onOpenHistory)
    }
}

@Composable
private fun NextStepCard(stage: Stage, world: World, compact: Boolean, onStart: () -> Unit) {
    val title = stage.title(LocalLanguage.current)
    ArcadeSurface(
        onClick = onStart,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = if (compact) 12.dp else 16.dp),
        color = Arcade.Cobalt,
        shadow = Arcade.CobaltShadow,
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
                Text(tr("Your coach · next stage", "Ton coach · prochaine étape"), style = ArcadeType.Label, color = Arcade.CobaltTint)
                Text(title, style = ArcadeType.Title, color = Arcade.Text)
                if (!compact) {
                    Text(
                        coachReason(stage, world),
                        style = ArcadeType.BodySmall,
                        color = Arcade.CobaltTint,
                    )
                }
            }
            Box(
                Modifier
                    .size(if (compact) 48.dp else 56.dp)
                    .drawBehind {
                        drawCircle(Arcade.CoralShadow, radius = size.minDimension / 2, center = center + Offset(0f, 5.dp.toPx()))
                        drawCircle(Arcade.Coral, radius = size.minDimension / 2)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Play, contentDescription = null, tint = Arcade.OnCoral, modifier = Modifier.size(24.dp))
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
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Arcade.Surface)
            .testTag("today")
            .semantics { stateDescription = plan.tasks.joinToString(" ") { "${it.kind}:${it.done}/${it.target}" } }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(AppIcons.Calendar, contentDescription = null, tint = Arcade.CobaltLight, modifier = Modifier.size(18.dp))
        if (plan.isComplete) {
            Text(tr("Today: all done!", "Aujourd'hui : tout est fait !"), style = ArcadeType.Label, color = Arcade.GreenLight, modifier = Modifier.weight(1f))
            Icon(AppIcons.Check, contentDescription = null, tint = Arcade.GreenLight, modifier = Modifier.size(18.dp))
        } else {
            // The title gives way to the tasks when there are four of them.
            if (plan.tasks.size <= 3) {
                Text(tr("Today", "Aujourd'hui"), style = ArcadeType.Label, color = Arcade.Text, maxLines = 1)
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
            .background(if (task.isDone) Arcade.Surface else Arcade.Surface2)
            .clickable(onClick = onClick)
            .semanticsLabel(description)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            if (task.isDone) AppIcons.Check else icon,
            contentDescription = null,
            tint = if (task.isDone) Arcade.GreenLight else Arcade.CobaltLight,
            modifier = Modifier.size(15.dp),
        )
        Text(count, style = ArcadeType.Label, color = if (task.isDone) Arcade.GreenLight else Arcade.Text, maxLines = 1)
    }
}

private val NodeSpacing = 92.dp
private val MapTop = 46.dp

@Composable
private fun WorldHeader(world: World, progress: CourseProgress, dimmed: Boolean, onChallenge: () -> Unit) {
    val done = progress.completedIn(world)
    Column(
        Modifier
            .fillMaxWidth()
            .background(Arcade.Background)
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().graphicsLayer { alpha = if (dimmed) 0.6f else 1f },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Text(tr("World ${world.number}", "Monde ${world.number}"), style = ArcadeType.Label, color = Arcade.CobaltLight)
                Text(world.title(LocalLanguage.current), style = ArcadeType.TitleSmall.copy(fontSize = ArcadeType.Title.fontSize * 0.95f), color = Arcade.Text, maxLines = 1)
            }
            Text("$done / ${world.stages.size}", style = ArcadeType.Caption, color = Arcade.Muted)
        }
        ProgressBar(done.toFloat() / world.stages.size, Modifier.graphicsLayer { alpha = if (dimmed) 0.6f else 1f })
        if (progress.canChallengeEarly(world)) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(15.dp))
                    .background(Arcade.CobaltDeep)
                    .clickable(onClick = onChallenge)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(AppIcons.Crown, contentDescription = null, tint = Arcade.CobaltLight, modifier = Modifier.size(16.dp))
                Text(
                    tr("Skip ahead: challenge the boss", "Prends de l'avance : défie le boss"),
                    style = ArcadeType.Label,
                    color = Arcade.CobaltTint,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A world's stages, linked by a winding path. */
@Composable
private fun StageMap(world: World, progress: CourseProgress, nextOpponent: Int, onStage: (Stage) -> Unit) {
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

        Canvas(Modifier.fillMaxSize()) {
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
                    drawPath(path, Arcade.Cobalt, style = Stroke(width = stroke, cap = StrokeCap.Round))
                } else {
                    drawPath(
                        path,
                        Arcade.PathIdle,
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
                modifier = Modifier.offset(x = cx - size / 2, y = cy - size / 2),
                onClick = { onStage(stage) },
            )
            val onRight = cx < width / 2
            when {
                picked -> CurrentBubble(
                    stage = stage,
                    index = i,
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
                    color = if (stage.kind == StageKind.REVIEW) Arcade.CoralLight else Arcade.CobaltLight,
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
private fun StageNode(stage: Stage, state: StageState, picked: Boolean, index: Int, modifier: Modifier, onClick: () -> Unit) {
    val size = nodeSize(stage, picked)
    val isBoss = stage.kind == StageKind.BOSS
    val shape = if (isBoss) RoundedCornerShape(26.dp) else CircleShape
    val (face, shadow, ink) = when (state) {
        StageState.DONE -> Triple(Arcade.Cobalt, Arcade.CobaltShadow, Color.White)
        StageState.CURRENT -> if (picked) {
            Triple(Arcade.Coral, Arcade.CoralShadow, Arcade.OnCoral)
        } else {
            Triple(Arcade.CoralNight, Arcade.CoralShadow, Arcade.CoralLight)
        }
        StageState.LOCKED -> when (stage.kind) {
            StageKind.REVIEW -> Triple(Arcade.CoralNight, Arcade.LockedShadow, Arcade.CoralLight)
            StageKind.BOSS -> Triple(Arcade.Surface2, Arcade.LockedShadow, Arcade.CobaltLight)
            else -> Triple(Arcade.Surface2, Arcade.LockedShadow, Arcade.Faint)
        }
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
    Box(modifier.size(width = size, height = size + depth)) {
        if (pulse >= 0f) {
            Canvas(Modifier.size(size)) {
                val grow = 18.dp.toPx() * pulse
                drawCircle(
                    Arcade.Coral.copy(alpha = 0.45f * (1f - pulse)),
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
private fun CurrentBubble(stage: Stage, index: Int, modifier: Modifier, pointerOnLeft: Boolean) {
    Box(modifier) {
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
                    drawPath(path, Arcade.Text)
                }
                .clip(RoundedCornerShape(16.dp))
                .background(Arcade.Text)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val detail = when (stage.kind) {
                StageKind.BOSS -> tr("Match against Stockfish", "Match contre Stockfish")
                StageKind.GAME -> tr("Game against Stockfish", "Partie contre Stockfish")
                StageKind.MASTERY -> tr("${stage.steps} positions", "${stage.steps} positions")
                else -> tr("${stage.steps} steps", "${stage.steps} étapes")
            }
            Text("${kindLabel(stage.kind, LocalLanguage.current)} ${index + 1} · $detail", style = ArcadeType.Label, color = Arcade.CoralShadow)
            Text(stage.title(LocalLanguage.current), style = ArcadeType.TitleSmall, color = Arcade.Ink)
        }
    }
}

@Composable
private fun SideLabel(title: String, subtitle: String, color: Color, alignEnd: Boolean, modifier: Modifier) {
    Column(
        modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(title, style = ArcadeType.Label, color = color)
        Text(subtitle, style = ArcadeType.BodySmall, color = Arcade.TextSoft)
    }
}

/** Details of a stage, at the bottom of the screen. */
@Composable
private fun StageSheet(stage: Stage?, profile: PlayerProfile, onClose: () -> Unit, onStart: (Stage) -> Unit) {
    val progress = profile.progress
    var shown by remember { mutableStateOf<Stage?>(null) }
    if (stage != null) shown = stage
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = stage != null, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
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
            Column(
                Modifier
                    .fillMaxWidth()
                    .testTag("stage-sheet")
                    .semantics { stateDescription = "${s.id}:$state${if (early) ":early" else ""}" }
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Arcade.Surface)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Arcade.Line),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(if (s.kind == StageKind.BOSS) RoundedCornerShape(18.dp) else CircleShape)
                            .background(if (state == StageState.CURRENT) Arcade.Coral else Arcade.Surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            kindIcon(s.kind),
                            contentDescription = null,
                            tint = if (state == StageState.CURRENT) Arcade.OnCoral else Arcade.CobaltLight,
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
                            color = Arcade.CobaltLight,
                        )
                        Text(s.title(LocalLanguage.current), style = ArcadeType.Title, color = Arcade.Text)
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
                    color = Arcade.TextSoft,
                )
                if (state == StageState.LOCKED && !early) {
                    val all = Curriculum.allStages
                    val blocker = all.subList(0, all.indexOf(s)).lastOrNull { it.id !in progress.completed }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Arcade.Surface2)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(AppIcons.Lock, contentDescription = null, tint = Arcade.Faint, modifier = Modifier.size(20.dp))
                        Text(
                            if (blocker != null) {
                                val blockerTitle = blocker.title(LocalLanguage.current)
                                tr("Opens after “$blockerTitle”.", "S'ouvre après « $blockerTitle ».")
                            } else {
                                tr("Locked", "Verrouillée")
                            },
                            style = ArcadeType.BodySmall,
                            color = Arcade.Muted,
                        )
                    }
                    if (progress.canChallengeEarly(world)) {
                        QuietButton(
                            tr("Skip ahead: challenge the boss", "Prends de l'avance : défie le boss"),
                            onClick = { onStart(world.boss) },
                            icon = AppIcons.Crown,
                            modifier = Modifier.fillMaxWidth(),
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
                    )
                }
                Spacer(Modifier.height(0.dp))
            }
        }
    }
}
