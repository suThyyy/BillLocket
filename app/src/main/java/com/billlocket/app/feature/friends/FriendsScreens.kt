package com.billlocket.app.feature.friends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.billlocket.app.R
import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import com.billlocket.app.network.userMessageRes
import com.billlocket.app.ui.common.BillLocketEmptyState

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun FriendsScreen(onBack: () -> Unit, onFindFriends: () -> Unit, viewModel: FriendsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(context.getString(it.userMessageRes()))
            viewModel.clearError()
        }
    }
    var confirmUnfriend by remember { mutableStateOf<RemoteFriendshipEntity?>(null) }
    confirmUnfriend?.let { friend ->
        AlertDialog(
            onDismissRequest = { confirmUnfriend = null },
            title = { Text(stringResource(R.string.friends_unfriend_title)) },
            text = { Text(stringResource(R.string.friends_unfriend_message, friend.otherDisplayName)) },
            dismissButton = { TextButton(onClick = { confirmUnfriend = null }) { Text(stringResource(R.string.action_cancel)) } },
            confirmButton = {
                Button(onClick = {
                    viewModel.remove(friend.id)
                    confirmUnfriend = null
                }) { Text(stringResource(R.string.friends_action_unfriend)) }
            },
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.friends_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !state.refreshing) { Icon(Icons.Filled.Refresh, stringResource(R.string.friends_refresh)) }
                    IconButton(onClick = onFindFriends) { Icon(Icons.Filled.PersonAdd, stringResource(R.string.find_friends_title)) }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = state.tab.ordinal) {
                FriendsView.entries.forEach { view ->
                    Tab(
                        selected = state.tab == view,
                        onClick = { viewModel.selectTab(view) },
                        text = { Text(stringResource(view.titleRes()), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            if (state.refreshing && !state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.items.isEmpty() -> Box(Modifier.fillMaxSize().padding(16.dp)) {
                    BillLocketEmptyState(
                        icon = Icons.Filled.Group,
                        title = stringResource(state.tab.emptyRes()),
                        message = stringResource(R.string.friends_empty_hint),
                        actionLabel = stringResource(R.string.find_friends_title),
                        onAction = onFindFriends,
                    )
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.items, key = { it.id }) { friend ->
                        val busy = friend.id in state.busyIds
                        PersonRow(name = friend.otherDisplayName, userName = friend.otherUserName) {
                            when (state.tab) {
                                FriendsView.FRIENDS -> TextButton(onClick = { confirmUnfriend = friend }, enabled = !busy) {
                                    Text(stringResource(R.string.friends_action_unfriend))
                                }
                                FriendsView.INCOMING -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { viewModel.reject(friend.id) }, enabled = !busy) { Text(stringResource(R.string.friends_action_reject)) }
                                    Button(onClick = { viewModel.accept(friend.id) }, enabled = !busy) { Text(stringResource(R.string.friends_action_accept)) }
                                }
                                FriendsView.OUTGOING -> OutlinedButton(onClick = { viewModel.remove(friend.id) }, enabled = !busy) {
                                    Text(stringResource(R.string.friends_action_cancel_request))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun FindFriendsScreen(onBack: () -> Unit, viewModel: FindFriendsViewModel = hiltViewModel()) {
    val search by viewModel.search.collectAsState()
    val actions by viewModel.actions.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(actions.error) {
        actions.error?.let {
            snackbar.showSnackbar(context.getString(it.userMessageRes()))
            viewModel.clearError()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.find_friends_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = search.query,
                onValueChange = viewModel::onQueryChanged,
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                label = { Text(stringResource(R.string.find_friends_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            if (search.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            search.error?.let { Text(stringResource(it.userMessageRes()), color = MaterialTheme.colorScheme.error) }
            val normalized = normalizeSearchQuery(search.query)
            when {
                normalized.length < MIN_SEARCH_LENGTH -> Text(stringResource(R.string.find_friends_min_chars), color = MaterialTheme.colorScheme.onSurfaceVariant)
                search.items.isEmpty() && !search.loading && search.shownQuery.isNotEmpty() ->
                    Text(stringResource(R.string.find_friends_no_result), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(search.items, key = { it.userId }) { item ->
                    val busy = item.userId in actions.busyUserIds
                    PersonRow(name = item.displayName, userName = item.userName) {
                        when (item.friendship) {
                            SearchFriendship.FRIENDS -> Text(stringResource(R.string.find_friends_status_friends), color = MaterialTheme.colorScheme.primary)
                            SearchFriendship.PENDING_OUTGOING -> Text(stringResource(R.string.find_friends_status_sent), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            SearchFriendship.PENDING_INCOMING -> Button(onClick = { viewModel.accept(item) }, enabled = !busy && item.friendshipId != null) {
                                Text(stringResource(R.string.friends_action_accept))
                            }
                            null -> OutlinedButton(onClick = { viewModel.sendRequest(item) }, enabled = !busy) {
                                Text(stringResource(R.string.find_friends_action_add))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonRow(name: String, userName: String, trailing: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), contentColor = MaterialTheme.colorScheme.primary) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Text(name.firstOrNull()?.uppercase() ?: "?", style = MaterialTheme.typography.titleMedium)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("@$userName", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            trailing()
        }
    }
}

private fun FriendsView.titleRes(): Int = when (this) {
    FriendsView.FRIENDS -> R.string.friends_tab_friends
    FriendsView.INCOMING -> R.string.friends_tab_incoming
    FriendsView.OUTGOING -> R.string.friends_tab_outgoing
}

private fun FriendsView.emptyRes(): Int = when (this) {
    FriendsView.FRIENDS -> R.string.friends_empty_friends
    FriendsView.INCOMING -> R.string.friends_empty_incoming
    FriendsView.OUTGOING -> R.string.friends_empty_outgoing
}
