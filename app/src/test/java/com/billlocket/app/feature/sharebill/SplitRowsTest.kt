package com.billlocket.app.feature.sharebill

import com.billlocket.app.data.local.entity.RemoteFriendshipEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitRowsTest {
    private val me = SplitPerson("b-me", "", "", isMe = true)
    private fun friend(id: String) = RemoteFriendshipEntity("f-$id", "accepted", null, id, id, id.uppercase(), 0, null, 0)

    private val base = CreateShareBillState(
        me = me,
        loading = false,
        title = "Lẩu",
        totalAmountMinor = 100_000,
        friends = listOf(friend("c-thy"), friend("a-an")),
        selected = setOf("c-thy", "a-an"),
    )

    @Test
    fun `equal preview sorts people by userId like the server`() {
        val rows = base.rows
        assertEquals(listOf("a-an", "b-me", "c-thy"), rows.map { it.person.userId })
        assertEquals(listOf(33_334L, 33_333L, 33_333L), rows.map { it.amount })
        assertTrue(base.canCreate)
    }

    @Test
    fun `includeMe false drops my row from the equal preview but still counts me in the group`() {
        val state = base.copy(includeMe = false)
        assertEquals(listOf(50_000L, 50_000L), state.rows.map { it.amount })
        assertEquals(3, state.peopleCount)
    }

    @Test
    fun `custom keeps edited cells and spreads the rest, create waits for a zero remainder`() {
        val custom = base.copy(mode = SplitMode.CUSTOM, locked = mapOf("c-thy" to 10_000L))
        assertEquals(listOf(45_000L, 45_000L, 10_000L), custom.rows.map { it.amount })
        assertEquals(0L, custom.remaining)
        assertTrue(custom.canCreate)

        val over = custom.copy(locked = mapOf("c-thy" to 80_000L, "a-an" to 30_000L))
        assertEquals(-10_000L, over.remaining)
        assertFalse(over.canCreate)
    }

    @Test
    fun `no friend selected or more than 20 people cannot create`() {
        assertFalse(base.copy(selected = emptySet()).canCreate)
        val many = (1..20).map { friend("u$it") }
        assertFalse(base.copy(friends = many, selected = many.map { it.otherUserId }.toSet()).canCreate)
    }
}
