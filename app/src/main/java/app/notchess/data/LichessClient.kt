package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.LocalizedText
import app.notchess.core.online.AnalysableGame
import app.notchess.core.online.BoardEvent
import app.notchess.core.online.LichessApi
import app.notchess.core.online.LichessEvent
import app.notchess.core.online.LichessGames
import app.notchess.core.online.LichessPlay
import app.notchess.core.online.OAuthRedirect
import app.notchess.core.online.Pkce
import app.notchess.core.online.TimeControl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import java.io.IOException

/** Why an online action failed, and what to tell the player. */
enum class NetError(val text: LocalizedText) {
    OFFLINE(LocalizedText("No connection. Check your internet and try again.", "Pas de connexion. Vérifie ton internet et réessaie.")),
    EXPIRED(LocalizedText("Your Lichess link has expired. Link your account again.", "Ton lien avec Lichess a expiré. Relie ton compte à nouveau.")),
    RATE_LIMITED(LocalizedText("Too many requests. Wait a minute and try again.", "Trop de demandes. Attends une minute et réessaie.")),
    REFUSED(LocalizedText("Lichess refused that. Try again.", "Lichess a refusé. Réessaie.")),
    SERVER(LocalizedText("The server isn't answering. Try again later.", "Le serveur ne répond pas. Réessaie plus tard.")),
}

class NetException(val error: NetError, cause: Throwable? = null) : Exception(error.text.english, cause)

/**
 * The Lichess API with the linked account's token: the Board API (seek, play, resign,
 * draw, abort) and its streams. A 401 means the token no longer works: it is forgotten,
 * and the error says to link the account again.
 */
class LichessClient(private val http: HttpClient, private val accounts: AccountsRepository) {
    // --- Login ---

    /** Ends the login: the code from the redirect for a token. */
    suspend fun exchangeCode(code: String, verifier: String): String {
        val response = request { http.post(LichessApi.TOKEN_URL, LichessApi.tokenForm(code, verifier)) }
        if (!response.isSuccess) throw NetException(if (response.status >= 500) NetError.SERVER else NetError.REFUSED)
        return LichessApi.parseToken(response.body) ?: throw NetException(NetError.SERVER)
    }

    /** The username of the account behind [token]. */
    suspend fun username(token: String): String {
        val response = request { http.get(LichessApi.ACCOUNT_URL, bearer(token)) }
        check(response, forgetOnExpiry = false)
        return LichessApi.parseUsername(response.body) ?: throw NetException(NetError.SERVER)
    }

    /** Tells Lichess to forget [token] (best effort: the app forgets it anyway). */
    suspend fun revoke(token: String) {
        runCatching { http.delete(LichessApi.TOKEN_URL, bearer(token)) }
    }

    // --- Board API ---

    /** The account's events: games starting and ending. Throws a [NetException]. */
    fun events(): Flow<LichessEvent> = stream(LichessApi.EVENTS_URL).mapNotNull(LichessApi::parseEvent)

    /** A game: its full state first, then each change. Throws a [NetException]. */
    fun game(gameId: String): Flow<BoardEvent> = stream(LichessApi.gameStreamUrl(gameId)).mapNotNull(LichessApi::parseBoardEvent)

    /**
     * Seeks an opponent. The seek lasts while the connection is open: it returns when
     * Lichess closes it (game found, or seek expired). Cancelling it cancels the seek.
     */
    suspend fun seek(timeControl: TimeControl, rated: Boolean) {
        stream(LichessApi.SEEK_URL, LichessApi.seekForm(timeControl, rated)).collect()
    }

    /**
     * Challenges [username]: the challenge lasts while the connection is open, and this
     * returns how it ended ("accepted", "declined"…; null if Lichess closed without saying).
     * [onCreated] gets the challenge's id once Lichess has it. Cancelling the call drops
     * the connection, and with it the challenge.
     */
    suspend fun challenge(username: String, clock: TimeControl, rated: Boolean, onCreated: (String) -> Unit = {}): String? {
        var done: String? = null
        stream(LichessApi.challengeUrl(username), LichessPlay.challengeForm(clock, rated)).collect { line ->
            val end = LichessPlay.parseDone(line)
            if (end != null) done = end else LichessPlay.parseId(line)?.let(onCreated)
        }
        return done
    }

    /** Withdraws a challenge sent (best effort: it also lapses on its own). */
    suspend fun cancelChallenge(challengeId: String) {
        runCatching { action(LichessApi.cancelChallengeUrl(challengeId)) }
    }

    /** Starts a game against the Lichess AI; returns its id (the game also starts on the event stream). */
    suspend fun challengeAi(clock: TimeControl, level: Int): String {
        val response = request { http.post(LichessApi.AI_CHALLENGE_URL, LichessPlay.aiForm(clock, level), authorization()) }
        check(response, forgetOnExpiry = true)
        return LichessPlay.parseId(response.body) ?: throw NetException(NetError.SERVER)
    }

    /** The finished games of [username] since [since] (ms), newest first, from their PGN. */
    suspend fun recentGames(username: String, since: Long, max: Int = 10): List<AnalysableGame> {
        val headers = authorization() + ("Accept" to "application/x-chess-pgn")
        val response = request { http.get(LichessGames.exportUrl(username, max, since), headers) }
        check(response, forgetOnExpiry = true)
        return LichessGames.toAnalysable(response.body, username)
    }

