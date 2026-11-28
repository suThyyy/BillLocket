package com.billlocket.app.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billlocket.app.R
import com.billlocket.app.feature.transaction.ai.remote.AiServiceHttpClient
import com.billlocket.app.feature.transaction.ai.remote.AiServiceSettingsStore
import com.billlocket.app.feature.transaction.ai.remote.HealthCheck
import com.billlocket.app.feature.transaction.ai.remote.interpretHealth
import com.billlocket.app.feature.transaction.ai.remote.isValidBaseUrl
import com.billlocket.app.feature.transaction.ai.remote.normalizeBaseUrl
import com.billlocket.app.ui.common.BillLocketSectionCard
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AiSettingsMessage { SAVED, NEED_CONFIGURATION, BAD_URL, NEED_TOKEN }

data class AiAssistantSettingsState(
    val enabled: Boolean = false,
    val entriesEnabled: Boolean = false,
    val baseUrl: String = "",
    val tokenInput: String = "",
    val hasSavedToken: Boolean = false,
    val checking: Boolean = false,
    val check: HealthCheck? = null,
    val message: AiSettingsMessage? = null,
)

@HiltViewModel
class AiAssistantSettingsViewModel @Inject constructor(
    private val store: AiServiceSettingsStore,
    private val http: AiServiceHttpClient,
) : ViewModel() {
    private val _state = MutableStateFlow(
        store.settings.value.let {
            AiAssistantSettingsState(enabled = it.enabled, entriesEnabled = it.entriesEnabled, baseUrl = it.baseUrl, hasSavedToken = it.hasToken)
        }
    )
    val state = _state.asStateFlow()

    fun onBaseUrlChanged(value: String) = _state.update { it.copy(baseUrl = value.take(200), message = null, check = null) }

    fun onTokenChanged(value: String) = _state.update { it.copy(tokenInput = value.trim().take(200), message = null, check = null) }

    fun onEnabledChanged(enabled: Boolean) {
        if (!canEnable(enabled)) return
        store.save(enabled = enabled, baseUrl = store.settings.value.baseUrl)
        _state.update { it.copy(enabled = enabled, message = null) }
    }

    fun onEntriesEnabledChanged(enabled: Boolean) {
        if (!canEnable(enabled)) return
        store.save(entriesEnabled = enabled, baseUrl = store.settings.value.baseUrl)
        _state.update { it.copy(entriesEnabled = enabled, message = null) }
    }

    private fun canEnable(enabled: Boolean): Boolean {
        if (enabled && !store.settings.value.isConfigured) {
            _state.update { it.copy(message = AiSettingsMessage.NEED_CONFIGURATION) }
            return false
        }
        return true
    }

    fun save() {
        val current = _state.value
        if (!isValidBaseUrl(current.baseUrl)) {
            _state.update { it.copy(message = AiSettingsMessage.BAD_URL) }
            return
        }
        store.save(baseUrl = current.baseUrl, token = current.tokenInput.ifBlank { null })
        val saved = store.settings.value
        if (!saved.isConfigured) store.save(enabled = false, entriesEnabled = false, baseUrl = saved.baseUrl)
        _state.update {
            it.copy(
                baseUrl = saved.baseUrl,
                tokenInput = "",
                hasSavedToken = saved.hasToken,
                enabled = saved.enabled && saved.isConfigured,
                entriesEnabled = saved.entriesEnabled && saved.isConfigured,
                message = AiSettingsMessage.SAVED,
            )
        }
    }

    fun clearToken() {
        store.save(enabled = false, entriesEnabled = false, baseUrl = store.settings.value.baseUrl, token = "")
        _state.update { it.copy(enabled = false, entriesEnabled = false, hasSavedToken = false, tokenInput = "", check = null, message = null) }
    }

    fun testConnection() {
        val current = _state.value
        if (!isValidBaseUrl(current.baseUrl)) {
            _state.update { it.copy(message = AiSettingsMessage.BAD_URL) }
            return
        }
        val token = current.tokenInput.ifBlank { null } ?: store.token()
        if (token == null) {
            _state.update { it.copy(message = AiSettingsMessage.NEED_TOKEN) }
            return
        }
        _state.update { it.copy(checking = true, check = null, message = null) }
        viewModelScope.launch {
            val result = http.get("${normalizeBaseUrl(current.baseUrl)}/healthz", token)
            _state.update { it.copy(checking = false, check = interpretHealth(result)) }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AiAssistantSettingsScreen(onBack: () -> Unit, viewModel: AiAssistantSettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_ai_service)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BillLocketSectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.ai_service_enable), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.ai_service_enable_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = state.enabled, onCheckedChange = viewModel::onEnabledChanged)
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.ai_service_entries_enable), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.ai_service_entries_enable_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = state.entriesEnabled, onCheckedChange = viewModel::onEntriesEnabledChanged)
                }
            }
            BillLocketSectionCard {
                OutlinedTextField(
                    value = state.baseUrl,
                    onValueChange = viewModel::onBaseUrlChanged,
                    label = { Text(stringResource(R.string.ai_service_url)) },
                    placeholder = { Text(stringResource(R.string.ai_service_url_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.tokenInput,
                    onValueChange = viewModel::onTokenChanged,
                    label = { Text(stringResource(R.string.ai_service_token)) },
                    supportingText = if (state.hasSavedToken) {
                        { Text(stringResource(R.string.ai_service_token_saved)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = viewModel::save, shape = RoundedCornerShape(16.dp)) { Text(stringResource(R.string.ai_service_save)) }
                    OutlinedButton(onClick = viewModel::testConnection, enabled = !state.checking, shape = RoundedCornerShape(16.dp)) {
                        Text(stringResource(R.string.ai_service_test))
                    }
                    if (state.checking) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
                if (state.hasSavedToken) {
                    TextButton(onClick = viewModel::clearToken) { Text(stringResource(R.string.ai_service_clear_token)) }
                }
                state.message?.let { message ->
                    Text(
                        stringResource(
                            when (message) {
                                AiSettingsMessage.SAVED -> R.string.ai_service_saved
                                AiSettingsMessage.NEED_CONFIGURATION -> R.string.ai_service_need_config
                                AiSettingsMessage.BAD_URL -> R.string.ai_service_bad_url
                                AiSettingsMessage.NEED_TOKEN -> R.string.ai_service_check_need_token
                            }
                        ),
                        color = if (message == AiSettingsMessage.SAVED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                state.check?.let { check ->
                    Text(
                        stringResource(
                            when (check) {
                                HealthCheck.OK -> R.string.ai_service_check_ok
                                HealthCheck.MODELS_DOWN -> R.string.ai_service_check_models_down
                                HealthCheck.INVALID_TOKEN -> R.string.ai_service_check_invalid_token
                                HealthCheck.UNREACHABLE -> R.string.ai_service_check_unreachable
                                HealthCheck.CLEARTEXT_BLOCKED -> R.string.ai_service_check_cleartext
                            }
                        ),
                        color = if (check == HealthCheck.OK) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            BillLocketSectionCard {
                Text(stringResource(R.string.ai_service_privacy_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.ai_service_privacy),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
