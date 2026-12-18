package app.notchess.core.online

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Side
import app.notchess.core.pgn.Pgn
import app.notchess.core.pgn.PgnGame
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** Where a game comes from. [key] prefixes the game ids that are remembered. */
enum class GameSource(val key: String, val displayName: String) {
    LICHESS("lichess", "Lichess"),
    CHESS_COM("chesscom", "Chess.com"),
}

/** A finished game to analyse: the coach judges the player's moves. */
data class AnalysableGame(
    /** Unique key, source included ("lichess:abcd1234"): remembered once analysed. */
    val key: String,
    /** Starting position, null for the standard one. */
    val startFen: String?,
    val moves: List<Move>,
    val playerSide: Side,
    val opponent: String? = null,
    /** When the game ended, in ms since 1970; null if unknown. */
    val playedAt: Long? = null,
    /** How the game ended, when known. */
    val result: GameResult? = null,
    /** The players' names and ratings, when known. */
    val white: String? = null,
    val black: String? = null,
    val whiteElo: Int? = null,
    val blackElo: Int? = null,
    val timeControl: TimeControl? = null,
)

object GameImport {
    private val USERNAME = Regex("^[A-Za-z0-9][A-Za-z0-9_-]{1,29}$")

    /** Chess.com and Lichess usernames: letters, digits, "_" and "-". */
    fun isValidUsername(name: String): Boolean = USERNAME.matches(name.trim())

    /** The player's side in a game between [white] and [black], or null if they did not play it. */
    fun sideOf(username: String, white: String?, black: String?): Side? = when {
        white.equals(username.trim(), ignoreCase = true) -> Side.WHITE
        black.equals(username.trim(), ignoreCase = true) -> Side.BLACK
        else -> null
    }

    /** A standard chess game read from a PGN, if it is finished, readable and played by [username]. */
    fun fromPgn(game: PgnGame, key: String, username: String, playedAt: Long?): AnalysableGame? {
        if (!game.isFinished || !game.complete || game.moves.isEmpty()) return null
        val variant = game["Variant"]
        if (variant != null && !variant.equals("Standard", true) && !variant.equals("From Position", true)) return null
        val side = sideOf(username, game["White"], game["Black"]) ?: return null
        val opponent = if (side == Side.WHITE) game["Black"] else game["White"]
        return AnalysableGame(
            key, game.startFen, game.moves, side, opponent, playedAt,
            result = resultOf(game),
            white = game["White"]?.takeIf { it.isNotBlank() },
            black = game["Black"]?.takeIf { it.isNotBlank() },
            whiteElo = game["WhiteElo"]?.toIntOrNull(),
            blackElo = game["BlackElo"]?.toIntOrNull(),
            timeControl = timeControlOf(game["TimeControl"]),
        )
    }

    /**
     * The result of a PGN game: who won from its "Result" tag, how from the final position
     * and its "Termination" tag (both sites write it in English).
     */
    fun resultOf(game: PgnGame): GameResult? {
        val outcome = when (game.result) {
            "1-0" -> Outcome.WHITE_WINS
            "0-1" -> Outcome.BLACK_WINS
            "1/2-1/2", "½-½" -> Outcome.DRAW
            else -> return null
        }
        val final = runCatching { game.toGame().position }.getOrNull()
        val termination = game["Termination"].orEmpty().lowercase()
        val reason = when {
            final?.isCheckmate == true -> EndReason.CHECKMATE
            final?.isStalemate == true -> EndReason.STALEMATE
            "time" in termination -> EndReason.TIMEOUT
            "repetition" in termination -> EndReason.THREEFOLD_REPETITION
            "insufficient" in termination || final?.hasInsufficientMaterial == true -> EndReason.INSUFFICIENT_MATERIAL
            "50" in termination || "fifty" in termination -> EndReason.FIFTY_MOVES
            outcome == Outcome.DRAW -> EndReason.AGREEMENT
            else -> EndReason.RESIGNATION
        }
        return GameResult(outcome, reason)
    }

