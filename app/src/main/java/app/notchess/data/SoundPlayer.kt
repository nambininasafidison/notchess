package app.notchess.data

import app.notchess.core.audio.Sound

/** Plays the app's sounds, if the player has them on. */
interface SoundPlayer {
    fun play(sound: Sound)

    companion object {
        /** No sound (tests, previews). */
        val SILENT: SoundPlayer = object : SoundPlayer {
            override fun play(sound: Sound) = Unit
        }
    }
}
