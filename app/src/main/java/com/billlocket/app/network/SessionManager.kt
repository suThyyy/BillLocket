package com.billlocket.app.network

import android.content.Context
import androidx.work.WorkManager
import com.billlocket.app.data.local.dao.RemoteDao
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject

const val SYNC_WORK_TAG = "sync"

/**
 * Owns the signed-in state. Server data cached in Room belongs to one account: it is wiped (one
 * transaction) on logout, on an expired session and when a different user signs in. The personal
 * expense book is never touched.
 */
@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tokens: TokenStore,
    private val remoteDao: RemoteDao,
) : SessionInvalidator {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val _signedIn = MutableStateFlow(tokens.accessToken() != null)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    /** `sub` of the signed-in user (GUID, lower case), used to tell "me" apart in share bills. */
    fun currentUserId(): String? = preferences.getString(KEY_LAST_USER_ID, null) ?: tokens.accessToken()?.let(::jwtSubject)

    suspend fun onSignedIn(newTokens: AuthTokens) = withContext(Dispatchers.IO) {
        val userId = jwtSubject(newTokens.accessToken)
        val previous = preferences.getString(KEY_LAST_USER_ID, null)
        if (previous != null && previous != userId) wipeRemoteData()
        tokens.save(newTokens)
        preferences.edit().putString(KEY_LAST_USER_ID, userId).apply()
        _signedIn.value = true
    }

    suspend fun signOutLocally() = withContext(Dispatchers.IO) {
        tokens.clear()
        wipeRemoteData()
        preferences.edit().remove(KEY_LAST_USER_ID).apply()
        _signedIn.value = false
    }

    override fun onSessionExpired() {
        runBlocking { signOutLocally() }
    }

    private suspend fun wipeRemoteData() {
        remoteDao.clearAllRemote()
        runCatching { WorkManager.getInstance(context).cancelAllWorkByTag(SYNC_WORK_TAG) }
    }

    private companion object {
        const val PREFERENCES = "billlocket.session"
        const val KEY_LAST_USER_ID = "last_user_id"
    }
}

/** `sub` claim of a JWT without verifying it (the server does); null if the token is not a JWT. */
fun jwtSubject(token: String): String? = runCatching {
    val payload = token.split('.')[1]
    JSONObject(String(Base64.getUrlDecoder().decode(payload), Charsets.UTF_8)).optString("sub").ifBlank { null }
}.getOrNull()
