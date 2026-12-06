package com.billlocket.app.feature.transaction.ai.remote

import android.content.Context
import com.billlocket.app.security.KeystoreSecretCipher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AiServiceSettings(
    /** Receipt reading and photo suggestions. */
    val enabled: Boolean = false,
    /** Quick entry from a typed or spoken sentence. */
    val entriesEnabled: Boolean = false,
    val baseUrl: String = "",
    val hasToken: Boolean = false,
) {
    val isConfigured: Boolean get() = baseUrl.isNotBlank() && hasToken
}

/**
 * Connection settings for the BillLocket AI service. The device token is encrypted with an
 * Android Keystore key; app data is already excluded from Android backup (ADR-014).
 */
@Singleton
class AiServiceSettingsStore @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val cipher = KeystoreSecretCipher(KEY_ALIAS)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AiServiceSettings> = _settings.asStateFlow()

    fun token(): String? = preferences.getString(KEY_TOKEN, null)?.let(cipher::decryptOrNull)

    /** [token] null keeps the saved token, blank removes it. Null switches keep their value. */
    fun save(enabled: Boolean? = null, baseUrl: String, token: String? = null, entriesEnabled: Boolean? = null) {
        val editor = preferences.edit()
            .putString(KEY_BASE_URL, normalizeBaseUrl(baseUrl))
        enabled?.let { editor.putBoolean(KEY_ENABLED, it) }
        entriesEnabled?.let { editor.putBoolean(KEY_ENTRIES_ENABLED, it) }
        when {
            token == null -> Unit
            token.isBlank() -> editor.remove(KEY_TOKEN)
            else -> editor.putString(KEY_TOKEN, cipher.encrypt(token.trim()))
        }
        editor.apply()
        _settings.value = read()
    }

    private fun read() = AiServiceSettings(
        enabled = preferences.getBoolean(KEY_ENABLED, false),
        entriesEnabled = preferences.getBoolean(KEY_ENTRIES_ENABLED, false),
        baseUrl = preferences.getString(KEY_BASE_URL, "").orEmpty(),
        hasToken = preferences.contains(KEY_TOKEN),
    )

    private companion object {
        const val PREFERENCES = "billlocket.ai_service"
        const val KEY_ENABLED = "receipts.enabled"
        const val KEY_ENTRIES_ENABLED = "entries.enabled"
        const val KEY_BASE_URL = "base_url"
        const val KEY_TOKEN = "device_token"
        const val KEY_ALIAS = "billlocket.ai_service.token"
    }
}

fun normalizeBaseUrl(raw: String): String = raw.trim().trimEnd('/')

/** True for an absolute http(s) URL with a host and no query or fragment. */
fun isValidBaseUrl(raw: String): Boolean {
    val uri = runCatching { java.net.URI(normalizeBaseUrl(raw)) }.getOrNull() ?: return false
    return uri.scheme in setOf("http", "https") && !uri.host.isNullOrBlank() && uri.rawQuery == null && uri.rawFragment == null
}
