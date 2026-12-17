package app.notchess.core.coach

import app.notchess.core.Language
import app.notchess.core.Move
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoachTest {
    @Test
    fun winChances() {
        assertEquals(50.0, WinChances.fromCentipawns(0), 1e-9)
        assertEquals(75.1, WinChances.fromCentipawns(300), 0.1)
        assertEquals(24.9, WinChances.fromCentipawns(-300), 0.1)
        assertEquals(WinChances.fromCentipawns(1000), WinChances.fromCentipawns(5000), 1e-9)
        assertEquals(100.0, Score.Mate(3).winPercent())
        assertEquals(0.0, Score.Mate(-2).winPercent())
    }

    @Test
    fun scoreDisplay() {
        assertEquals("+1,3", Score.Centipawns(125).display(Language.FRENCH))
        assertEquals("−0,6", Score.Centipawns(-60).display(Language.FRENCH))
        assertEquals("0,0", Score.Centipawns(0).display(Language.FRENCH))
        assertEquals("M3", Score.Mate(3).display(Language.FRENCH))
        assertEquals("−M2", Score.Mate(-2).display(Language.FRENCH))
        assertEquals("+1.3", Score.Centipawns(125).display(Language.ENGLISH))
        assertEquals("−0.6", Score.Centipawns(-60).display(Language.ENGLISH))
        assertEquals("0.0", Score.Centipawns(0).display(Language.ENGLISH))
        assertEquals("M3", Score.Mate(3).display(Language.ENGLISH))
        assertEquals("−M2", Score.Mate(-2).display(Language.ENGLISH))
    }

    @Test
    fun qualityLabels() {
        assertEquals("Gaffe", MoveQuality.BLUNDER.label(Language.FRENCH))
        assertEquals("Blunder", MoveQuality.BLUNDER.label(Language.ENGLISH))
        assertEquals("Coup brillant", MoveQuality.BRILLIANT.label(Language.FRENCH))
        assertEquals("Brilliant move", MoveQuality.BRILLIANT.label(Language.ENGLISH))
        for (quality in MoveQuality.entries) {
            for (language in Language.entries) assertTrue(quality.label(language).isNotBlank(), "$quality in $language")
        }
    }

    @Test
    fun classification() {
        assertEquals(MoveQuality.BEST, MoveQuality.classify(5.0, isEngineBest = true))
        assertEquals(MoveQuality.EXCELLENT, MoveQuality.classify(1.5, false))
        assertEquals(MoveQuality.GOOD, MoveQuality.classify(4.0, false))
        assertEquals(MoveQuality.INACCURACY, MoveQuality.classify(7.0, false))
        assertEquals(MoveQuality.MISTAKE, MoveQuality.classify(15.0, false))
        assertEquals(MoveQuality.BLUNDER, MoveQuality.classify(25.0, false))
    }

    @Test
    fun judgeABlunder() {
        // The player was at +1.25; after the move the opponent is at +0.60 (so the player at −0.60).
        val j = MoveJudge.judge(
            played = Move.fromUci("f3e5"),
            scoreBefore = Score.Centipawns(125),
            bestMove = Move.fromUci("f3d4"),
            scoreAfterForOpponent = Score.Centipawns(60),
            bestReply = Move.fromUci("d8g5"),
        )
        assertEquals(MoveQuality.MISTAKE, j.quality)
        assertEquals(Move.fromUci("d8g5"), j.refutation)
        assertTrue(j.accuracy < 60)
    }

    @Test
    fun accuracy() {
        assertEquals(100.0, Accuracy.ofMove(0.0), 1e-9)
        assertTrue(Accuracy.ofMove(10.0) in 60.0..70.0)
        assertTrue(Accuracy.ofMove(50.0) < 15.0)
        val clean = Accuracy.ofGame(List(30) { 95.0 })
        val oneBlunder = Accuracy.ofGame(List(29) { 95.0 } + 5.0)
        assertTrue(clean > oneBlunder + 5, "a blunder must cost a lot: $clean vs $oneBlunder")
    }

    @Test
    fun elo() {
        assertEquals(0.5, Elo.expectedScore(1200, 1200), 1e-9)
        assertEquals(849, Elo.update(800, 875, 1.0, gamesPlayed = 0))
        assertEquals(769, Elo.update(800, 875, 0.0, gamesPlayed = 0))
        assertEquals(815, Elo.update(800, 875, 1.0, gamesPlayed = 100))
        assertEquals(Elo.MIN, Elo.update(Elo.MIN, 300, 0.0, 0))
    }

    @Test
    fun adaptiveSettings() {
        val weak = EngineSettings.forElo(500)
        assertEquals(false, weak.limitStrength)
        assertTrue(weak.multiPv > 1 && weak.samplingTemperatureCp > 0)
        val strong = EngineSettings.forElo(1800)
        assertEquals(true, strong.limitStrength)
        assertEquals(1800, strong.uciElo)
        assertEquals("1800", strong.options()["UCI_Elo"])
        assertEquals("true", strong.options()["UCI_LimitStrength"])
        assertEquals("go depth 1 movetime 300", EngineSettings.forElo(200).limits().goCommand())
        assertEquals(true, EngineSettings.forElo(EngineSettings.STOCKFISH_MAX_ELO).limitStrength)
        val full = EngineSettings.forElo(3275)
        assertEquals(false, full.limitStrength)
        assertEquals(null, full.uciElo)
        assertEquals("false", full.options()["UCI_LimitStrength"])
        assertEquals("go movetime 1500", full.limits().goCommand())
    }

    @Test
    fun samplingPrefersBestMoves() {
        val candidates = listOf(
            Candidate(Move.fromUci("e2e4"), Score.Centipawns(40)),
            Candidate(Move.fromUci("d2d4"), Score.Centipawns(30)),
            Candidate(Move.fromUci("g2g4"), Score.Centipawns(-150)),
        )
        val exact = EngineSettings.forElo(2000)
        assertEquals(Move.fromUci("e2e4"), AdaptiveOpponent.pick(candidates, exact))

        val weak = EngineSettings.forElo(400)
        val random = Random(42)
        val counts = (1..2000).groupingBy { AdaptiveOpponent.pick(candidates, weak, random)!!.uci }.eachCount()
        assertTrue(counts.getValue("e2e4") > counts.getValue("g2g4"))
        assertTrue((counts["g2g4"] ?: 0) > 0, "a beginner must sometimes play badly")
    }
}
