package app.notchess.data

import app.notchess.core.LocalizedText
import app.notchess.core.coach.MoveQuality
import app.notchess.core.engine.EngineFactory
import app.notchess.core.online.AnalysableGame
import app.notchess.core.online.AnalysisProgress
import app.notchess.core.online.AnalysisSettings
import app.notchess.core.online.ChessCom
import app.notchess.core.online.GameAnalysis
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.core.online.GameAnalyzer
import app.notchess.core.online.GameImport
import app.notchess.core.online.GameSource
import app.notchess.core.online.LichessGames
import kotlinx.coroutines.CancellationException
import java.io.IOException

/** The import failed; [text] tells the player why. */
class ImportException(val text: LocalizedText, cause: Throwable? = null) : Exception(text.english, cause)

/** New games found for an import, newest first. */
data class FetchedGames(val games: List<AnalysableGame>, /** Games found, already imported ones included. */ val found: Int)

/** What an import brought: games analysed and mistakes sent to the reviews. */
data class ImportSummary(val games: Int = 0, val mistakes: Int = 0, val blunders: Int = 0) {
    val toReview: Int get() = mistakes + blunders

    operator fun plus(analysis: GameAnalysis) = ImportSummary(
        games = games + 1,
        mistakes = mistakes + analysis.reviews.count { it.quality == MoveQuality.MISTAKE },
        blunders = blunders + analysis.reviews.count { it.quality == MoveQuality.BLUNDER },
    )
}

/**
 * Imports the player's recent games from chess.com or Lichess (public APIs, no login),
 * analyses their moves on the phone and sends their mistakes to the reviews. The games
 * analysed are remembered: the next import only takes new ones.
 */
class ImportService(
    private val http: HttpClient,
    private val accounts: AccountsRepository,
    private val profiles: ProfileRepository,
    private val engines: EngineFactory,
    /** Sent to chess.com, which asks API clients to say who they are. */
    private val userAgent: String = "Notchess (Android chess coach)",
    private val settings: AnalysisSettings = AnalysisSettings(),
    /** Most games analysed by one import. */
    private val maxGames: Int = 20,
    /** Where the games imported are kept with their analysis, for their reports; null to keep none. */
    private val history: GameHistoryRepository? = null,
) {
    /** The recent games of [username] on [source] not imported yet, newest first. Throws [ImportException]. */
    suspend fun fetchNewGames(source: GameSource, username: String): FetchedGames {
        val name = username.trim()
        if (!GameImport.isValidUsername(name)) throw ImportException(INVALID_NAME)
        when (source) {
            GameSource.CHESS_COM -> accounts.saveChessComUsername(name)
            GameSource.LICHESS -> accounts.saveLichessImportName(name)
        }
        val games = when (source) {
            GameSource.CHESS_COM -> fetchChessCom(name)
            GameSource.LICHESS -> fetchLichess(name)
        }
        // Not the games already counted: imported before, or reviewed from the history.
        val fresh = games.filterNot { accounts.isImported(it.key) || history?.findExternal(it.key)?.counted == true }
            .distinctBy { it.key }.take(maxGames)
        return FetchedGames(fresh, games.size)
    }

    /**
     * Analyses [games] with the engine: each game's mistakes go to the reviews as soon as
     * it is done, and the game is remembered. Cancelling keeps the games already done.
     */
    suspend fun analyse(
        games: List<AnalysableGame>,
        onProgress: (AnalysisProgress) -> Unit = {},
        onGame: (GameAnalysis) -> Unit = {},
    ): ImportSummary {
        var summary = ImportSummary()
        GameAnalyzer(engines, settings).analyse(games, onProgress) { analysis ->
            analysis.reviews.forEach(profiles::addReview)
            accounts.markImported(analysis.game.key)
            keep(analysis)
            summary += analysis
            onGame(analysis)
        }
        return summary
    }

    /**
     * The game goes to the history, analysed and counted (its mistakes are in the reviews
     * already); a game already there (brought back from Lichess) gets the analysis.
     */
    private fun keep(analysis: GameAnalysis) {
        val h = history ?: return
        val game = analysis.game
        val now = profiles.now()
        val record = h.findExternal(game.key)
            ?: GameRecord.fromSite(game, GameKind.IMPORTED, game.playedAt ?: now)?.let(h::add)
            ?: return
        h.update(record.withAnalysis(analysis, now).copy(counted = true))
    }

    private suspend fun fetchChessCom(name: String): List<AnalysableGame> {
        val archives = get(ChessCom.archivesUrl(name), GameSource.CHESS_COM, name, "application/json")
        val months = ChessCom.parseArchives(archives).takeLast(2).reversed()
        val games = ArrayList<AnalysableGame>()
        for (url in months) {
            // The newest month is often enough.
            if (games.count { !accounts.isImported(it.key) } >= maxGames) break
            games += ChessCom.toAnalysable(ChessCom.parseGames(get(url, GameSource.CHESS_COM, name, "application/json")), name)
        }
        return games
    }

    private suspend fun fetchLichess(name: String): List<AnalysableGame> {
        val pgn = get(LichessGames.exportUrl(name, maxGames), GameSource.LICHESS, name, "application/x-chess-pgn")
        return LichessGames.toAnalysable(pgn, name)
    }

    private suspend fun get(url: String, source: GameSource, name: String, accept: String): String {
        val response = try {
            http.get(url, mapOf("Accept" to accept, "User-Agent" to userAgent))
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw ImportException(NetError.OFFLINE.text, e)
        }
        return when {
            response.isSuccess -> response.body
            response.status == 404 || response.status == 410 -> throw ImportException(
                LocalizedText("No player “$name” on ${source.displayName}.", "Aucun joueur « $name » sur ${source.displayName}."),
            )
            response.status == 429 -> throw ImportException(NetError.RATE_LIMITED.text)
            else -> throw ImportException(NetError.SERVER.text)
        }
    }

    companion object {
        val INVALID_NAME = LocalizedText("That's not a valid username.", "Ce n'est pas un nom d'utilisateur valide.")
    }
}
