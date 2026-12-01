package com.billlocket.app.data.repository

import androidx.sqlite.db.SimpleSQLiteQuery
import com.billlocket.app.data.local.SearchText
import com.billlocket.app.domain.model.PageRequest
import com.billlocket.app.domain.model.TransactionFilter

/**
 * O1 (docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md): builds the SQL that replaces "load every transaction,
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
 * Note search, two variants:
 * - `useFts = false` (O1 only): `LIKE '%q%'` keeps the legacy substring meaning, but SQLite LIKE folds
 *   case for ASCII only and must test rows one by one.
 * - `useFts = true` (O3): `t.id IN (SELECT .. FROM transaction_search WHERE .. MATCH ?)`. The FTS4
 *   inverted index returns only matching rows, which are then looked up by primary key and sorted.
 *   Matching is per word prefix on folded text ([SearchText]): "ca phe" finds "Cà phê", "di cho" finds
 *   "Đi chợ"; a fragment inside a word ("afe" in "cafe") no longer matches.
 */
internal object TransactionPageQuery {
    fun build(filter: TransactionFilter, page: PageRequest, useFts: Boolean = true): SimpleSQLiteQuery {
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
        filter.noteQuery?.trim()?.takeIf { it.isNotEmpty() }?.let { query ->
            if (useFts) {
                val match = SearchText.matchQuery(query)
                if (match == null) {
                    where += "0" // nothing searchable (e.g. only punctuation)
                } else {
                    where += "t.id IN (SELECT transaction_id FROM transaction_search WHERE transaction_search MATCH ?)"
                    args += match
                }
            } else {
                where += "t.note LIKE ? ESCAPE '\\'"
                args += "%" + escapeLike(query) + "%"
            }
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
