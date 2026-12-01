package com.billlocket.app.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.text.Normalizer

/**
 * O3 (docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md): text stored in and matched against the FTS4 table
 * `transaction_search`.
 *
 * The FTS4 `simple` tokenizer only folds ASCII case, so a raw note "Cà phê" could not be found by
 * "ca phe", "CÀ PHÊ" or even "phe". Notes are therefore indexed in a folded form: lower case, Vietnamese
 * diacritics removed (NFD + drop combining marks), `đ` -> `d`, and every non letter/digit turned into a
 * space. Queries are folded the same way, so matching is case- and diacritic-insensitive. The original
 * note stays in `transactions.note`; only the search index holds the folded copy.
 */
object SearchText {
    private val combiningMarks = Regex("\\p{Mn}+")
    private val separators = Regex("[^\\p{L}\\p{Nd}]+")

    fun normalize(text: String?): String {
        if (text.isNullOrBlank()) return ""
        val lower = text.lowercase().replace('đ', 'd')
        val stripped = combiningMarks.replace(Normalizer.normalize(lower, Normalizer.Form.NFD), "")
        return separators.replace(stripped, " ").trim()
    }

    /**
     * FTS4 MATCH expression for a user query: every word must appear as a word prefix
     * ("ca ph" matches "Cà phê sữa"). Returns null when the query has no searchable word.
     * Tokens contain only lower-case letters/digits, so they can never form MATCH operators.
     */
    fun matchQuery(query: String?): String? {
        val tokens = normalize(query).split(' ').filter { it.isNotEmpty() }
        return if (tokens.isEmpty()) null else tokens.joinToString(" ") { "$it*" }
    }

    /** Rebuilds `transaction_search` from `transactions` (migration 1 -> 2, backup restore). */
    fun rebuildIndex(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM transaction_search")
        val insert = db.compileStatement("INSERT INTO transaction_search (rowid, transaction_id, note) VALUES (?, ?, ?)")
        db.query("SELECT rowid, id, note FROM transactions").use { cursor ->
            while (cursor.moveToNext()) {
                insert.clearBindings()
                insert.bindLong(1, cursor.getLong(0))
                insert.bindString(2, cursor.getString(1))
                insert.bindString(3, normalize(if (cursor.isNull(2)) null else cursor.getString(2)))
                insert.executeInsert()
            }
        }
        insert.close()
    }
}
