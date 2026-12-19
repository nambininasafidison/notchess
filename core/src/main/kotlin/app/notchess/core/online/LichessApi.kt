package app.notchess.core.online

import app.notchess.core.Side
import java.net.URLEncoder

/**
 * Lichess endpoints and answers (https://lichess.org/api): OAuth2 PKCE login with a public
 * client, the Board API to play, and the ndjson streams it sends.
 */
object LichessApi {
    const val BASE = "https://lichess.org"
    const val CLIENT_ID = "notchess"
    /**
     * Where the browser brings the login back. Lichess only accepts a custom scheme in reverse
     * domain notation (with a dot), so it is the app's id.
     */
    const val REDIRECT_SCHEME = "io.github.nambininasafidison.notchess"
    const val REDIRECT_HOST = "oauth"
    const val REDIRECT_URI = "$REDIRECT_SCHEME://$REDIRECT_HOST"
    const val SCOPE = "board:play"

    const val TOKEN_URL = "$BASE/api/token"
    const val ACCOUNT_URL = "$BASE/api/account"
    const val EVENTS_URL = "$BASE/api/stream/event"
    const val SEEK_URL = "$BASE/api/board/seek"

    /** The page where the player allows Notchess to play for them. */
    fun authorizeUrl(challenge: String, state: String): String =
        "$BASE/oauth?" + listOf(
            "response_type" to "code",
            "client_id" to CLIENT_ID,
            "redirect_uri" to REDIRECT_URI,
            "code_challenge_method" to "S256",
            "code_challenge" to challenge,
            "scope" to SCOPE,
            "state" to state,
        ).joinToString("&") { (k, v) -> "$k=${encode(v)}" }

    /** Form of the token request that ends the login. */
    fun tokenForm(code: String, verifier: String): Map<String, String> = linkedMapOf(
        "grant_type" to "authorization_code",
        "code" to code,
        "code_verifier" to verifier,
        "redirect_uri" to REDIRECT_URI,
        "client_id" to CLIENT_ID,
    )

    /** Form of a seek: a real-time game against a random player. */
    fun seekForm(timeControl: TimeControl, rated: Boolean): Map<String, String> = linkedMapOf(
        "rated" to rated.toString(),
        "time" to timeControl.minutes.toString(),
        "increment" to timeControl.increment.toString(),
        "variant" to "standard",
        "color" to "random",
    )

    /** A challenge to a player ([LichessPlay.challengeForm]). */
    fun challengeUrl(username: String) = "$BASE/api/challenge/${encode(username.trim())}"
    const val AI_CHALLENGE_URL = "$BASE/api/challenge/ai"
    fun cancelChallengeUrl(challengeId: String) = "$BASE/api/challenge/$challengeId/cancel"

    fun gameStreamUrl(gameId: String) = "$BASE/api/board/game/stream/$gameId"
    fun moveUrl(gameId: String, uci: String) = "$BASE/api/board/game/$gameId/move/$uci"
    fun resignUrl(gameId: String) = "$BASE/api/board/game/$gameId/resign"
    fun abortUrl(gameId: String) = "$BASE/api/board/game/$gameId/abort"

    /** Offers or accepts a draw ([accept] true), or declines one. */
    fun drawUrl(gameId: String, accept: Boolean) = "$BASE/api/board/game/$gameId/draw/${if (accept) "yes" else "no"}"

    /** Asks for or accepts a takeback ([accept] true), or declines or withdraws one. */
    fun takebackUrl(gameId: String, accept: Boolean) = "$BASE/api/board/game/$gameId/takeback/${if (accept) "yes" else "no"}"

    /** The opponent left long enough ago: the win, or a draw, can be claimed. */
    fun claimVictoryUrl(gameId: String) = "$BASE/api/board/game/$gameId/claim-victory"
    fun claimDrawUrl(gameId: String) = "$BASE/api/board/game/$gameId/claim-draw"

    /** The access token in the answer to the token request. */
    fun parseToken(json: String): String? = Json.parseObject(json)?.string("access_token")?.takeIf { it.isNotBlank() }

    /** The player's username in the answer of /api/account. */
    fun parseUsername(json: String): String? = Json.parseObject(json)?.string("username")?.takeIf { it.isNotBlank() }

