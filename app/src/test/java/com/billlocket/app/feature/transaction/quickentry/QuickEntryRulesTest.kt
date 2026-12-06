package com.billlocket.app.feature.transaction.quickentry

import com.billlocket.app.domain.model.*
import com.billlocket.app.feature.transaction.ai.remote.QuickEntryResponseParser
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class QuickEntryRulesTest {
    // A Sunday.
    private val today = LocalDate.of(2026, 10, 18)

    @Test
    fun `amount shorthands`() {
        val cases = mapOf(
            "Ăn phở 50 nghìn tiền mặt hôm qua" to 50_000L,
            "đổ xăng 80k" to 80_000L,
            "nhận lương 12 triệu vào Vietcombank" to 12_000_000L,
            "tra sua 1tr2 bang momo" to 1_200_000L,
            "mua giày 1 triệu 2" to 1_200_000L,
            "tiền nhà 3 triệu 250 nghìn" to 3_250_000L,
            "điện 1,5 triệu" to 1_500_000L,
            "cafe 45.000đ" to 45_000L,
            "taxi 120000" to 120_000L,
            "sách 2 trăm nghìn" to 200_000L,
            "gửi xe 5 ngan" to 5_000L,
            "tiền học 2,5tr" to 2_500_000L,
            "an sang 35 nghin" to 35_000L,
            "trả góp 1 triệu rưỡi" to 1_500_000L,
            "đặt phòng 1tr4 ngày 15/10" to 1_400_000L,
        )
        cases.forEach { (text, expected) -> assertEquals(text, expected, QuickEntryRules.amount(text)) }
    }

    @Test
    fun `no amount when absent or ambiguous`() {
        assertNull(QuickEntryRules.amount("ăn phở với bạn"))
        assertNull(QuickEntryRules.amount("2 ly cà phê"))
        assertNull(QuickEntryRules.amount("ăn 50k rồi uống 30k"))
        // "1 triệu 2 lần" is a count, so only one million is money here.
        assertEquals(listOf(1_000_000L), QuickEntryRules.amounts("1 triệu 2 lần"))
    }

    @Test
    fun `relative dates`() {
        assertEquals(today.minusDays(1), QuickEntryRules.date("ăn phở hôm qua", today))
        assertEquals(today.minusDays(2), QuickEntryRules.date("hom kia di cho", today))
        assertEquals(today, QuickEntryRules.date("hôm nay đổ xăng", today))
        assertEquals(LocalDate.of(2026, 10, 17), QuickEntryRules.date("trà sữa chiều thứ bảy", today))
        assertEquals(LocalDate.of(2026, 10, 12), QuickEntryRules.date("thứ 2 mua sách", today))
        assertEquals(today, QuickEntryRules.date("chủ nhật đi chợ", today))
        assertNull(QuickEntryRules.date("đổ xăng 80k", today))
        assertNull(QuickEntryRules.date("hôm qua hay hôm nay nhỉ", today))
    }

    @Test
    fun `income words`() {
        assertEquals(TransactionType.INCOME, QuickEntryRules.type("Nhận lương 12 triệu"))
        assertEquals(TransactionType.INCOME, QuickEntryRules.type("duoc cho 500k"))
        assertEquals(TransactionType.INCOME, QuickEntryRules.type("được mẹ cho 500k"))
        assertEquals(TransactionType.INCOME, QuickEntryRules.type("nhận lì xì 500k"))
        assertNull(QuickEntryRules.type("lì xì cháu 200k"))
        assertNull(QuickEntryRules.type("ăn phở 50k"))
        // Whole words only: "thuong" must not match inside "thuongmai".
        assertNull(QuickEntryRules.type("mua đồ thuongmai"))
    }

    @Test
    fun `tryParseLocal defers absolute dates and uncertain bidirectional gift or transfer phrases`() {
        val cats = quickEntryEvalCategories()
        val accs = quickEntryEvalAccounts()

        val mustDefer = listOf(
            "hôm 15/10 đổ xăng 60k",
            "15/10 ăn phở 50k",
            "15-10 uống cà phê 35k",
            "15/10/2026 đổ xăng 80k",
            "ngày 15 mua sách 100k",
            "ngày 15/10 đặt phòng khách sạn 1tr4",
            "lì xì cháu 200k",
            "lì xì Tết 500k",
            "mừng cưới bạn 500k",
            "biếu bố mẹ 2 triệu",
            "cho mẹ 1 triệu",
            "cho cháu 200k",
        )
        for (sentence in mustDefer) {
            assertNull("Expected server fallback for: $sentence", QuickEntryRules.tryParseLocal(sentence, today, cats, accs))
        }

        // Clear direction cases remain handled locally.
        val salaryLocal = QuickEntryRules.tryParseLocal("Nhận lương 12 triệu vào Vietcombank", today, cats, accs)
        assertNotNull(salaryLocal)
        assertEquals(TransactionType.INCOME, salaryLocal!!.type)

        val momGaveLocal = QuickEntryRules.tryParseLocal("được mẹ cho 500k", today, cats, accs)
        assertNotNull(momGaveLocal)
        assertEquals(TransactionType.INCOME, momGaveLocal!!.type)

        val receivedLiXi = QuickEntryRules.tryParseLocal("được tặng lì xì 500k", today, cats, accs)
        assertNotNull(receivedLiXi)
        assertEquals(TransactionType.INCOME, receivedLiXi!!.type)

        val marketNotFlagged = QuickEntryRules.tryParseLocal("đi chợ 150k hôm qua", today, cats, accs)
        assertNotNull(marketNotFlagged)
        assertEquals(TransactionType.EXPENSE, marketNotFlagged!!.type)
    }

    private val food = Category(CategoryId("food"), "Ăn uống", TransactionType.EXPENSE, 0, null, 0, true, false)
    private val salary = Category(CategoryId("salary"), "Lương", TransactionType.INCOME, 0, null, 0, true, false)
    private val archived = Category(CategoryId("old"), "Cũ", TransactionType.EXPENSE, 0, null, 1, false, true)
    private val cash = Account(AccountId("cash"), "Tiền mặt", AccountType.CASH, Money(0, CurrencyCode.of("VND")), 0, false)

    @Test
    fun `rules win for amount and date, server fills the rest`() {
        val server = QuickEntryParse(
            type = TransactionType.EXPENSE,
            amount = 500_000L,
            categoryId = food.id,
            accountId = cash.id,
            date = today,
            note = "Phở",
        )
        val fill = mergeQuickEntry("Ăn phở 50 nghìn tiền mặt hôm qua", today, server, listOf(food, salary), listOf(cash))

        assertEquals(50_000L, fill.amount)
        assertTrue(fill.amountMismatch)
        assertEquals(today.minusDays(1), fill.date)
        assertEquals(food.id, fill.categoryId)
        assertEquals(cash.id, fill.accountId)
        assertEquals("Phở", fill.note)
    }

    @Test
    fun `category of the wrong type or archived is dropped`() {
        val wrongType = QuickEntryParse(TransactionType.INCOME, 1L, food.id, null, null, null)
        assertNull(mergeQuickEntry("x", today, wrongType, listOf(food, salary), emptyList()).categoryId)

        val old = QuickEntryParse(TransactionType.EXPENSE, null, archived.id, null, null, null)
        assertNull(mergeQuickEntry("x", today, old, listOf(food, archived), emptyList()).categoryId)
    }

    @Test
    fun `without the server only rules apply`() {
        val fill = mergeQuickEntry("nhận lương 12 triệu hôm qua", today, null, listOf(food, salary), listOf(cash))

        assertEquals(TransactionType.INCOME, fill.type)
        assertEquals(12_000_000L, fill.amount)
        assertEquals(today.minusDays(1), fill.date)
        assertNull(fill.categoryId)
        assertNull(fill.note)
        assertFalse(fill.amountMismatch)
    }

    @Test
    fun `response parser drops unknown ids and future dates`() {
        val body = """
            {"type":"EXPENSE","amount":80000,"category_id":"food","account_id":"stolen","date":"2026-10-19",
             "note":"  Đổ   xăng ","warnings":["AMOUNT_FROM_RULES"]}
        """.trimIndent()
        val parse = QuickEntryResponseParser.parse(body, setOf("food"), setOf("cash"), today)!!

        assertEquals(TransactionType.EXPENSE, parse.type)
        assertEquals(80_000L, parse.amount)
        assertEquals(food.id, parse.categoryId)
        assertNull(parse.accountId)
        assertNull(parse.date)
        assertEquals("Đổ xăng", parse.note)
        assertEquals(listOf("AMOUNT_FROM_RULES"), parse.warnings)

        assertNull(QuickEntryResponseParser.parse("not json", emptySet(), emptySet(), today))
        val outOfRange = QuickEntryResponseParser.parse("""{"type":"X","amount":0,"date":null}""", emptySet(), emptySet(), today)!!
        assertNull(outOfRange.type)
        assertNull(outOfRange.amount)
    }
}
