package app.chesscoach.core.engine

import app.chesscoach.core.Position
import app.chesscoach.core.coach.Score
import kotlin.system.exitProcess

/**
 * Un faux moteur UCI, lancé comme vrai processus par les tests de [UciEngine].
 * « go depth » répond aussitôt ; « go movetime » attend la fin du temps ou « stop ».
 * La position après « a2a3 a7a6 a3a4 » le fait planter.
 */
object FakeUciMain {
    @Volatile
    private var stopRequested = false

    @JvmStatic
    fun main(args: Array<String>) {
        val input = System.`in`.bufferedReader()
        var position = Position.START
        var multiPv = 1
        var searcher: Thread? = null
        while (true) {
            val line = input.readLine() ?: break
            val tokens = line.trim().split(Regex("\\s+"))
            when (tokens.firstOrNull()) {
                "uci" -> {
                    println("id name FakeFish 1")
                    println("option name MultiPV type spin default 1 min 1 max 500")
                    println("option name Threads type spin default 1 min 1 max 1024")
                    println("uciok")
                }
                "isready" -> println("readyok")
                "setoption" -> {
                    val name = line.substringAfter("name ").substringBefore(" value")
                    val value = line.substringAfter(" value ", "")
                    if (name == "MultiPV") multiPv = value.toInt()
                }
                "ucinewgame" -> position = Position.START
                "position" -> {
                    position = if (tokens.getOrNull(1) == "fen") {
                        Position.fromFen(line.substringAfter("fen ").substringBefore(" moves"))
                    } else {
                        Position.START
                    }
                    val moves = if (" moves " in line) line.substringAfter(" moves ").split(" ") else emptyList()
                    if (moves == listOf("a2a3", "a7a6", "a3a4")) {
                        System.out.flush()
                        exitProcess(3)
                    }
                    for (m in moves) position = position.playUci(m)!!
                }
                "go" -> {
                    stopRequested = false
                    val moveTime = tokens.indexOf("movetime").takeIf { it >= 0 }?.let { tokens[it + 1].toLong() }
                    val depthOnly = "depth" in tokens && moveTime == null
                    val pos = position
                    val pv = multiPv
                    searcher = Thread {
                        val result = MaterialEngine.analyse(pos, pv)
                        report(result, depth = 1)
                        if (!depthOnly) {
                            val end = System.currentTimeMillis() + (moveTime ?: 0)
                            while (!stopRequested && System.currentTimeMillis() < end) Thread.sleep(5)
                        }
                        report(result, depth = 12)
                        println("bestmove ${result.bestMove?.uci ?: "(none)"}")
                        System.out.flush()
                    }.also { it.start() }
                }
                "stop" -> stopRequested = true
                "quit" -> break
            }
            System.out.flush()
        }
        stopRequested = true
        searcher?.join(1000)
    }

    private fun report(result: SearchResult, depth: Int) {
        for (line in result.lines) {
            val score = when (val s = line.score) {
                is Score.Centipawns -> "cp ${s.value}"
                is Score.Mate -> "mate ${s.moves}"
            }
            println("info depth $depth multipv ${line.rank} score $score nodes 100 pv ${line.moves.joinToString(" ") { it.uci }}")
        }
        if (result.lines.isEmpty()) println("info depth 0 score mate 0")
        System.out.flush()
    }
}
