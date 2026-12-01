package com.billlocket.app.feature.transaction.quickentry

import com.billlocket.app.domain.model.TransactionType
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

/**
 * Deterministic parsing of a quick-entry sentence (docs/06-ky-thuat/20 §3.3, step 1). Runs on the device,
 * offline, and wins over the AI service for amount and date because rules cannot hallucinate.
 *
 * Mirrors `app/vn_numbers.py` of the AI service for money. Numbers written as words
 * ("hai lăm nghìn") are left to the service.
 */
object QuickEntryRules {
    private val token = Regex("""\d+(?:[.,]\d+)*|\p{L}+|%""")
    private val separator = Regex("[.,]")

    private val big = mapOf(
        "tỷ" to 1_000_000_000L, "tỉ" to 1_000_000_000L, "ty" to 1_000_000_000L, "billion" to 1_000_000_000L,
        "triệu" to 1_000_000L, "trieu" to 1_000_000L, "tr" to 1_000_000L, "củ" to 1_000_000L, "cu" to 1_000_000L,
        "million" to 1_000_000L,
    )
    private val small = setOf("nghìn", "ngàn", "nghin", "ngan", "k", "thousand")
    private val hundred = setOf("trăm", "tram", "hundred")
    private val currency = setOf("đ", "đồng", "dong", "vnd", "vnđ", "d")
    // "1 triệu 2 lần" is a count, not the tail of "1 triệu 2".
    private val countNouns = setOf(
        "lần", "bữa", "người", "cái", "chiếc", "món", "ngày", "tháng", "năm", "giờ", "phút", "tuần",
        "chai", "lon", "ly", "cốc", "suất", "phần", "vé", "hộp", "gói", "kg", "times", "people",
    )

    private val relativeDays = listOf(
        "hôm kia" to 2L, "hom kia" to 2L,
        "hôm qua" to 1L, "hom qua" to 1L, "yesterday" to 1L,
        "hôm nay" to 0L, "hom nay" to 0L, "today" to 0L,
    )
    private val weekdays = listOf(
        DayOfWeek.MONDAY to listOf("thứ hai", "thứ 2", "thu hai", "thu 2", "monday"),
        DayOfWeek.TUESDAY to listOf("thứ ba", "thứ 3", "thu ba", "thu 3", "tuesday"),
        DayOfWeek.WEDNESDAY to listOf("thứ tư", "thứ 4", "thu tu", "thu 4", "wednesday"),
        DayOfWeek.THURSDAY to listOf("thứ năm", "thứ 5", "thu nam", "thu 5", "thursday"),
        DayOfWeek.FRIDAY to listOf("thứ sáu", "thứ 6", "thu sau", "thu 6", "friday"),
        DayOfWeek.SATURDAY to listOf("thứ bảy", "thứ 7", "thu bay", "thu 7", "saturday"),
        DayOfWeek.SUNDAY to listOf("chủ nhật", "chu nhat", "sunday"),
    )
    private val incomeWords = listOf(
        "nhận lương", "nhan luong", "lương", "luong", "thưởng", "thuong", "được cho", "duoc cho", "được tặng",
        "hoàn tiền", "hoan tien", "thu nhập", "thu nhap", "tiền lãi", "tien lai", "salary", "income", "refund",
    )

