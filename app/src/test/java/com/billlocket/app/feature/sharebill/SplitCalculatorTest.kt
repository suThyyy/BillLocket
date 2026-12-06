package com.billlocket.app.feature.sharebill

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Reads the shared vectors. `src/test/resources/split-vectors.json` is a copy of docs/07-mo-rong/split-vectors.json
 * (the backend xUnit tests read the same file); the docs copy wins when both exist.
 */
class SplitCalculatorTest {
    private val vectors: JSONObject by lazy {
        val docs = listOf("../docs/07-mo-rong/split-vectors.json", "docs/07-mo-rong/split-vectors.json")
            .map { java.io.File(it) }.firstOrNull { it.exists() }
        val text = docs?.readText(Charsets.UTF_8)
            ?: requireNotNull(javaClass.classLoader!!.getResource("split-vectors.json")).readText(Charsets.UTF_8)
        JSONObject(text)
    }

    private fun JSONArray.longs(): List<Long> = List(length()) { getLong(it) }

    @Test
    fun `equal split matches every shared vector`() {
        val cases = vectors.getJSONArray("equal")
        assertTrue(cases.length() >= 4)
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val total = case.getLong("total")
            val actual = SplitCalculator.equal(total, case.getInt("n"))
            assertEquals("equal[$i]", case.getJSONArray("expected").longs(), actual)
            assertEquals(total, actual.sum())
            assertTrue(actual.max() - actual.min() <= 1)
        }
    }

    @Test
    fun `custom validation matches every shared vector`() {
        val cases = vectors.getJSONArray("custom")
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val error = SplitCalculator.validateCustom(
                total = case.getLong("total"),
                shares = case.getJSONArray("shares").longs(),
                hasDuplicateUser = case.optBoolean("duplicateUser", false),
            )
            if (case.getBoolean("valid")) assertEquals("custom[$i]", null, error)
            else assertEquals("custom[$i]", case.getString("error"), error)
        }
    }

    @Test
    fun `custom rebalance matches every shared vector`() {
        val cases = vectors.getJSONObject("customRebalance").getJSONArray("cases")
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val lockedJson = case.getJSONObject("locked")
            val locked = lockedJson.keys().asSequence().associate { it.toInt() to lockedJson.getLong(it) }
            val actual = SplitCalculator.rebalance(case.getLong("total"), case.getInt("n"), locked)
            assertEquals("rebalance[$i]", case.getJSONArray("expected").longs(), actual)
            assertEquals(0L, SplitCalculator.remaining(case.getLong("total"), actual))
        }
    }

    @Test
    fun `over-locked cells leave the unlocked ones at zero and a negative remainder`() {
        val shares = SplitCalculator.rebalance(100, 3, mapOf(0 to 80L, 1 to 40L))
        assertEquals(listOf(80L, 40L, 0L), shares)
        assertEquals(-20L, SplitCalculator.remaining(100, shares))
        assertEquals("SPLIT_SUM_MISMATCH", SplitCalculator.validateCustom(100, shares))
    }

    @Test
    fun `all cells locked keeps them as typed`() {
        assertEquals(listOf(10L, 20L), SplitCalculator.rebalance(100, 2, mapOf(0 to 10L, 1 to 20L)))
    }
}
