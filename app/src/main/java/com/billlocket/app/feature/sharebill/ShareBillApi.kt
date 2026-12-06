package com.billlocket.app.feature.sharebill

import com.billlocket.app.data.local.entity.RemoteShareBillEntity
import com.billlocket.app.data.local.entity.RemoteShareBillParticipantEntity
import com.billlocket.app.data.local.entity.RemoteShareBillWithParticipants
import com.billlocket.app.feature.friends.parseIsoMillis
import com.billlocket.app.network.BackendHttp
import com.billlocket.app.network.PageFetch
import com.billlocket.app.network.fetchPage
import com.billlocket.app.network.optStringOrNull
import com.billlocket.app.network.toJsonBody
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONArray
import org.json.JSONObject

data class ShareBillDto(val bill: RemoteShareBillWithParticipants, val deleted: Boolean)

data class CreatedShareBill(val dto: ShareBillDto, val serverTimingMs: Double?, val replayed: Boolean)

/** `Server-Timing: app;dur=12.3` (§4.1.8) → 12.3. */
fun parseServerTimingApp(header: String?): Double? = header?.split(',')
    ?.map { it.trim() }
    ?.firstOrNull { it.startsWith("app") }
    ?.split(';')
    ?.firstNotNullOfOrNull { part -> part.trim().takeIf { it.startsWith("dur=") }?.removePrefix("dur=")?.toDoubleOrNull() }

/** 409 NOT_FRIENDS lists who is not an accepted friend (§4.1.4). */
fun com.billlocket.app.network.BackendException.Http.notFriendUserIds(): List<String> {
    val array = problem?.optJSONArray("userIds") ?: return emptyList()
    return List(array.length()) { array.optString(it) }.filter { it.isNotBlank() }
}

fun parseShareBill(json: JSONObject): ShareBillDto {
    val id = json.getString("id")
    val creator = json.optJSONObject("createdBy") ?: JSONObject()
    val participants = json.optJSONArray("participants") ?: JSONArray()
    val bill = RemoteShareBillEntity(
        id = id,
        title = json.optString("title"),
        currencyCode = json.optString("currencyCode", "VND"),
        totalAmountMinor = json.optLong("totalAmountMinor"),
        splitMode = json.optString("splitMode", "equal"),
        status = json.optString("status", "open"),
        createdByUserId = creator.optString("userId"),
        createdByUserName = creator.optString("userName"),
        createdByDisplayName = creator.optStringOrNull("displayName") ?: creator.optString("userName"),
        clientTransactionId = json.optStringOrNull("clientTransactionId"),
        createdAt = parseIsoMillis(json.optStringOrNull("createdAt")) ?: 0L,
        updatedAt = parseIsoMillis(json.optStringOrNull("updatedAt")) ?: 0L,
    )
    val rows = List(participants.length()) { index ->
        val p = participants.getJSONObject(index)
        RemoteShareBillParticipantEntity(
            shareBillId = id,
            userId = p.getString("userId"),
            userName = p.optString("userName"),
            displayName = p.optStringOrNull("displayName") ?: p.optString("userName"),
            shareAmountMinor = p.optLong("shareAmountMinor"),
            paidStatus = p.optString("paidStatus", "unpaid"),
            claimedPaidAt = parseIsoMillis(p.optStringOrNull("claimedPaidAt")),
            confirmedAt = parseIsoMillis(p.optStringOrNull("confirmedAt")),
            sortOrder = index,
        )
    }
    return ShareBillDto(RemoteShareBillWithParticipants(bill, rows), json.optBoolean("deleted", false))
}

sealed interface ShareBillSplit {
    /** [includeMe]=false: the owner pays nothing but still sees the bill and counts toward 2–20 people (§4.1.5). */
    data class Equal(val participantUserIds: List<String>, val includeMe: Boolean = true) : ShareBillSplit
    data class Custom(val shares: List<Pair<String, Long>>) : ShareBillSplit
}

data class CreateShareBillRequest(
    val title: String,
    val totalAmountMinor: Long,
    val split: ShareBillSplit,
    val clientTransactionId: String?,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("title", title)
        .put("totalAmountMinor", totalAmountMinor)
        .apply { clientTransactionId?.let { put("clientTransactionId", it) } }
        .apply {
            when (split) {
                is ShareBillSplit.Equal -> {
                    put("splitMode", "equal")
                    put("participantUserIds", JSONArray(split.participantUserIds))
                    put("includeMe", split.includeMe)
                }
                is ShareBillSplit.Custom -> {
                    put("splitMode", "custom")
                    put("shares", JSONArray(split.shares.map { (userId, amount) -> JSONObject().put("userId", userId).put("amountMinor", amount) }))
                }
            }
        }
}

@Singleton
class ShareBillApi @Inject constructor(private val http: BackendHttp) {
    suspend fun list(cursor: String?, ifNoneMatch: String?): PageFetch<ShareBillDto> =
        http.fetchPage(http.url("share-bills"), cursor, ifNoneMatch, ::parseShareBill)

    suspend fun get(id: String): ShareBillDto = parseShareBill(http.expectSuccess(http.request("share-bills/${id.safe()}").get().build()).json())

    suspend fun create(request: CreateShareBillRequest, idempotencyKey: String): CreatedShareBill {
        val result = http.expectSuccess(
            http.request("share-bills").header(IDEMPOTENCY_KEY, idempotencyKey).post(request.toJson().toJsonBody()).build(),
        )
        return CreatedShareBill(
            dto = parseShareBill(result.json()),
            serverTimingMs = parseServerTimingApp(result.headers["Server-Timing"]),
            replayed = result.headers["Idempotent-Replayed"].equals("true", ignoreCase = true),
        )
    }

    suspend fun claimPaid(id: String, idempotencyKey: String): ShareBillDto = post("share-bills/${id.safe()}/participants/me/claim-paid", idempotencyKey)

    suspend fun confirm(id: String, userId: String, idempotencyKey: String): ShareBillDto =
        post("share-bills/${id.safe()}/participants/${userId.safe()}/confirm", idempotencyKey)

    suspend fun cancel(id: String) {
        http.expectSuccess(http.request("share-bills/${id.safe()}").delete().build())
    }

    private suspend fun post(path: String, idempotencyKey: String): ShareBillDto =
        parseShareBill(http.expectSuccess(http.request(path).header(IDEMPOTENCY_KEY, idempotencyKey).post(JSONObject().toJsonBody()).build()).json())

    private fun String.safe(): String = also { require(SAFE_ID.matches(it)) { "Unexpected id" } }

    companion object {
        const val IDEMPOTENCY_KEY = "Idempotency-Key"
        private val SAFE_ID = Regex("[A-Za-z0-9-]{1,64}")
    }
}
