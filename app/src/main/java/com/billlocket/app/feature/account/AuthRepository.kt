package com.billlocket.app.feature.account

import com.billlocket.app.feature.inbox.DeviceTokenRegistrar
import com.billlocket.app.network.BackendException
import com.billlocket.app.network.BackendHttp
import com.billlocket.app.network.SessionManager
import com.billlocket.app.network.TokenStore
import com.billlocket.app.network.parseAuthTokens
import com.billlocket.app.network.toJsonBody
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

data class UserProfile(
    val userId: String,
    val email: String,
    val userName: String?,
    val displayName: String?,
)

fun parseUserProfile(json: JSONObject) = UserProfile(
    userId = json.getString("userId"),
    email = json.optString("email"),
    userName = json.optString("userName").ifBlank { null }.takeUnless { json.isNull("userName") },
    displayName = json.optString("displayName").ifBlank { null }.takeUnless { json.isNull("displayName") },
)

@Singleton
class AuthRepository @Inject constructor(
    private val http: BackendHttp,
    private val session: SessionManager,
    private val tokens: TokenStore,
    private val devices: DeviceTokenRegistrar,
) {
    val signedIn: StateFlow<Boolean> = session.signedIn

    suspend fun register(email: String, password: String, displayName: String, userName: String) {
        val body = JSONObject()
            .put("email", email.trim())
            .put("password", password)
            .put("displayName", displayName.trim())
            .put("userName", userName.trim())
        http.expectSuccess(http.request("auth/register").post(body.toJsonBody()).build())
    }

    suspend fun login(email: String, password: String) {
        val body = JSONObject().put("email", email.trim()).put("password", password)
        val result = http.expectSuccess(http.request("auth/login").post(body.toJsonBody()).build())
        session.onSignedIn(parseAuthTokens(result.text()))
    }

    /** Best effort on the server; the local session and cached server data are always cleared. */
    suspend fun logout() {
        devices.unregister()
        val refreshToken = tokens.refreshToken()
        if (refreshToken != null) {
            try {
                http.execute(http.request("auth/logout").post(JSONObject().put("refreshToken", refreshToken).toJsonBody()).build())
            } catch (_: BackendException) {
            }
        }
        session.signOutLocally()
    }

    suspend fun me(): UserProfile = parseUserProfile(http.expectSuccess(http.request("users/me").get().build()).json())
}
