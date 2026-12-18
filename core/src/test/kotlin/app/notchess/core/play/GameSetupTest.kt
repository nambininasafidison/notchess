package app.notchess.core.play

import app.notchess.core.Side
import app.notchess.core.online.TimeControl
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class GameSetupTest {
    @Test
    fun savesAndReadsBack() {
        val setups = listOf(
            GameSetup(),
            GameSetup(TimeControl(3, 2), SideChoice.BLACK, 1800),
            GameSetup(TimeControl(1, 0), SideChoice.RANDOM, null),
            GameSetup(null, SideChoice.WHITE, 3190),
        )
        for (setup in setups) assertEquals(setup, GameSetup.decode(setup.encode()))
        assertEquals("3+2;black;1800", setups[1].encode())
        // Nothing saved, or a damaged value: the default setup.
        assertEquals(GameSetup(), GameSetup.decode(null))
        assertEquals(GameSetup(), GameSetup.decode("garbage"))
    }

    @Test
    fun picksTheColour() {
        assertEquals(Side.BLACK, SideChoice.ALTERNATE.pick(Side.BLACK))
        assertEquals(Side.WHITE, SideChoice.WHITE.pick(Side.BLACK))
        assertEquals(Side.BLACK, SideChoice.BLACK.pick(Side.WHITE))
        val random = Random(3)
        val picked = (1..40).map { SideChoice.RANDOM.pick(Side.WHITE, random) }.toSet()
        assertEquals(setOf(Side.WHITE, Side.BLACK), picked)
    }
}
