package com.billlocket.app.network

import android.content.Context
import android.os.Build
import com.billlocket.app.feature.transaction.ai.remote.isValidBaseUrl
import com.billlocket.app.feature.transaction.ai.remote.normalizeBaseUrl
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Backend base URL (without `/api/v1`), editable in Settings > Account & server. */
@Singleton
class BackendSettingsStore @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val _baseUrl = MutableStateFlow(read())
    val baseUrl: StateFlow<String> = _baseUrl.asStateFlow()

    fun currentBaseUrl(): String = _baseUrl.value

    /** Returns false (and keeps the old value) when [raw] is not an absolute http(s) URL. Blank resets to default. */
    fun save(raw: String): Boolean {
        if (raw.isBlank()) {
            preferences.edit().remove(KEY_BASE_URL).apply()
            _baseUrl.value = read()
            return true
        }
        if (!isValidBaseUrl(raw)) return false
        preferences.edit().putString(KEY_BASE_URL, normalizeBaseUrl(raw)).apply()
        _baseUrl.value = read()
        return true
    }

    private fun read(): String = preferences.getString(KEY_BASE_URL, null) ?: defaultBackendBaseUrl()

    private companion object {
        const val PREFERENCES = "billlocket.backend"
        const val KEY_BASE_URL = "base_url"
    }
}

/** Emulator reaches the host via 10.0.2.2; a real phone uses `adb reverse tcp:5087 tcp:5087`. */
fun defaultBackendBaseUrl(emulator: Boolean = isProbablyEmulator()): String =
    if (emulator) "http://10.0.2.2:5087" else "http://127.0.0.1:5087"

fun isProbablyEmulator(): Boolean =
    Build.FINGERPRINT.startsWith("generic") ||
        Build.FINGERPRINT.contains("emulator") ||
        Build.HARDWARE.contains("goldfish") ||
        Build.HARDWARE.contains("ranchu") ||
        Build.MODEL.contains("Emulator") ||
        Build.MODEL.contains("Android SDK built for") ||
        Build.PRODUCT.contains("sdk_gphone") ||
        Build.PRODUCT.contains("emulator") ||
        Build.PRODUCT.contains("simulator")

fun apiUrl(baseUrl: String, path: String): String = "${normalizeBaseUrl(baseUrl)}/api/v1/${path.trimStart('/')}"
