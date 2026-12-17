package app.notchess.core.audio

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class SoundSynthTest {
    @Test
    fun everySoundIsShortAudibleAndClean() {
        for (sound in Sound.entries) {
            val pcm = SoundSynth.render(sound)
            val ms = SoundSynth.durationMs(sound)
            assertTrue(ms in 40..700, "$sound lasts $ms ms")
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue(peak > Short.MAX_VALUE / 4, "$sound is audible (peak $peak)")
            assertTrue(abs(pcm.last().toInt()) < 200, "$sound ends without a click")
        }
    }

    @Test
    fun boardSoundsAreShorterThanCoachSounds() {
        assertTrue(SoundSynth.durationMs(Sound.MOVE) < SoundSynth.durationMs(Sound.CORRECT))
        assertTrue(SoundSynth.durationMs(Sound.CORRECT) < SoundSynth.durationMs(Sound.SUCCESS))
    }
}
