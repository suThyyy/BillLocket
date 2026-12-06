package com.billlocket.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.billlocket.app.R
import com.billlocket.app.network.userMessageRes
import com.billlocket.app.ui.common.BillLocketGroupCard
import com.billlocket.app.ui.common.BillLocketGroupItem
import com.billlocket.app.ui.common.BillLocketSectionCard

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AccountScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onFriends: () -> Unit,
    onFindFriends: () -> Unit,
    onShareBills: () -> Unit = {},
    onInbox: () -> Unit = {},
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    NotificationPermissionAfterSignIn(state.signedIn)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.account_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BillLocketSectionCard {
                Text(stringResource(R.string.account_section_profile), style = MaterialTheme.typography.titleMedium)
                if (!state.signedIn) {
                    Text(stringResource(R.string.account_signed_out_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onSignIn, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.auth_sign_in_or_register))
                    }
                } else {
                    if (state.loadingProfile) LinearProgressIndicator(Modifier.fillMaxWidth())
                    state.profile?.let { profile ->
                        Text(profile.displayName ?: profile.email, style = MaterialTheme.typography.titleLarge)
                        profile.userName?.let { Text("@$it", color = MaterialTheme.colorScheme.primary) }
                        Text(profile.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    state.error?.let { error ->
                        Text(stringResource(error.userMessageRes()), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = viewModel::loadProfile) { Text(stringResource(R.string.net_action_retry)) }
                    }
                    OutlinedButton(
                        onClick = viewModel::logout,
                        enabled = !state.busy,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.account_sign_out)) }
                    Text(stringResource(R.string.account_sign_out_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (state.signedIn) {
                BillLocketGroupCard {
                    BillLocketGroupItem(
                        title = stringResource(R.string.friends_title),
                        subtitle = stringResource(R.string.friends_entry_sub),
                        icon = Icons.Filled.Group,
                        onClick = onFriends,
                    )
                    HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    BillLocketGroupItem(
                        title = stringResource(R.string.find_friends_title),
                        subtitle = stringResource(R.string.find_friends_entry_sub),
                        icon = Icons.Filled.PersonAdd,
                        onClick = onFindFriends,
                    )
                    HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    BillLocketGroupItem(
                        title = stringResource(R.string.share_bill_list_title),
                        subtitle = stringResource(R.string.share_bill_entry_sub),
                        icon = Icons.Filled.Groups,
                        onClick = onShareBills,
                    )
                    HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    BillLocketGroupItem(
                        title = stringResource(R.string.inbox_title),
                        subtitle = stringResource(R.string.inbox_entry_sub),
                        icon = Icons.Filled.Notifications,
                        onClick = onInbox,
                    )
                }
            }
            BillLocketSectionCard {
                Text(stringResource(R.string.account_section_server), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.baseUrlInput,
                    onValueChange = viewModel::onBaseUrlChanged,
                    label = { Text(stringResource(R.string.account_server_url)) },
                    singleLine = true,
                    isError = state.baseUrlInvalid,
                    supportingText = {
                        Text(
                            if (state.baseUrlInvalid) stringResource(R.string.account_server_url_invalid)
                            else stringResource(R.string.account_server_url_hint, state.defaultBaseUrl),
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = viewModel::saveBaseUrl, shape = RoundedCornerShape(16.dp)) { Text(stringResource(R.string.action_save)) }
                    OutlinedButton(onClick = viewModel::resetBaseUrl, shape = RoundedCornerShape(16.dp)) { Text(stringResource(R.string.account_server_url_reset)) }
                }
                if (state.baseUrlSaved) Text(stringResource(R.string.account_server_url_saved), color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AuthScreen(onBack: () -> Unit, onDone: () -> Unit, viewModel: AuthViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    val register = state.mode == AuthMode.REGISTER
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (register) R.string.auth_register else R.string.auth_sign_in)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                AuthMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.mode == mode,
                        onClick = { viewModel.setMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, AuthMode.entries.size),
                    ) { Text(stringResource(if (mode == AuthMode.LOGIN) R.string.auth_sign_in else R.string.auth_register)) }
                }
            }
            AuthField(
                value = state.email,
                onChange = viewModel::onEmail,
                label = stringResource(R.string.auth_email),
                error = if (AuthFieldError.EMAIL in state.fieldErrors) stringResource(R.string.auth_error_email) else null,
                keyboardType = KeyboardType.Email,
            )
            if (register) {
                AuthField(
                    value = state.userName,
                    onChange = viewModel::onUserName,
                    label = stringResource(R.string.auth_username),
                    error = if (AuthFieldError.USER_NAME in state.fieldErrors) stringResource(R.string.auth_error_username) else null,
                    hint = stringResource(R.string.auth_username_hint),
                )
                AuthField(
                    value = state.displayName,
                    onChange = viewModel::onDisplayName,
                    label = stringResource(R.string.auth_display_name),
                    error = if (AuthFieldError.DISPLAY_NAME in state.fieldErrors) stringResource(R.string.auth_error_display_name) else null,
                    keyboardType = KeyboardType.Text,
                )
            }
            AuthField(
                value = state.password,
                onChange = viewModel::onPassword,
                label = stringResource(R.string.auth_password),
                error = if (AuthFieldError.PASSWORD in state.fieldErrors) {
                    stringResource(if (register) R.string.auth_error_password_rules else R.string.auth_error_password_required)
                } else null,
                hint = if (register) stringResource(R.string.auth_password_hint) else null,
                keyboardType = KeyboardType.Password,
                password = true,
            )
            if (register) {
                AuthField(
                    value = state.confirmPassword,
                    onChange = viewModel::onConfirmPassword,
                    label = stringResource(R.string.auth_confirm_password),
                    error = if (AuthFieldError.PASSWORD_MISMATCH in state.fieldErrors) stringResource(R.string.auth_error_password_mismatch) else null,
                    keyboardType = KeyboardType.Password,
                    password = true,
                )
            }
            when (state.message) {
                AuthMessage.INVALID_CREDENTIALS -> Text(stringResource(R.string.auth_error_credentials), color = MaterialTheme.colorScheme.error)
                AuthMessage.REGISTERED_VERIFY_EMAIL -> Text(stringResource(R.string.auth_registered_verify), color = MaterialTheme.colorScheme.primary)
                null -> Unit
            }
            state.serverDetails.forEach { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            state.error?.let { Text(stringResource(it.userMessageRes()), color = MaterialTheme.colorScheme.error) }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Button(
                onClick = viewModel::submit,
                enabled = !state.busy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(if (register) R.string.auth_register else R.string.auth_sign_in)) }
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    error: String?,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Ascii,
    password: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = (error ?: hint)?.let { text -> { Text(text) } },
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Android 13+: ask for POST_NOTIFICATIONS once, right after the user signs in (friend requests and bills need it). */
@Composable
private fun NotificationPermissionAfterSignIn(signedIn: Boolean) {
    if (android.os.Build.VERSION.SDK_INT < 33) return
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(signedIn) {
        if (!signedIn) return@LaunchedEffect
        val preferences = context.getSharedPreferences("billlocket.push", android.content.Context.MODE_PRIVATE)
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted && !preferences.getBoolean("asked_post_notifications", false)) {
            preferences.edit().putBoolean("asked_post_notifications", true).apply()
            launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
