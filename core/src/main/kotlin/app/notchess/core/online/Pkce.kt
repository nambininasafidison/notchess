package app.notchess.core.online

import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** OAuth2 PKCE (RFC 7636): the app proves it started the login without holding a secret. */
object Pkce {
    private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"

    /** A fresh code verifier: [length] unreserved characters (43 to 128). */
    fun verifier(random: SecureRandom = SecureRandom(), length: Int = 64): String {
        require(length in 43..128) { "A PKCE verifier has 43 to 128 characters" }
        return buildString(length) { repeat(length) { append(UNRESERVED[random.nextInt(UNRESERVED.length)]) } }
    }

    /** The S256 challenge of [verifier]: SHA-256, then Base64 URL-safe without padding. */
    fun challenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return base64Url(digest)
    }

    /** A random "state", returned by the redirect: it ties the answer to this login. */
    fun state(random: SecureRandom = SecureRandom()): String = base64Url(ByteArray(16).also(random::nextBytes))

    private fun base64Url(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}

/** What the browser sends back to the app at the end of a login. */
data class OAuthRedirect(val code: String?, val state: String?, val error: String?) {
    companion object {
        /** Reads `io.github.nambininasafidison.notchess://oauth?code=…&state=…` (or `?error=access_denied…`). */
        fun parse(uri: String): OAuthRedirect {
            val query = uri.substringAfter('?', "").substringBefore('#')
            val params = query.split('&').filter { '=' in it }.associate {
                val (key, value) = it.split('=', limit = 2)
                decode(key) to decode(value)
            }
            return OAuthRedirect(params["code"], params["state"], params["error"])
        }

        private fun decode(text: String): String = URLDecoder.decode(text, "UTF-8")
    }
}