    /** One line of the event stream; null for the empty keep-alive lines and unreadable ones. */
    fun parseEvent(line: String): LichessEvent? {
        if (line.isBlank()) return null
        val json = Json.parseObject(line) ?: return null
        return when (val type = json.string("type")) {
            "gameStart" -> {
                val game = json.obj("game") ?: return null
                val id = game.string("gameId") ?: game.string("id") ?: return null
                LichessEvent.GameStart(
                    gameId = id,
                    color = sideOf(game.string("color")),
                    opponent = game.obj("opponent")?.string("username"),
                    boardCompatible = game.obj("compat")?.bool("board") ?: true,
                )
            }
            "gameFinish" -> {
                val game = json.obj("game") ?: return null
                LichessEvent.GameFinish(game.string("gameId") ?: game.string("id") ?: return null)
            }
            else -> LichessEvent.Other(type.orEmpty())
        }
    }

    /** One line of a game stream; null for the empty keep-alive lines and unreadable ones. */
    fun parseBoardEvent(line: String): BoardEvent? {
        if (line.isBlank()) return null
        val json = Json.parseObject(line) ?: return null
        return when (val type = json.string("type")) {
            "gameFull" -> {
                val id = json.string("id") ?: return null
                val clock = json.obj("clock")
                BoardEvent.Full(
                    GameFull(
                        id = id,
                        white = playerOf(json.obj("white")),
                        black = playerOf(json.obj("black")),
                        rated = json.bool("rated") ?: false,
                        speed = json.string("speed"),
                        clockInitialMs = clock?.long("initial"),
                        clockIncrementMs = clock?.long("increment"),
                        initialFen = json.string("initialFen")?.takeIf { it.isNotBlank() && it != "startpos" },
                        state = stateOf(json.obj("state") ?: emptyMap()),
                    ),
                )
            }
            "gameState" -> BoardEvent.State(stateOf(json))
            "opponentGone" -> BoardEvent.OpponentGone(json.bool("gone") ?: false, json.int("claimWinInSeconds"))
            "chatLine" -> BoardEvent.Chat(json.string("username").orEmpty(), json.string("text").orEmpty())
            else -> BoardEvent.Other(type.orEmpty())
        }
    }

    private fun stateOf(json: Map<String, Any?>) = BoardState(
        moves = json.string("moves").orEmpty().split(' ').filter { it.isNotBlank() },
        whiteMs = json.long("wtime"),
        blackMs = json.long("btime"),
        status = GameStatus.of(json.string("status")),
        winner = sideOf(json.string("winner")),
        whiteOffersDraw = json.bool("wdraw") ?: false,
        blackOffersDraw = json.bool("bdraw") ?: false,
        whiteAsksTakeback = json.bool("wtakeback") ?: false,
        blackAsksTakeback = json.bool("btakeback") ?: false,
    )

    private fun playerOf(json: Map<String, Any?>?): LichessPlayer {
        val ai = json?.int("aiLevel")
        return LichessPlayer(
            id = json?.string("id"),
            name = json?.string("name") ?: json?.string("username") ?: if (ai != null) "Stockfish $ai" else "?",
            rating = json?.int("rating"),
            title = json?.string("title"),
            provisional = json?.bool("provisional") ?: false,
            aiLevel = ai,
        )
    }

    private fun sideOf(color: String?): Side? = when (color) {
        "white" -> Side.WHITE
        "black" -> Side.BLACK
        else -> null
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}

/** What the event stream tells: a game starts or ends (other events are not used). */
sealed interface LichessEvent {
    data class GameStart(
        val gameId: String,
        /** The player's color in this game. */
        val color: Side?,
        val opponent: String?,
        /** False for games the Board API cannot play (blitz started on the website…). */
        val boardCompatible: Boolean,
    ) : LichessEvent

    data class GameFinish(val gameId: String) : LichessEvent

    data class Other(val type: String) : LichessEvent
}

/** What a game stream tells: the full game first, then each new state. */
sealed interface BoardEvent {
    data class Full(val game: GameFull) : BoardEvent

    data class State(val state: BoardState) : BoardEvent

    /** The opponent left; the player may claim the win after [claimWinInSeconds]. */
    data class OpponentGone(val gone: Boolean, val claimWinInSeconds: Int?) : BoardEvent

    data class Chat(val username: String, val text: String) : BoardEvent

