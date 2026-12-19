package app.notchess.core.play

import app.notchess.core.Side
import app.notchess.core.online.TimeControl

/**
 * Both players' time, at one moment: what the screen shows and the save keeps. While
 * [running] is set, that side's time goes down from [at] (milliseconds of the clock's
 * time source).
 */
data class ClockState(
    val control: TimeControl,
    val whiteMs: Long,
    val blackMs: Long,
    val running: Side?,
    val at: Long,
) {
    /** Time left to [side] at [now]. */
    fun remaining(side: Side, now: Long): Long {
        val stored = if (side == Side.WHITE) whiteMs else blackMs
        val spent = if (running == side) (now - at).coerceAtLeast(0) else 0
        return (stored - spent).coerceAtLeast(0)
    }
}

/**
 * A chess clock: each side's time runs only on its turn, and the increment is added
 * once its move is made. Times come from the caller ([now] in milliseconds), so the
 * clock is easy to test. Nobody's time runs before the first move.
 */
class ChessClock(
    val control: TimeControl,
    whiteMs: Long = control.initialMs,
    blackMs: Long = control.initialMs,
) {
    private var white = whiteMs
    private var black = blackMs

    /** The side whose time runs, null while the clock is stopped. */
    var running: Side? = null
        private set
    private var since = 0L

    fun remaining(side: Side, now: Long): Long {
        val stored = if (side == Side.WHITE) white else black
        val spent = if (running == side) (now - since).coerceAtLeast(0) else 0
        return (stored - spent).coerceAtLeast(0)
    }

    /** [side]'s time starts running (its turn, the clock was stopped). */
    fun start(side: Side, now: Long) {
        stop(now)
        running = side
        since = now
    }

    /** [side] has moved: its time stops and gets the increment, the other side's starts. */
    fun press(side: Side, now: Long) {
        if (running == side) set(side, remaining(side, now) + control.incrementMs)
        running = side.opposite
        since = now
    }

    /** Stops the time of the side whose turn it is (game over, take-back). */
    fun stop(now: Long) {
        running?.let { set(it, remaining(it, now)) }
        running = null
    }

    /** The side whose time ran out, if any. */
    fun flagged(now: Long): Side? = running?.takeIf { remaining(it, now) <= 0 }

    fun state(now: Long): ClockState = ClockState(control, remaining(Side.WHITE, now), remaining(Side.BLACK, now), running, now)

    private fun set(side: Side, ms: Long) {
        if (side == Side.WHITE) white = ms else black = ms
    }

    companion object {
        /**
         * What the engine may spend on its move with [remainingMs] on its clock: about a
         * fortieth of its time plus most of the increment, so it never loses on time.
         */
        fun engineBudget(remainingMs: Long, control: TimeControl): Long {
            val share = remainingMs / 40 + control.incrementMs * 3 / 4
            return share.coerceAtMost(remainingMs / 4).coerceAtLeast(30)
        }
    }
}
