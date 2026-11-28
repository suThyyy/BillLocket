package com.billlocket.app.feature.transaction.ai.remote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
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

private class KeystoreSecretCipher(private val alias: String) {
    fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    fun decryptOrNull(encoded: String): String? = runCatching {
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
    }.getOrNull()

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
