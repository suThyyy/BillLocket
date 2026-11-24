package com.billlocket.app.data.repository

import androidx.sqlite.db.SimpleSQLiteQuery
import com.billlocket.app.domain.model.PageRequest
import com.billlocket.app.domain.model.TransactionFilter

/**
 * O1 (docs/21-PERFORMANCE-MEASUREMENT-PLAN.md): builds the SQL that replaces "load every transaction,
 * filter/sort/take in Kotlin". Filtering, ordering and the LIMIT run inside SQLite, and only
 * `limit + 1` rows (one extra to know whether a next page exists) are materialised.
 *
 * Index choice (verified with EXPLAIN QUERY PLAN):
 * - With a date range, `deleted_at IS NULL AND local_date_epoch_day BETWEEN ..` seeks
 *   `index_transactions_deleted_at_local_date_epoch_day`; the matching set is small (days/months).
 * - Without a range, the unary `+` on `+t.deleted_at` stops SQLite from picking that index (nearly every
 *   row has deleted_at NULL), so it walks `index_transactions_occurred_at_id` backwards in ORDER BY order
 *   and stops after LIMIT rows: no full read and no TEMP B-TREE sort.
 *
 * Keyset pagination: the cursor `(occurred_at, id)` of the last row replaces OFFSET.
 *
 * Note search keeps the legacy "contains" meaning via LIKE. SQLite LIKE folds case for ASCII only,
 * whereas Kotlin `contains(ignoreCase = true)` also folds e.g. "Đ"/"đ"; full-text search (O3) addresses
 * Vietnamese case/diacritics properly.
 */
internal object TransactionPageQuery {
    fun build(filter: TransactionFilter, page: PageRequest): SimpleSQLiteQuery {
        val where = mutableListOf<String>()
        val args = mutableListOf<Any>()

        val range = filter.range
        if (range != null) {
            where += "t.deleted_at IS NULL"
            where += "t.local_date_epoch_day BETWEEN ? AND ?"
            args += range.startEpochDay
            args += range.endInclusiveEpochDay
        } else {
            where += "+t.deleted_at IS NULL"
        }
        filter.type?.let { where += "t.type = ?"; args += it.name }
        filter.accountId?.let { where += "t.account_id = ?"; args += it.value }
        filter.categoryId?.let { where += "t.category_id = ?"; args += it.value }
        filter.noteQuery?.trim()?.takeIf { it.isNotEmpty() }?.let {
            where += "t.note LIKE ? ESCAPE '\\'"
            args += "%" + escapeLike(it) + "%"
        }
        page.before?.let { cursor ->
            where += "(t.occurred_at < ? OR (t.occurred_at = ? AND t.id < ?))"
            args += cursor.epochMillis
            args += cursor.epochMillis
            args += cursor.id
        }
        args += page.limit + 1

        val sql = """
            SELECT t.id, t.type, t.amount_minor, t.currency_code, t.account_id, t.category_id, t.note,
              t.occurred_at, t.local_date_epoch_day, t.zone_id,
              (SELECT i.content_uri FROM transaction_images i
                WHERE i.transaction_id = t.id ORDER BY i.position, i.id LIMIT 1) AS thumbnail_uri
            FROM transactions t
            WHERE ${where.joinToString(" AND ")}
            ORDER BY t.occurred_at DESC, t.id DESC
            LIMIT ?
        """.trimIndent()
        return SimpleSQLiteQuery(sql, args.toTypedArray())
    }

    /** Makes `%`, `_` and `\` in user input literal for `LIKE .. ESCAPE '\'`. */
    fun escapeLike(value: String): String =
        value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
