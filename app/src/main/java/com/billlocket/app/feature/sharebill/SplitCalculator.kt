package com.billlocket.app.feature.sharebill

/**
 * Split rules shared with the backend (HOP-DONG-API §4, §6). Pure Kotlin; vectors in docs/07-mo-rong/split-vectors.json.
 * Callers pass participants already sorted by userId (ordinal) so the extra đồng lands on the same people as on the server.
 */
object SplitCalculator {
    const val MAX_TOTAL_MINOR = 1_000_000_000L
    const val MIN_PEOPLE = 2
    const val MAX_PEOPLE = 20

    /** Largest Remainder: base = T / n, the first R = T - base*n people get one more. */
    fun equal(total: Long, n: Int): List<Long> {
        require(n > 0) { "n must be positive" }
        require(total >= 0) { "total must not be negative" }
        val base = total / n
        val remainder = total - base * n
        return List(n) { i -> base + if (i < remainder) 1 else 0 }
    }

    /**
     * Custom-split editor: [locked] cells (index → amount) keep what the user typed; whatever is left is split
     * equally over the unlocked cells in index order. If locked cells already exceed the total, unlocked cells get 0
     * and [remaining] goes negative so the UI can flag it.
     */
    fun rebalance(total: Long, n: Int, locked: Map<Int, Long>): List<Long> {
        val unlocked = (0 until n).filterNot(locked::containsKey)
        val left = total - locked.values.sum()
        val spread = if (unlocked.isEmpty()) emptyList() else equal(left.coerceAtLeast(0), unlocked.size)
        val result = LongArray(n)
        locked.forEach { (index, amount) -> if (index in 0 until n) result[index] = amount }
        unlocked.forEachIndexed { k, index -> result[index] = spread[k] }
        return result.toList()
    }

    fun remaining(total: Long, shares: List<Long>): Long = total - shares.sum()

    /** Client-side mirror of the server checks for `splitMode=custom`; returns the problem `code` or null when valid. */
    fun validateCustom(total: Long, shares: List<Long>, hasDuplicateUser: Boolean = false): String? = when {
        hasDuplicateUser -> "DUPLICATE_PARTICIPANT"
        total !in 1..MAX_TOTAL_MINOR -> "VALIDATION_FAILED"
        shares.any { it < 0 } -> "VALIDATION_FAILED"
        shares.sum() != total -> "SPLIT_SUM_MISMATCH"
        else -> null
    }
}