    /** A PGN "TimeControl" tag ("180+2", "600"), in whole minutes; null for none or under a minute. */
    fun timeControlOf(tag: String?): TimeControl? {
        val parts = tag?.trim()?.split('+') ?: return null
        val seconds = parts[0].toIntOrNull() ?: return null
        val increment = parts.getOrNull(1)?.toIntOrNull() ?: 0
        if (seconds < 60 || parts.size > 2) return null
        return TimeControl(seconds / 60, increment)
    }
}

/** The chess.com public API (no login): monthly archives of a player's games. */
object ChessCom {
    private const val API = "https://api.chess.com/pub"

    fun archivesUrl(username: String): String = "$API/player/${username.trim().lowercase()}/games/archives"

    /** Archive URLs, oldest month first (as chess.com sends them). */
    fun parseArchives(json: String): List<String> =
        Json.parseObject(json)?.array("archives").orEmpty().filterIsInstance<String>()

    /** The games of a monthly archive. Games without PGN are left out. */
    fun parseGames(json: String): List<ChessComGame> =
        Json.parseObject(json)?.array("games").orEmpty().mapNotNull { item ->
            val game = item.asObject() ?: return@mapNotNull null
            val pgn = game.string("pgn") ?: return@mapNotNull null
            val url = game.string("url")
            val id = game.string("uuid") ?: url?.substringAfterLast('/') ?: return@mapNotNull null
            ChessComGame(
                id = id,
                pgn = pgn,
                white = game.obj("white")?.string("username").orEmpty(),
                black = game.obj("black")?.string("username").orEmpty(),
                endTime = game.long("end_time"),
                rules = game.string("rules") ?: "chess",
            )
        }

    /** The standard chess games played by [username], newest first. */
    fun toAnalysable(games: List<ChessComGame>, username: String): List<AnalysableGame> =
        games
            .filter { it.rules == "chess" }
            .sortedByDescending { it.endTime ?: 0L }
            .mapNotNull { game ->
                val pgn = Pgn.parseAll(game.pgn).firstOrNull() ?: return@mapNotNull null
                GameImport.fromPgn(pgn, "${GameSource.CHESS_COM.key}:${game.id}", username, game.endTime?.times(1000))
            }
}

/** A game from a chess.com monthly archive. */
data class ChessComGame(
    val id: String,
    val pgn: String,
    val white: String,
    val black: String,
    /** End of the game, in seconds since 1970. */
    val endTime: Long?,
    /** "chess" for standard chess; "chess960", "bughouse"… otherwise. */
    val rules: String,
)

/** Games exported by Lichess as PGN (no login). */
object LichessGames {
    /** The last [max] finished games of [username], those since [since] (ms) if given. */
    fun exportUrl(username: String, max: Int = 20, since: Long? = null): String =
        "${LichessApi.BASE}/api/games/user/${username.trim()}?max=$max&moves=true&clocks=false&evals=false&opening=false" +
            (since?.let { "&since=$it" } ?: "")

    /** The id of a Lichess game from its PGN tags ("GameId", or the end of "Site"). */
    fun idOf(game: PgnGame): String? =
        game["GameId"]?.takeIf { it.isNotBlank() }
            ?: game["Site"]?.takeIf { "lichess.org/" in it }?.substringAfterLast('/')?.takeIf { it.isNotBlank() }

    /** The standard chess games of [username] in a Lichess PGN export, in the export's order (newest first). */
    fun toAnalysable(pgnText: String, username: String): List<AnalysableGame> =
        Pgn.parseAll(pgnText).mapNotNull { game ->
            val id = idOf(game) ?: return@mapNotNull null
            GameImport.fromPgn(game, "${GameSource.LICHESS.key}:$id", username, playedAt(game))
        }

    private fun playedAt(game: PgnGame): Long? = runCatching {
        val (y, m, d) = game["UTCDate"]!!.split('.').map { it.toInt() }
        val time = game["UTCTime"]?.let { LocalTime.parse(it) } ?: LocalTime.MIDNIGHT
        LocalDate.of(y, m, d).atTime(time).toInstant(ZoneOffset.UTC).toEpochMilli()
    }.getOrNull()
}