    /** Every money amount written in [text], in order. */
    fun amounts(text: String): List<Long> {
        val lower = text.lowercase(Locale.ROOT)
        val tokens = token.findAll(lower).toList()

        // The token at [index] if only whitespace separates it from the one before.
        fun adjacent(index: Int): String? {
            if (index <= 0 || index >= tokens.size) return null
            val gap = lower.substring(tokens[index - 1].range.last + 1, tokens[index].range.first)
            return tokens[index].value.takeIf { gap.isBlank() }
        }

        val found = mutableListOf<Long>()
        var i = 0
        while (i < tokens.size) {
            val value = tokens[i].value
            if (!value[0].isDigit()) {
                i++
                continue
            }
            val parsed = parseLiteral(value)
            if (parsed == null) {
                i++
                continue
            }
            val (number, decimals) = parsed
            val unit = adjacent(i + 1)
            when {
                unit in big -> {
                    val scale = big.getValue(unit!!)
                    var amount = number * scale
                    i += 2
                    val rest = adjacent(i)
                    // "1 triệu 2" / "1tr2" = 1.2 million, "1 triệu 250 nghìn" = 1.25 million.
                    if (decimals == 0 && rest != null && rest.all(Char::isDigit) && rest.length <= 3) {
                        val after = adjacent(i + 1)
                        if (after in small) {
                            amount += rest.toLong() * 1000
                            i += 2
                        } else if (after !in countNouns && after !in big && after !in hundred && after != "%") {
                            amount += rest.toLong() * (scale / pow10(rest.length))
                            i += 1
                        }
                    }
                    if (adjacent(i) in currency) i++
                    found += amount.toLong()
                }
                unit in hundred -> {
                    i += 2
                    val after = adjacent(i)
                    if (after in small) {
                        i++
                        if (adjacent(i) in currency) i++
                        found += (number * 100_000).toLong()
                    } else if (after in currency) {
                        i++
                        found += (number * 100).toLong()
                    }
                }
                unit in small -> {
                    i += 2
                    if (adjacent(i) in currency) i++
                    found += (number * 1000).toLong()
                }
                unit in currency -> {
                    i += 2
                    found += number.toLong()
                }
                unit == "%" -> i += 2
                else -> {
                    // "45.000" or a bare 10 000+ is money; "2" or "1,5" alone is not.
                    if ((decimals == 0 && separator.containsMatchIn(value)) || number >= 10_000) found += number.toLong()
                    i++
                }
            }
        }
        return found.filter { it in 1..MAX_AMOUNT }
    }

    /** The single amount in [text], or null when there is none or more than one. */
    fun amount(text: String): Long? = amounts(text).distinct().singleOrNull()

    /** "hôm qua", "thứ bảy"… resolved against [today]; null if absent or contradictory. */
    fun date(text: String, today: LocalDate): LocalDate? {
        val lower = text.lowercase(Locale.ROOT)
        val candidates = buildSet {
            relativeDays.filter { (phrase, _) -> lower.containsWord(phrase) }.forEach { (_, back) -> add(today.minusDays(back)) }
            weekdays.filter { (_, phrases) -> phrases.any { lower.containsWord(it) } }.forEach { (day, _) ->
                // The most recent such day, today included: past entries only.
                add(today.minusDays(((today.dayOfWeek.value - day.value + 7) % 7).toLong()))
            }
        }
        return candidates.singleOrNull()
    }

    /** INCOME when the sentence clearly describes money coming in; null leaves the type as it is. */
    fun type(text: String): TransactionType? {
        val lower = text.lowercase(Locale.ROOT)
        return TransactionType.INCOME.takeIf { incomeWords.any { lower.containsWord(it) } }
    }

    /** "174.960" = 174960 (thousands separator), "1,5" = 1.5. Returns the value and decimal places. */
    private fun parseLiteral(literal: String): Pair<Double, Int>? {
        val separators = separator.findAll(literal).map { it.value }.toList()
        if (separators.isEmpty()) return literal.toDoubleOrNull()?.let { it to 0 }
        val groups = literal.split(separator)
        if (separators.size == 1) {
            val (head, tail) = groups
            return if (tail.length == 3) "$head$tail".toDoubleOrNull()?.let { it to 0 }
            else "$head.$tail".toDoubleOrNull()?.let { it to tail.length }
        }
        if (separators.toSet().size == 1 && groups.drop(1).all { it.length == 3 }) {
            return groups.joinToString("").toDoubleOrNull()?.let { it to 0 }
        }
        val last = maxOf(literal.lastIndexOf('.'), literal.lastIndexOf(','))
        val whole = literal.substring(0, last).replace(separator, "")
        val fraction = literal.substring(last + 1)
        return "$whole.$fraction".toDoubleOrNull()?.let { it to fraction.length }
    }

    private fun pow10(exponent: Int): Long = (1..exponent).fold(1L) { acc, _ -> acc * 10 }

    private fun String.containsWord(phrase: String): Boolean {
        var from = 0
        while (true) {
            val at = indexOf(phrase, from)
            if (at < 0) return false
            val before = getOrNull(at - 1)
            val after = getOrNull(at + phrase.length)
            if ((before == null || !before.isLetterOrDigit()) && (after == null || !after.isLetterOrDigit())) return true
            from = at + 1
        }
    }

    const val MAX_AMOUNT = 1_000_000_000L
}
