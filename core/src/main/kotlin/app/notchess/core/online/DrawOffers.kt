package app.notchess.core.online

/**
 * The draw offers of an online game as they really stand.
 *
 * Lichess withdraws an offer when the other player declines it or moves, but its stream does
 * not always say so: declining sends no new state, and the state sent for the answering move
 * still carries the offer (Lichess clears it just after). So the flags of the last state are
 * read together with what happened since the previous one.
 */
data class DrawOffers(
    val byOpponent: Boolean = false,
    val byMe: Boolean = false,
    /** Number of moves when the player last offered a draw: Lichess allows one offer per 20 plies. */
    val myLastOfferPly: Int? = null,
) {
    /** The offers once [next] arrived after [before] (null: the first state of the game). */
    fun next(before: OnlineGame?, next: OnlineGame): DrawOffers {
        if (next.isOver) return DrawOffers(myLastOfferPly = myLastOfferPly)
        val me = next.me
        if (before == null || before.id != next.id) {
            val mine = next.state.offersDraw(me)
            return DrawOffers(next.state.offersDraw(me.opposite), mine, if (mine) next.state.moves.size else null)
        }
        val played = next.state.moves.size - before.state.moves.size
        // Who played the last of the new moves (when there are some).
        val lastByMe = played > 0 && next.position.sideToMove != me
        val byOpponent = stillOffered(
            raw = next.state.offersDraw(me.opposite),
            wasRaw = before.state.offersDraw(me.opposite),
            was = this.byOpponent,
            played = played,
            answeredByMove = lastByMe,
        )
        val byMe = stillOffered(
            raw = next.state.offersDraw(me),
            wasRaw = before.state.offersDraw(me),
            was = this.byMe,
            played = played,
            answeredByMove = played > 0 && !lastByMe,
        )
        val lastOffer = if (byMe && !this.byMe) next.state.moves.size else myLastOfferPly
        return DrawOffers(byOpponent, byMe, lastOffer)
    }

    /** The opponent's offer, declined: Lichess sends no new state for it. */
    fun declined(): DrawOffers = copy(byOpponent = false)

    /** Lichess would take an offer from the player now (it ignores the others without a word). */
    fun canOffer(game: OnlineGame): Boolean =
        !game.isOver && !game.opponent.isAi && !byMe && !byOpponent && game.state.moves.size >= 2 &&
            (myLastOfferPly == null || game.state.moves.size > myLastOfferPly + OFFER_GAP_PLIES)

    private fun stillOffered(raw: Boolean, wasRaw: Boolean, was: Boolean, played: Int, answeredByMove: Boolean): Boolean = when {
        !raw -> false
        // No new move (an offer, a takeback…): a flag that just appeared is a new offer; one
        // already there keeps what was known of it (declined, it stays declined).
        played <= 0 -> !wasRaw || was
        // The other player's move answered the offer: the flag is left over.
        answeredByMove -> false
        // The offering player's move: a new offer comes with it, or the old one goes on.
        played == 1 -> !wasRaw || was
        // Several moves at once (a reconnection): only a flag that just appeared is new.
        else -> !wasRaw
    }

    companion object {
        /** Lichess refuses a new offer from a player within 20 plies of their last one. */
        const val OFFER_GAP_PLIES = 20
    }
}