    suspend fun move(gameId: String, uci: String) = action(LichessApi.moveUrl(gameId, uci))

    suspend fun resign(gameId: String) = action(LichessApi.resignUrl(gameId))

    suspend fun abort(gameId: String) = action(LichessApi.abortUrl(gameId))

    /** Offers or accepts a draw ([accept] true), or declines the opponent's offer. */
    suspend fun draw(gameId: String, accept: Boolean) = action(LichessApi.drawUrl(gameId, accept))

    /** Asks for or accepts a takeback ([accept] true), or declines or withdraws one. */
    suspend fun takeback(gameId: String, accept: Boolean) = action(LichessApi.takebackUrl(gameId, accept))

    /** Ends the game the opponent left: a win ([victory]) or a draw. */
    suspend fun claim(gameId: String, victory: Boolean) =
        action(if (victory) LichessApi.claimVictoryUrl(gameId) else LichessApi.claimDrawUrl(gameId))

    private suspend fun action(url: String) {
        val headers = authorization()
        check(request { http.post(url, emptyMap(), headers) }, forgetOnExpiry = true)
    }

    private fun stream(url: String, form: Map<String, String>? = null): Flow<String> = flow {
        val headers = authorization()
        http.stream(url, headers, form)
            .catch { e ->
                throw when {
                    e is CancellationException || e is NetException -> e
                    e is HttpStatusException -> errorFor(e.status, forgetOnExpiry = true)
                    e is IOException -> NetException(NetError.OFFLINE, e)
                    else -> e
                }
            }
            .collect { emit(it) }
    }

    private fun authorization(): Map<String, String> = bearer(accounts.lichessToken ?: throw NetException(NetError.EXPIRED))

    private fun bearer(token: String) = mapOf("Authorization" to "Bearer $token")

    private suspend fun request(block: suspend () -> HttpResponse): HttpResponse = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        throw NetException(NetError.OFFLINE, e)
    }

    private fun check(response: HttpResponse, forgetOnExpiry: Boolean) {
        if (!response.isSuccess) throw errorFor(response.status, forgetOnExpiry)
    }

    private fun errorFor(status: Int, forgetOnExpiry: Boolean): NetException = when {
        status == 401 -> {
            if (forgetOnExpiry) accounts.forgetLichess()
            NetException(NetError.EXPIRED)
        }
        status == 429 -> NetException(NetError.RATE_LIMITED)
        status >= 500 -> NetException(NetError.SERVER)
        else -> NetException(NetError.REFUSED)
    }
}

/**
 * Links the Lichess account with OAuth2 PKCE: the login page opens in the browser, which
 * comes back to the app on [LichessApi.REDIRECT_URI]; the code is then exchanged for a token.
 * Screens observe [step] and [error] (Compose state).
 */
class LichessLogin(
    private val client: LichessClient,
    private val accounts: AccountsRepository,
    private val browser: UrlOpener,
    private val scope: CoroutineScope,
) {
    enum class Step { IDLE, BROWSER, LINKING }

    var step by mutableStateOf(Step.IDLE)
        private set

    /** Why the last link failed, until the next attempt. */
    var error by mutableStateOf<LocalizedText?>(null)
        private set

    /** Opens the Lichess login page. */
    fun start() {
        val verifier = Pkce.verifier()
        val state = Pkce.state()
        accounts.savePendingLogin(verifier, state)
        error = null
        if (browser.open(LichessApi.authorizeUrl(Pkce.challenge(verifier), state))) {
            step = Step.BROWSER
        } else {
            accounts.clearPendingLogin()
            error = NO_BROWSER
        }
    }

    fun cancel() {
        if (step == Step.LINKING) return
        step = Step.IDLE
        accounts.clearPendingLogin()
    }

    /** The browser came back with [uri] (`io.github.nambininasafidison.notchess://oauth?...`). */
    fun handleRedirect(uri: String) {
        scope.launch { complete(uri) }
    }

    suspend fun complete(uri: String) {
        val redirect = OAuthRedirect.parse(uri)
        val pending = accounts.pendingLogin()
        // The same redirect seen twice (the activity was recreated): already handled.
        if (pending == null && accounts.isLichessLinked) return
        accounts.clearPendingLogin()
        val code = redirect.code
        if (redirect.error != null || pending == null || code == null || redirect.state != pending.second) {
            step = Step.IDLE
            error = if (redirect.error != null) CANCELLED else FAILED
            return
        }
        step = Step.LINKING
        try {
            val token = client.exchangeCode(code, pending.first)
            val username = client.username(token)
            accounts.saveLichessLogin(token, username)
            error = null
        } catch (e: NetException) {
            error = if (e.error == NetError.EXPIRED || e.error == NetError.REFUSED) FAILED else e.error.text
        } finally {
            step = Step.IDLE
        }
    }

    /** Forgets the account here and on Lichess. */
    fun unlink() {
        val token = accounts.lichessToken
        accounts.forgetLichess()
        error = null
        if (token != null) scope.launch { client.revoke(token) }
    }

    companion object {
        val CANCELLED = LocalizedText("Link cancelled.", "Liaison annulée.")
        val FAILED = LocalizedText("The link didn't work. Try again.", "La liaison n'a pas marché. Réessaie.")
        val NO_BROWSER = LocalizedText("No browser to open Lichess.", "Aucun navigateur pour ouvrir Lichess.")
    }
}
