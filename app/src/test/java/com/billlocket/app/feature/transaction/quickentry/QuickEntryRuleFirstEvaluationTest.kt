package com.billlocket.app.feature.transaction.quickentry

import com.billlocket.app.domain.model.Account
import com.billlocket.app.domain.model.Category
import com.billlocket.app.domain.model.TransactionType
import java.time.LocalDate
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Evaluates N2 rule-first Quick Entry on 100 realistic Vietnamese sentences
 * (`src/test/resources/quick_entry_vi_100.json`).
 *
 * Prints real bypass rate and per-field accuracy on bypassed sentences without inflating numbers.
 * Hard invariant: whenever local rules answer, the amount must never be silently wrong.
 */
class QuickEntryRuleFirstEvaluationTest {
    private val categories: List<Category> = quickEntryEvalCategories()
    private val accounts: List<Account> = quickEntryEvalAccounts()

    @Test
    fun `evaluate rule-first bypass rate and accuracy on 100 Vietnamese sentences`() {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream("quick_entry_vi_100.json")) {
            "Missing quick_entry_vi_100.json test resource"
        }
        val root = JSONObject(stream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        val today = LocalDate.parse(root.getString("referenceToday"))
        val array = root.getJSONArray("cases")
        assertEquals("Dataset must contain exactly 100 cases", 100, array.length())

        var total = 0
        var bypassed = 0
        var amountCorrect = 0
        var silentWrongAmounts = 0
        var typeCorrect = 0
        var dateCorrect = 0
        var categoryCorrect = 0
        var accountExpectedCount = 0
        var accountCorrect = 0
        var exactAllFields = 0

        val groupTotals = LinkedHashMap<String, Int>()
        val groupBypassed = LinkedHashMap<String, Int>()
        val mismatches = mutableListOf<String>()

        val startedNanos = System.nanoTime()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val id = item.getInt("id")
            val group = item.getString("group")
            val text = item.getString("text")
            val expectedType = TransactionType.valueOf(item.getString("expectedType"))
            val expectedAmount = if (item.isNull("expectedAmount")) null else item.getLong("expectedAmount")
            val expectedDate = if (item.isNull("expectedDaysOffset")) null else today.minusDays(item.getLong("expectedDaysOffset"))
            val expectedCategoryId = item.getString("expectedCategoryId")
            val expectedAccountId = if (item.isNull("expectedAccountId")) null else item.getString("expectedAccountId")

            total++
            groupTotals[group] = (groupTotals[group] ?: 0) + 1

            val local = QuickEntryRules.tryParseLocal(text, today, categories, accounts) ?: continue
            bypassed++
            groupBypassed[group] = (groupBypassed[group] ?: 0) + 1

            val amtOk = expectedAmount != null && local.amount == expectedAmount
            if (amtOk) {
                amountCorrect++
            } else {
                silentWrongAmounts++
                mismatches += "#$id AMOUNT wrong: got=${local.amount} exp=$expectedAmount text=\"$text\""
            }

            val typeOk = local.type == expectedType
            if (typeOk) typeCorrect++ else mismatches += "#$id TYPE wrong: got=${local.type} exp=$expectedType text=\"$text\""

            val dateOk = expectedDate != null && local.date == expectedDate
            if (dateOk) dateCorrect++ else mismatches += "#$id DATE wrong: got=${local.date} exp=$expectedDate text=\"$text\""

            val catOk = local.categoryId?.value == expectedCategoryId
            if (catOk) categoryCorrect++ else mismatches += "#$id CAT wrong: got=${local.categoryId?.value} exp=$expectedCategoryId text=\"$text\""

            val accOk = if (expectedAccountId != null) {
                accountExpectedCount++
                val ok = local.accountId?.value == expectedAccountId
                if (ok) accountCorrect++ else mismatches += "#$id ACC wrong: got=${local.accountId?.value} exp=$expectedAccountId text=\"$text\""
                ok
            } else {
                local.accountId == null
            }

            if (amtOk && typeOk && dateOk && catOk && accOk) exactAllFields++
        }
        val elapsedMs = (System.nanoTime() - startedNanos) / 1_000_000.0

        fun pct(num: Int, den: Int): String =
            if (den == 0) "0.0%" else String.format(Locale.US, "%.1f%%", num * 100.0 / den)

        val report = buildString {
            appendLine("=== N2 QuickEntry Rule-First Evaluation (100 Vietnamese sentences) ===")
            appendLine("Total cases         : $total")
            appendLine("Bypassed locally    : $bypassed / $total (${pct(bypassed, total)})")
            appendLine("Deferred to server  : ${total - bypassed} / $total (${pct(total - bypassed, total)})")
            appendLine("Amount accuracy     : $amountCorrect / $bypassed (${pct(amountCorrect, bypassed)}) [silent_wrong=$silentWrongAmounts]")
            appendLine("Type accuracy       : $typeCorrect / $bypassed (${pct(typeCorrect, bypassed)})")
            appendLine("Date accuracy       : $dateCorrect / $bypassed (${pct(dateCorrect, bypassed)})")
            appendLine("Category accuracy   : $categoryCorrect / $bypassed (${pct(categoryCorrect, bypassed)})")
            appendLine("Account accuracy    : $accountCorrect / $accountExpectedCount (${pct(accountCorrect, accountExpectedCount)})")
            appendLine("Exact all-field hit : $exactAllFields / $bypassed (${pct(exactAllFields, bypassed)})")
            appendLine(String.format(Locale.US, "Total rule latency  : %.2f ms (avg %.3f ms/sentence)", elapsedMs, elapsedMs / total))
            for ((g, count) in groupTotals) {
                val b = groupBypassed[g] ?: 0
                appendLine("  group %-11s : bypassed %d / %d (%s)".format(Locale.US, g, b, count, pct(b, count)))
            }
            if (mismatches.isNotEmpty()) {
                appendLine("--- Mismatches on bypassed cases ---")
                mismatches.forEach { appendLine("  $it") }
            }
        }
        println(report)

        assertTrue("Expected at least 1 bypassed sentence", bypassed > 0)
        assertEquals("Rules must never return a silently wrong amount:\n$report", 0, silentWrongAmounts)
    }
}
