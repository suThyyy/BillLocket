package com.billlocket.app.network

import androidx.annotation.StringRes
import com.billlocket.app.R

/** Maps a failure to a user message by problem `code` (never by `title`), HOP-DONG-API §0. */
@StringRes
fun Throwable.userMessageRes(): Int = when (this) {
    is BackendException.Network -> R.string.net_error_offline
    is BackendException.Http -> when {
        code == "ALREADY_FRIENDS" -> R.string.net_error_already_friends
        code == "REQUEST_ALREADY_PENDING" -> R.string.net_error_request_pending
        code == "REQUEST_NOT_ALLOWED" -> R.string.net_error_request_not_allowed
        code == "CONCURRENCY_CONFLICT" -> R.string.net_error_conflict
        code == "REQUEST_NOT_PENDING" -> R.string.net_error_request_not_pending
        code == "USER_NOT_FOUND" || status == 404 -> R.string.net_error_not_found
        status == 401 -> R.string.net_error_session
        status == 403 -> R.string.net_error_forbidden
        status == 409 -> R.string.net_error_conflict
        status == 429 -> R.string.net_error_rate_limited
        status >= 500 -> R.string.net_error_server
        else -> R.string.net_error_generic
    }
    is IllegalArgumentException -> R.string.net_error_bad_url
    else -> R.string.net_error_generic
}
