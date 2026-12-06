package com.billlocket.app.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billlocket.app.network.BackendException
import com.billlocket.app.network.BackendSettingsStore
import com.billlocket.app.network.defaultBackendBaseUrl
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountUiState(
    val baseUrlInput: String = "",
    val defaultBaseUrl: String = "",
    val baseUrlInvalid: Boolean = false,
    val baseUrlSaved: Boolean = false,
    val signedIn: Boolean = false,
    val profile: UserProfile? = null,
    val loadingProfile: Boolean = false,
    val busy: Boolean = false,
    val error: Throwable? = null,
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val settings: BackendSettingsStore,
) : ViewModel() {
    private val _state = MutableStateFlow(
        AccountUiState(baseUrlInput = settings.currentBaseUrl(), defaultBaseUrl = defaultBackendBaseUrl(), signedIn = auth.signedIn.value),
    )
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            auth.signedIn.collect { signedIn ->
                _state.update { it.copy(signedIn = signedIn, profile = if (signedIn) it.profile else null) }
                if (signedIn) loadProfile()
            }
        }
    }

    fun onBaseUrlChanged(value: String) = _state.update { it.copy(baseUrlInput = value.take(200), baseUrlInvalid = false, baseUrlSaved = false) }

    fun saveBaseUrl() {
        val ok = settings.save(_state.value.baseUrlInput)
        _state.update { it.copy(baseUrlInput = settings.currentBaseUrl(), baseUrlInvalid = !ok, baseUrlSaved = ok) }
    }

    fun resetBaseUrl() {
        settings.save("")
        _state.update { it.copy(baseUrlInput = settings.currentBaseUrl(), baseUrlInvalid = false, baseUrlSaved = true) }
    }

    fun loadProfile() {
        if (_state.value.loadingProfile) return
        _state.update { it.copy(loadingProfile = true, error = null) }
        viewModelScope.launch {
            try {
                val profile = auth.me()
                _state.update { it.copy(profile = profile) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e) }
            } finally {
                _state.update { it.copy(loadingProfile = false) }
            }
        }
    }

    fun logout() {
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                auth.logout()
            } finally {
                _state.update { it.copy(busy = false, profile = null) }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }
}

enum class AuthMode { LOGIN, REGISTER }

enum class AuthMessage { INVALID_CREDENTIALS, REGISTERED_VERIFY_EMAIL }

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val userName: String = "",
    val displayName: String = "",
    val fieldErrors: Set<AuthFieldError> = emptySet(),
    val busy: Boolean = false,
    val message: AuthMessage? = null,
    val serverDetails: List<String> = emptyList(),
    val error: Throwable? = null,
    val done: Boolean = false,
)

@HiltViewModel
class AuthViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun setMode(mode: AuthMode) = _state.update { it.copy(mode = mode, fieldErrors = emptySet(), message = null, serverDetails = emptyList(), error = null) }

    fun onEmail(value: String) = edit { it.copy(email = value.take(254)) }
    fun onPassword(value: String) = edit { it.copy(password = value.take(128)) }
    fun onConfirmPassword(value: String) = edit { it.copy(confirmPassword = value.take(128)) }
    fun onUserName(value: String) = edit { it.copy(userName = value.lowercase().take(20)) }
    fun onDisplayName(value: String) = edit { it.copy(displayName = value.take(100)) }

    private fun edit(transform: (AuthUiState) -> AuthUiState) =
        _state.update { transform(it).copy(fieldErrors = emptySet(), message = null, serverDetails = emptyList(), error = null) }

    fun submit() {
        val s = _state.value
        if (s.busy) return
        val errors = when (s.mode) {
            AuthMode.LOGIN -> AuthValidation.validateLogin(s.email, s.password)
            AuthMode.REGISTER -> AuthValidation.validateRegister(s.email, s.password, s.confirmPassword, s.userName, s.displayName)
        }
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        _state.update { it.copy(busy = true, message = null, error = null, serverDetails = emptyList()) }
        viewModelScope.launch {
            try {
                if (s.mode == AuthMode.REGISTER) {
                    auth.register(s.email, s.password, s.displayName, s.userName)
                    try {
                        auth.login(s.email, s.password)
                    } catch (e: BackendException.Http) {
                        if (e.status != 401) throw e
                        _state.update { it.copy(mode = AuthMode.LOGIN, message = AuthMessage.REGISTERED_VERIFY_EMAIL) }
                        return@launch
                    }
                } else {
                    auth.login(s.email, s.password)
                }
                _state.update { it.copy(done = true, password = "", confirmPassword = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackendException.Http) {
                when {
                    e.status == 401 -> _state.update { it.copy(message = AuthMessage.INVALID_CREDENTIALS) }
                    e.status == 400 -> _state.update { it.copy(serverDetails = validationDetails(e), error = if (validationDetails(e).isEmpty()) e else null) }
                    else -> _state.update { it.copy(error = e) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = e) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /** ASP.NET ValidationProblem: `errors` is an object of string arrays; the server text is shown as is. */
    private fun validationDetails(e: BackendException.Http): List<String> {
        val errors = e.problem?.optJSONObject("errors") ?: return emptyList()
        return errors.keys().asSequence().flatMap { key ->
            val array = errors.optJSONArray(key) ?: return@flatMap emptySequence()
            (0 until array.length()).asSequence().map { array.optString(it) }
        }.filter { it.isNotBlank() }.toList()
    }
}
