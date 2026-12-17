package app.notchess.platform

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.notchess.core.audio.Sound
import app.notchess.core.audio.SoundSynth
import app.notchess.data.SettingsRepository
import app.notchess.data.SoundPlayer
import java.util.EnumMap
import java.util.concurrent.Executors

/**
 * Plays the synthesized sounds with [AudioTrack] (one static track per sound, built on
 * first use), only when sounds are on in the settings.
 */
class AndroidSounds(private val settings: SettingsRepository) : SoundPlayer {
    private val tracks = EnumMap<Sound, AudioTrack>(Sound::class.java)
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "sounds").apply { isDaemon = true } }

    override fun play(sound: Sound) {
        if (!settings.soundsEnabled) return
        worker.execute {
            runCatching {
                val track = tracks.getOrPut(sound) { build(sound) }
                track.stop()
                track.reloadStaticData()
                track.play()
            }
        }
    }

    private fun build(sound: Sound): AudioTrack {
        val pcm = SoundSynth.render(sound)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SoundSynth.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        track.write(pcm, 0, pcm.size)
        return track
    }
}
