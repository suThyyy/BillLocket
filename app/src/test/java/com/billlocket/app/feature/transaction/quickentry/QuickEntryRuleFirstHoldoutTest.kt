package com.billlocket.app.feature.transaction.quickentry

import com.billlocket.app.domain.model.Category
import com.billlocket.app.domain.model.TransactionType
import java.time.LocalDate
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Held-out measurement of rule-first Quick Entry on 120 sentences written without looking at the
 * rules or the original 100-sentence set (`src/test/resources/quick_entry_vi_holdout_120.json`).
 *
 * Measurement only: the sole assertion is that every sentence is processed without crashing.
 * `expectedAmount = null` marks noise; any local answer to it counts as silent_wrong.
 * `expectedCategoryId = null` (if ever used) skips category scoring for that case.
 */
class QuickEntryRuleFirstHoldoutTest {
    private class Stats {
        var total = 0
        var bypassed = 0
        var amountOk = 0
        var silentWrong = 0
        var typeOk = 0
        var dateOk = 0
        var categoryScored = 0
        var categoryOk = 0
        var accountScored = 0
        var accountOk = 0
        var exact = 0
    }

    @Test
    fun `measure rule-first on 120 held-out Vietnamese sentences`() {
        val categories = quickEntryEvalCategories()
        val accounts = quickEntryEvalAccounts()
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream("quick_entry_vi_holdout_120.json")) {
            "Missing quick_entry_vi_holdout_120.json test resource"
        }
        val root = JSONObject(stream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        val today = LocalDate.parse(root.getString("referenceToday"))
        val array = root.getJSONArray("cases")
        assertEquals("Dataset must contain exactly 120 cases", 120, array.length())

        val overall = Stats()
        val byGroup = LinkedHashMap<String, Stats>()
        val wrongCases = mutableListOf<String>()
        val silentWrongCases = mutableListOf<String>()
        val deferredCases = mutableListOf<String>()
        val crashes = mutableListOf<String>()

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val id = item.getInt("id")
            val group = item.getString("group")
            val text = item.getString("text")
            val expectedType = TransactionType.valueOf(item.getString("expectedType"))
            val expectedAmount = if (item.isNull("expectedAmount")) null else item.getLong("expectedAmount")
            val expectedDate = if (item.isNull("expectedDaysOffset")) null else today.minusDays(item.getLong("expectedDaysOffset"))
            val expectedCategoryId = if (item.isNull("expectedCategoryId")) null else item.getString("expectedCategoryId")
            val expectedAccountId = if (item.isNull("expectedAccountId")) null else item.getString("expectedAccountId")
            val g = byGroup.getOrPut(group) { Stats() }
            val targets = listOf(overall, g)
            targets.forEach { it.total++ }

            val local = try {
                QuickEntryRules.tryParseLocal(text, today, categories, accounts)
            } catch (t: Throwable) {
                crashes += "#$id [$group] ${t::class.java.simpleName}: ${t.message} text=\"$text\""
                null
            }
            if (local == null) {
                deferredCases += "#$id [$group] \"$text\""
                continue
            }
            targets.forEach { it.bypassed++ }

            val problems = mutableListOf<String>()
            val amtOk = expectedAmount != null && local.amount == expectedAmount
            if (amtOk) {
                targets.forEach { it.amountOk++ }
            } else {
                targets.forEach { it.silentWrong++ }
                problems += "AMOUNT got=${local.amount} exp=$expectedAmount"
            }
            val typeOk = local.type == expectedType
            if (typeOk) targets.forEach { it.typeOk++ } else problems += "TYPE got=${local.type} exp=$expectedType"
            val dateOk = expectedDate != null && local.date == expectedDate
            if (dateOk) targets.forEach { it.dateOk++ } else problems += "DATE got=${local.date} exp=$expectedDate"
            val catOk = if (expectedCategoryId == null) {
                true
            } else {
                targets.forEach { it.categoryScored++ }
                val ok = local.categoryId?.value == expectedCategoryId
                if (ok) targets.forEach { it.categoryOk++ } else problems += "CAT got=${categoryName(categories, local.categoryId?.value)} exp=${categoryName(categories, expectedCategoryId)}"
                ok
            }
            val accOk = if (expectedAccountId != null) {
                targets.forEach { it.accountScored++ }
                val ok = local.accountId?.value == expectedAccountId
                if (ok) targets.forEach { it.accountOk++ } else problems += "ACC got=${local.accountId?.value} exp=$expectedAccountId"
                ok
            } else {
                val ok = local.accountId == null
                if (!ok) problems += "ACC got=${local.accountId?.value} exp=null"
                ok
            }
            if (amtOk && typeOk && dateOk && catOk && accOk) {
                targets.forEach { it.exact++ }
            } else {
                val line = "#$id [$group] \"$text\" -> ${problems.joinToString("; ")}"
                wrongCases += line
                if (!amtOk) silentWrongCases += line
            }
        }

        fun pct(num: Int, den: Int): String =
            if (den == 0) "n/a" else String.format(Locale.US, "%.1f%%", num * 100.0 / den)

        fun StringBuilder.appendStats(label: String, s: Stats) {
            appendLine("[$label] total=${s.total}")
            appendLine("  Bypass rate       : ${s.bypassed} / ${s.total} (${pct(s.bypassed, s.total)}), deferred ${s.total - s.bypassed}")
            appendLine("  Amount accuracy   : ${s.amountOk} / ${s.bypassed} (${pct(s.amountOk, s.bypassed)})  silent_wrong=${s.silentWrong}")
            appendLine("  Type accuracy     : ${s.typeOk} / ${s.bypassed} (${pct(s.typeOk, s.bypassed)})")
            appendLine("  Date accuracy     : ${s.dateOk} / ${s.bypassed} (${pct(s.dateOk, s.bypassed)})")
            appendLine("  Category accuracy : ${s.categoryOk} / ${s.categoryScored} (${pct(s.categoryOk, s.categoryScored)})")
            appendLine("  Account accuracy  : ${s.accountOk} / ${s.accountScored} (${pct(s.accountOk, s.accountScored)}) [cases naming an account]")
            appendLine("  Exact all fields  : ${s.exact} / ${s.bypassed} (${pct(s.exact, s.bypassed)})")
        }

        val report = buildString {
            appendLine("=== N2 QuickEntry Rule-First HOLD-OUT (120 Vietnamese sentences) ===")
            appendStats("ALL", overall)
            byGroup.forEach { (name, s) -> appendStats(name, s) }
            appendLine("--- silent_wrong (rules answered, amount wrong): ${silentWrongCases.size} ---")
            silentWrongCases.forEach { appendLine("  $it") }
            appendLine("--- All wrong bypassed cases: ${wrongCases.size} ---")
            wrongCases.forEach { appendLine("  $it") }
            appendLine("--- Deferred to server: ${deferredCases.size} ---")
            deferredCases.forEach { appendLine("  $it") }
            if (crashes.isNotEmpty()) {
                appendLine("--- CRASHES: ${crashes.size} ---")
                crashes.forEach { appendLine("  $it") }
            }
        }
        println(report)

        assertEquals("Rules must not crash on any sentence:\n$report", 0, crashes.size)
    }

    private fun categoryName(categories: List<Category>, id: String?): String {
        if (id == null) return "null"
        val c = categories.firstOrNull { it.id.value == id } ?: return id
        return "${c.name}(${c.type})"
    }
}