    data class Other(val type: String) : BoardEvent
}

data class LichessPlayer(
    val id: String?,
    val name: String,
    val rating: Int?,
    /** "GM", "IM", "BOT"… */
    val title: String?,
    val provisional: Boolean = false,
    /** The level of the Lichess AI; null for a person. */
    val aiLevel: Int? = null,
) {
    val isAi: Boolean get() = aiLevel != null
}

/** The game as the stream sends it in "gameFull". */
data class GameFull(
    val id: String,
    val white: LichessPlayer,
    val black: LichessPlayer,
    val rated: Boolean,
    val speed: String?,
    val clockInitialMs: Long?,
    val clockIncrementMs: Long?,
    /** Starting position, null for the standard one. */
    val initialFen: String?,
    val state: BoardState,
) {
    val timeControl: TimeControl?
        get() {
            val initial = clockInitialMs ?: return null
            return TimeControl((initial / 60_000).toInt(), ((clockIncrementMs ?: 0) / 1000).toInt())
        }

    /** The side of the player with this Lichess id or username, if they play this game. */
    fun sideOf(user: String?): Side? = when {
        user == null -> null
        white.id.equals(user, true) || white.name.equals(user, true) -> Side.WHITE
        black.id.equals(user, true) || black.name.equals(user, true) -> Side.BLACK
        else -> null
    }
}

/** The moves, clocks and status of a game ("gameState"). */
data class BoardState(
    /** All the moves in UCI, from the starting position. */
    val moves: List<String>,
    /** Time left on each clock when this state was sent, in ms; null without a clock. */
    val whiteMs: Long?,
    val blackMs: Long?,
    val status: GameStatus,
    val winner: Side?,
    val whiteOffersDraw: Boolean = false,
    val blackOffersDraw: Boolean = false,
    val whiteAsksTakeback: Boolean = false,
    val blackAsksTakeback: Boolean = false,
) {
    fun offersDraw(side: Side): Boolean = if (side == Side.WHITE) whiteOffersDraw else blackOffersDraw
    fun asksTakeback(side: Side): Boolean = if (side == Side.WHITE) whiteAsksTakeback else blackAsksTakeback
}

/** Status of a Lichess game. */
enum class GameStatus(val key: String) {
    CREATED("created"),
    STARTED("started"),
    ABORTED("aborted"),
    MATE("mate"),
    RESIGN("resign"),
    STALEMATE("stalemate"),
    /** The opponent left and the player claimed the win. */
    TIMEOUT("timeout"),
    DRAW("draw"),
    OUT_OF_TIME("outoftime"),
    CHEAT("cheat"),
    NO_START("noStart"),
    UNKNOWN_FINISH("unknownFinish"),
    INSUFFICIENT_MATERIAL_CLAIM("insufficientMaterialClaim"),
    VARIANT_END("variantEnd"),
    ;

    val isOver: Boolean get() = this != CREATED && this != STARTED

    companion object {
        fun of(key: String?): GameStatus = when (key) {
            null -> STARTED
            else -> entries.firstOrNull { it.key == key } ?: UNKNOWN_FINISH
        }
    }
}

/** Lichess game speeds, from the estimated duration (initial time + 40 × increment). */
enum class Speed { BULLET, BLITZ, RAPID, CLASSICAL }

/** A clock: [minutes] for the game, plus [increment] seconds per move. */
data class TimeControl(val minutes: Int, val increment: Int) {
    val label: String get() = "$minutes+$increment"

    /** Time for the whole game, in milliseconds. */
    val initialMs: Long get() = minutes * 60_000L

    /** Time added after each move, in milliseconds. */
    val incrementMs: Long get() = increment * 1_000L

    val speed: Speed
        get() {
            val estimate = minutes * 60 + 40 * increment
            return when {
                estimate < 180 -> Speed.BULLET
                estimate < 480 -> Speed.BLITZ
                estimate < 1500 -> Speed.RAPID
                else -> Speed.CLASSICAL
            }
        }

    companion object {
        /** What the Board API can seek: rapid and classical only. */
        val BOARD_CHOICES = listOf(
            TimeControl(10, 0),
            TimeControl(10, 5),
            TimeControl(15, 10),
            TimeControl(30, 0),
            TimeControl(30, 20),
        )

        /** The clocks offered in the app, by speed, as the chess sites offer them. */
        val PRESETS: Map<Speed, List<TimeControl>> = linkedMapOf(
            Speed.BULLET to listOf(TimeControl(1, 0), TimeControl(1, 1), TimeControl(2, 1)),
            Speed.BLITZ to listOf(TimeControl(3, 0), TimeControl(3, 2), TimeControl(5, 0), TimeControl(5, 3)),
            Speed.RAPID to listOf(TimeControl(10, 0), TimeControl(10, 5), TimeControl(15, 10)),
            Speed.CLASSICAL to listOf(TimeControl(30, 0), TimeControl(30, 20)),
        )

        /** Reads "15+10"; null if it is not a time control. */
        fun parse(label: String?): TimeControl? {
            val parts = label?.split('+') ?: return null
            if (parts.size != 2) return null
            val minutes = parts[0].toIntOrNull() ?: return null
            val increment = parts[1].toIntOrNull() ?: return null
            if (minutes < 0 || increment < 0 || minutes == 0 && increment == 0) return null
            return TimeControl(minutes, increment)
        }
    }
}
