package app.notchess.core.audio

import app.notchess.core.Move
import app.notchess.core.Position
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** The app's sounds. */
enum class Sound {
    /** A piece is placed. */
    MOVE,

    /** A piece is taken. */
    CAPTURE,

    /** The king is in check. */
    CHECK,

    /** A right answer (puzzle step, lesson step, review). */
    CORRECT,

    /** A wrong answer. */
    WRONG,

    /** A puzzle solved, a stage cleared, a game won. */
    SUCCESS,
    ;

    companion object {
        /** The board sound for [move] played from [before]: check, else capture, else a plain move. */
        fun forMove(before: Position, move: Move): Sound = when {
            before.play(move).inCheck -> CHECK
            before.isCapture(move) -> CAPTURE
            else -> MOVE
        }
    }
}

/**
 * Synthesizes every sound from scratch (no audio files): short wooden knocks for the
 * board, soft chimes for the coach. 16-bit mono PCM.
 */
object SoundSynth {
    const val SAMPLE_RATE = 44_100

    fun render(sound: Sound): ShortArray = when (sound) {
        Sound.MOVE -> mix(knock(pitch = 190.0, length = 0.075, seed = 1))
        Sound.CAPTURE -> mix(knock(pitch = 150.0, length = 0.085, seed = 2), knock(pitch = 230.0, length = 0.07, seed = 3).delayed(0.045))
        Sound.CHECK -> mix(knock(pitch = 210.0, length = 0.07, seed = 4), bell(880.0, 0.16, 0.35).delayed(0.02))
        Sound.CORRECT -> mix(bell(659.26, 0.22, 0.5), bell(987.77, 0.3, 0.5).delayed(0.09))
        Sound.WRONG -> mix(glide(from = 233.0, to = 165.0, length = 0.2, volume = 0.45))
        Sound.SUCCESS -> mix(
            bell(523.25, 0.3, 0.45),
            bell(659.26, 0.3, 0.45).delayed(0.08),
            bell(783.99, 0.32, 0.45).delayed(0.16),
            bell(1046.5, 0.45, 0.5).delayed(0.24),
        )
    }

    /** Duration of [sound] in milliseconds. */
    fun durationMs(sound: Sound): Int = render(sound).size * 1000 / SAMPLE_RATE

    /** A sound as float samples (-1 to 1) starting after [offset] seconds. */
    private class Voice(val samples: FloatArray, val offset: Double = 0.0) {
        fun delayed(seconds: Double) = Voice(samples, offset + seconds)
    }

    /** Wood on wood: a damped low tone plus a very short filtered noise click. */
    private fun knock(pitch: Double, length: Double, seed: Int): Voice {
        val n = (length * SAMPLE_RATE).toInt()
        val random = Random(seed)
        var noise = 0.0
        return Voice(
            FloatArray(n) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                noise = 0.6 * noise + 0.4 * (random.nextDouble() * 2 - 1)
                val body = sin(2 * PI * pitch * t) * exp(-t * 55) + 0.35 * sin(2 * PI * pitch * 2.7 * t) * exp(-t * 90)
                val click = noise * exp(-t * 400)
                (0.75 * body + 0.5 * click).toFloat()
            },
        )
    }

    /** A soft bell: fundamental plus two harmonics, quick attack, smooth decay. */
    private fun bell(frequency: Double, length: Double, volume: Double): Voice {
        val n = (length * SAMPLE_RATE).toInt()
        return Voice(
            FloatArray(n) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (t / 0.006).coerceAtMost(1.0)
                val decay = exp(-t * 9)
                val tone = sin(2 * PI * frequency * t) + 0.3 * sin(2 * PI * frequency * 2 * t) + 0.12 * sin(2 * PI * frequency * 3.01 * t)
                (volume * attack * decay * tone / 1.42).toFloat()
            },
        )
    }

    /** A falling tone, for a miss: gentle, not a buzzer. */
    private fun glide(from: Double, to: Double, length: Double, volume: Double): Voice {
        val n = (length * SAMPLE_RATE).toInt()
        var phase = 0.0
        return Voice(
            FloatArray(n) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val f = from + (to - from) * (t / length)
                phase += 2 * PI * f / SAMPLE_RATE
                val envelope = (t / 0.01).coerceAtMost(1.0) * exp(-t * 7)
                (volume * envelope * (sin(phase) + 0.25 * sin(2 * phase))).toFloat()
            },
        )
    }

    private fun mix(vararg voices: Voice): ShortArray {
        val length = voices.maxOf { (it.offset * SAMPLE_RATE).toInt() + it.samples.size }
        val sum = FloatArray(length)
        for (voice in voices) {
            val start = (voice.offset * SAMPLE_RATE).toInt()
            for (i in voice.samples.indices) sum[start + i] += voice.samples[i]
        }
        val peak = sum.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1f)
        // Short fade-out so no sound ends with a click.
        val fade = (0.004 * SAMPLE_RATE).toInt()
        return ShortArray(length) { i ->
            val tail = ((length - 1 - i).toFloat() / fade).coerceIn(0f, 1f)
            (sum[i] / peak * 0.9f * tail * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
