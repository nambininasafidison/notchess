package app.notchess.core.course

import app.notchess.core.LocalizedText
import app.notchess.core.Move
import app.notchess.core.PieceType
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares
import app.notchess.core.coach.EngineSettings
import app.notchess.core.coach.Score
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.SearchLimits
import app.notchess.core.engine.SearchRequest
import app.notchess.core.engine.SearchResult
import app.notchess.core.engine.UciEngine
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Checks every authored lesson: legal positions, playable lines, short texts in both
 * languages, reachable stars; and, with Stockfish, that each "find the move" answer
 * is really the best move and the only one (or listed in alsoAccepted).
 */
class LessonContentTest {
    @Test
    fun everyLessonStageHasItsContent() {
        val expected = Curriculum.allStages.filter { it.kind == StageKind.LESSON || it.id in Lessons.authoredPractice }
        val missing = expected.filter { Lessons.forStage(it.id) == null }.map { it.id }
        assertTrue(missing.isEmpty(), "stages without content: $missing")
    }

    @Test
    fun lessonsMatchTheirStages() {
        val problems = mutableListOf<String>()
        val ids = Lessons.all.map { it.stageId }
        ids.groupingBy { it }.eachCount().filter { it.value > 1 }.keys.forEach { problems += "$it: defined twice" }
        for (lesson in Lessons.all) {
            val stage = Curriculum.stage(lesson.stageId)
            if (stage == null) {
                problems += "${lesson.stageId}: no such stage"
                continue
            }
            if (stage.kind != StageKind.LESSON && stage.id !in Lessons.authoredPractice) problems += "${stage.id}: not a lesson stage"
            if (lesson.steps.size != stage.steps) problems += "${stage.id}: ${lesson.steps.size} steps, the journey says ${stage.steps}"
            lesson.steps.forEachIndexed { i, step -> problems += checkStep(step).map { "${stage.id} step ${i + 1}: $it" } }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun answersAreTheBestMoves() = runBlocking {
        val engine = startEngine() ?: return@runBlocking
        val problems = mutableListOf<String>()
        engine.use {
            for (lesson in Lessons.all + History.lessons) {
                lesson.steps.forEachIndexed { i, step ->
                    val where = "${lesson.stageId} step ${i + 1}"
                    // A clean hash for every step: its verdict must not depend on the steps checked before it.
                    engine.newGame()
                    when (step) {
                        // A quick search settles most steps; a doubtful one is searched again
                        // deeper before it counts as wrong (two threads do not always agree at depth 14).
                        is LessonStep.FindMove -> {
                            val quick = checkLine(engine, step, DEPTH)
                            val found = if (quick.isEmpty()) quick else checkLine(engine, step, DEEP_DEPTH)
                            problems += found.map { "$where: $it" }
                        }
                        is LessonStep.PlayOut -> {
                            val start = Position.fromFen(step.fen)
                            val needed = if (step.goal == PlayGoal.DRAW) -150 else 300
                            val value = evaluate(engine, start, DEPTH).takeIf { it >= needed } ?: evaluate(engine, start, DEEP_DEPTH)
                            if (value < needed) problems += "$where: ${step.goal} from a position worth $value for the player"
                        }
                        else -> Unit
                    }
                }
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    // ---- structure ----

    private fun checkStep(step: LessonStep): List<String> {
        val problems = mutableListOf<String>()
        val position = runCatching { Position.fromFen(step.fen) }.getOrElse { return listOf("bad FEN ${step.fen}: ${it.message}") }
        problems += checkPosition(position)
        fun text(label: String, t: LocalizedText?, maxLength: Int) {
            if (t == null) return
            if (t.english.isBlank() || t.french.isBlank()) problems += "$label: empty text"
            if (t.english.length > maxLength) problems += "$label too long in English (${t.english.length} > $maxLength): ${t.english}"
            if (t.french.length > maxLength) problems += "$label too long in French (${t.french.length} > $maxLength): ${t.french}"
        }
        when (step) {
            is LessonStep.Show -> {
                text("text", step.text, MAX_TEXT)
                step.arrows.forEach { if (!isMove(it)) problems += "bad arrow $it" }
                step.highlights.forEach { if (!isSquare(it)) problems += "bad square $it" }
            }
            is LessonStep.FindMove -> {
                text("prompt", step.prompt, MAX_PROMPT)
                text("explanation", step.explanation, MAX_TEXT)
                text("hint", step.hint, MAX_PROMPT)
                if (step.line.isEmpty()) problems += "empty line"
                if (position.legalMoves.isEmpty()) problems += "the game is already over"
                var p = position
                for ((k, uci) in step.line.withIndex()) {
                    val move = runCatching { Move.fromUci(uci) }.getOrNull()
                    if (move == null || !p.isLegal(move)) {
                        problems += "move ${k + 1} ($uci) is illegal in ${p.toFen()}"
                        break
                    }
                    p = p.play(move)
                }
                if (step.line.size % 2 == 0) problems += "the line ends on a reply: it must end on the player's move"
                for (uci in step.alsoAccepted) {
                    val move = runCatching { Move.fromUci(uci) }.getOrNull()
                    if (move == null || !position.isLegal(move)) problems += "alsoAccepted $uci is illegal"
                }
            }
            is LessonStep.Collect -> {
                text("prompt", step.prompt, MAX_PROMPT)
                step.targets.forEach { if (!isSquare(it)) problems += "bad star $it" }
                if (step.targets.any { position.pieceAt(it)?.side == position.sideToMove }) problems += "a star is under one of the player's pieces"
                if (problems.isEmpty() && !collectable(position, step.targets.map(Squares::parse).toSet(), step.maxMoves)) {
                    problems += "the stars can't all be taken in ${step.maxMoves} moves"
                }
            }
            is LessonStep.PlayOut -> {
                text("prompt", step.prompt, MAX_PROMPT)
                if (position.legalMoves.isEmpty()) problems += "the game is already over"
                if (step.engineElo !in 400..3200) problems += "engineElo ${step.engineElo}"
            }
        }
        return problems
    }

    private fun checkPosition(position: Position): List<String> {
        val problems = mutableListOf<String>()
        for (side in Side.entries) {
            val kings = (0 until 64).count { position.pieceAt(it)?.let { p -> p.type == PieceType.KING && p.side == side } == true }
            if (kings != 1) problems += "$kings ${side.name.lowercase()} kings"
        }
        if (problems.isNotEmpty()) return problems
        if (position.passTurn().inCheck) problems += "the side not to move is in check"
        val pawnOnEdge = (0 until 64).any { sq ->
            position.pieceAt(sq)?.type == PieceType.PAWN && (Squares.rank(sq) == 0 || Squares.rank(sq) == 7)
        }
        if (pawnOnEdge) problems += "a pawn on the first or last rank"
        return problems
    }

    /** Breadth-first search: can the stars all be taken, the other side never moving? */
    private fun collectable(start: Position, targets: Set<Int>, maxMoves: Int): Boolean =
        collectPath(start, targets, maxMoves) != null

    /** The shortest way to take all the stars, the other side never moving; null if none. */
    private fun collectPath(start: Position, targets: Set<Int>, maxMoves: Int): List<Move>? {
        data class State(val board: String, val left: Set<Int>)
        data class Node(val position: Position, val left: Set<Int>, val path: List<Move>)
        var frontier = listOf(Node(start, targets, emptyList()))
        val seen = HashSet<State>()
        repeat(maxMoves) {
            val next = mutableListOf<Node>()
            for (node in frontier) {
                for (move in node.position.legalMoves) {
                    val after = node.position.play(move)
                    if (after.inCheck) continue
                    val remaining = node.left - move.to
                    if (remaining.isEmpty()) return node.path + move
                    val back = after.passTurn()
                    if (seen.add(State(back.toFen().substringBefore(' '), remaining))) next += Node(back, remaining, node.path + move)
                }
            }
            frontier = next
        }
        return null
    }

    // ---- played through, as the app plays them ----

    @Test
    fun everyStepCanBeCompleted() {
        val problems = mutableListOf<String>()
        for (lesson in Lessons.all + History.lessons) {
            lesson.steps.forEachIndexed { i, step ->
                val where = "${lesson.stageId} step ${i + 1}"
                val session = LessonSession(Lesson(lesson.stageId, listOf(step)))
                when (step) {
                    is LessonStep.Show -> if (session.phase != StepPhase.WATCH) problems += "$where: a Show step opens in ${session.phase}"
                    is LessonStep.FindMove -> {
                        var moves = 0
                        while (session.phase == StepPhase.PLAY && moves++ < step.line.size) {
                            val move = checkNotNull(session.expected)
                            val answer = session.play(move)
                            if (answer !is LessonAnswer.Right && answer !is LessonAnswer.Solved) problems += "$where: ${move.uci} answered $answer"
                        }
                        if (session.phase != StepPhase.DONE) problems += "$where: the line ends in ${session.phase}"
                    }
                    is LessonStep.Collect -> {
                        val path = collectPath(Position.fromFen(step.fen), step.targets.map(Squares::parse).toSet(), step.maxMoves)
                        if (path == null) {
                            problems += "$where: the stars cannot all be taken"
                        } else {
                            path.forEach { session.play(it) }
                            if (session.phase != StepPhase.DONE) problems += "$where: ${path.joinToString(" ") { it.uci }} ends in ${session.phase}"
                        }
                    }
                    is LessonStep.PlayOut -> {
                        val game = session.playOut
                        if (game == null || session.phase != StepPhase.PLAY || !game.isPlayerTurn) problems += "$where: the play-out does not start on the player's move"
                    }
                }
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    // ---- engine ----

    private suspend fun startEngine(): ChessEngine? {
        val dir = File(System.getProperty("stockfish.dir") ?: "build/stockfish-host")
        val built = File(dir, "stockfish")
        val ready = built.canExecute() && dir.listFiles().orEmpty().any { it.name.endsWith(".nnue") }
        val command = when {
            ready -> built.path
            File(SYSTEM_STOCKFISH).canExecute() -> SYSTEM_STOCKFISH
            else -> null
        }
        if (command == null) {
            if (System.getenv("REQUIRE_STOCKFISH") == "1") fail("Stockfish is missing in $dir")
            println("LessonContentTest: no Stockfish, answers not checked")
            return null
        }
        return UciEngine.start(
            listOf(command),
            workingDir = if (ready) dir else null,
            options = mapOf("Threads" to "1", "Hash" to "64") + EngineSettings.analysis(LINES),
        )
    }

    /** Value of [score] for the side to move: centipawns, or ±(100000 − plies to mate). */
    private fun value(score: Score?): Int = when (score) {
        null -> 0
        is Score.Centipawns -> score.value
        is Score.Mate -> if (score.moves > 0) MATE - (2 * score.moves - 1) else -MATE + 2 * abs(score.moves)
    }

    /** Value of [position] for its side to move. */
    private suspend fun evaluate(engine: ChessEngine, position: Position, depth: Int): Int = when {
        position.isCheckmate -> -MATE
        position.isStalemate -> 0
        else -> value(analyse(engine, position, depth).score)
    }

    /**
     * Searches [position] to [depth], or [NODE_CAP] nodes at most: a few positions make the search
     * explode. One thread and a node cap make every result the same on every machine, so a run
     * here predicts the CI run. Slow searches are reported with the depth they reached.
     */
    private suspend fun analyse(engine: ChessEngine, position: Position, depth: Int): SearchResult {
        val started = System.nanoTime()
        val result = engine.search(SearchRequest(position.toFen(), emptyList(), SearchLimits(depth = depth, nodes = NODE_CAP)))
        val ms = (System.nanoTime() - started) / 1_000_000
        if (ms > SLOW_SEARCH_MS) {
            println("LessonContentTest: slow search, $ms ms, depth ${result.lines.maxOfOrNull { it.depth }} of $depth: ${position.toFen()}")
        }
        return result
    }

    /** Value of playing [move] in [position], for the side that plays it. */
    private suspend fun valueOf(engine: ChessEngine, position: Position, move: Move, depth: Int): Int {
        val v = -evaluate(engine, position.play(move), depth)
        return if (abs(v) > MATE / 2) v - Integer.signum(v) else v
    }

    private fun margin(v: Int) = max(50, abs(v) * 15 / 100)

    private suspend fun checkLine(engine: ChessEngine, step: LessonStep.FindMove, depth: Int): List<String> {
        val problems = mutableListOf<String>()
        var position = Position.fromFen(step.fen)
        for ((i, uci) in step.line.withIndex()) {
            val move = Move.fromUci(uci)
            val result = analyse(engine, position, depth)
            val lines = result.lines.filter { it.firstMove != null }
            val best = value(result.score)
            val linePlayed = lines.firstOrNull { it.firstMove == move }?.let { value(it.score) } ?: valueOf(engine, position, move, depth)
            if (i % 2 == 0) {
                val accepted = setOf(move) + if (i == 0) step.alsoAccepted.map(Move::fromUci) else emptyList()
                // Accepted answers are equals: the step holds if the best of them does.
                val played = (lines.filter { it.firstMove in accepted }.map { value(it.score) } + linePlayed).max()
                val good = when {
                    step.repertoire -> played >= best - REPERTOIRE_MARGIN
                    best > MATE / 2 -> played >= best
                    else -> played >= best - margin(best)
                }
                if (!good) problems += "move ${i + 1} ($uci) is worth $played, the best (${result.bestMove?.uci}) $best"
                if (step.repertoire) {
                    position = position.play(move)
                    continue
                }
                for (line in lines) {
                    val alt = line.firstMove!!
                    if (alt in accepted) continue
                    val v = value(line.score)
                    val ambiguous = if (played > MATE / 2) v >= played else v >= played - margin(played)
                    if (ambiguous) problems += "move ${i + 1}: ${alt.uci} ($v) is as good as $uci ($played): add it to alsoAccepted or change the position"
                }
            } else if (linePlayed < best - max(80, abs(best) / 5) && !(best < -MATE / 2 && linePlayed <= best)) {
                problems += "reply ${i + 1} ($uci, $linePlayed) is not the best defence (${result.bestMove?.uci}, $best)"
            }
            position = position.play(move)
        }
        return problems
    }

    private fun isSquare(name: String) = name.length == 2 && name[0] in 'a'..'h' && name[1] in '1'..'8'

    private fun isMove(uci: String) = uci.length == 4 && isSquare(uci.substring(0, 2)) && isSquare(uci.substring(2, 4))

    private companion object {
        const val MAX_TEXT = 180
        const val MAX_PROMPT = 90
        const val MATE = 100_000
        const val DEPTH = 14
        const val DEEP_DEPTH = 22
        const val NODE_CAP = 20_000_000L
        const val SLOW_SEARCH_MS = 20_000L
        const val LINES = 4
        const val REPERTOIRE_MARGIN = 60
        const val SYSTEM_STOCKFISH = "/usr/games/stockfish"
    }
}
