package com.billlocket.app.network

import android.content.Context
import com.billlocket.app.security.KeystoreSecretCipher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject

data class AuthTokens(val accessToken: String, val refreshToken: String, val expiresAt: String? = null)

fun parseAuthTokens(json: String): AuthTokens {
    val obj = JSONObject(json)
    return AuthTokens(
        accessToken = obj.getString("accessToken"),
        refreshToken = obj.getString("refreshToken"),
        expiresAt = obj.optString("expiresAt").ifBlank { null },
    )
}

interface TokenStore {
    fun accessToken(): String?
    fun refreshToken(): String?
    fun save(tokens: AuthTokens)
    fun clear()
}

/**
 * Tokens are encrypted with an Android Keystore key. The decrypted pair is cached in memory because
 * [AuthInterceptor] reads the access token on every request.
 */
@Singleton
class EncryptedTokenStore @Inject constructor(@ApplicationContext context: Context) : TokenStore {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val cipher = KeystoreSecretCipher(KEY_ALIAS)
    private val lock = Any()

    @Volatile
    private var cached: AuthTokens? = null

    @Volatile
    private var loaded = false

    override fun accessToken(): String? = current()?.accessToken

    override fun refreshToken(): String? = current()?.refreshToken

    override fun save(tokens: AuthTokens) = synchronized(lock) {
        preferences.edit()
            .putString(KEY_ACCESS, cipher.encrypt(tokens.accessToken))
            .putString(KEY_REFRESH, cipher.encrypt(tokens.refreshToken))
            .putString(KEY_EXPIRES, tokens.expiresAt)
            .commit()
        cached = tokens
        loaded = true
    }

    override fun clear() = synchronized(lock) {
        preferences.edit().remove(KEY_ACCESS).remove(KEY_REFRESH).remove(KEY_EXPIRES).commit()
        cached = null
        loaded = true
    }

    private fun current(): AuthTokens? {
        if (loaded) return cached
        return synchronized(lock) {
            if (!loaded) {
                val access = preferences.getString(KEY_ACCESS, null)?.let(cipher::decryptOrNull)
                val refresh = preferences.getString(KEY_REFRESH, null)?.let(cipher::decryptOrNull)
                cached = if (access != null && refresh != null) AuthTokens(access, refresh, preferences.getString(KEY_EXPIRES, null)) else null
                loaded = true
            }
            cached
        }
    }

    private companion object {
        const val PREFERENCES = "billlocket.auth"
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_EXPIRES = "expires_at"
        const val KEY_ALIAS = "billlocket.auth.tokens"
    }
}

class InMemoryTokenStore(initial: AuthTokens? = null) : TokenStore {
    @Volatile
    private var tokens: AuthTokens? = initial

    override fun accessToken(): String? = tokens?.accessToken
    override fun refreshToken(): String? = tokens?.refreshToken
    override fun save(tokens: AuthTokens) { this.tokens = tokens }
    override fun clear() { tokens = null }
}
