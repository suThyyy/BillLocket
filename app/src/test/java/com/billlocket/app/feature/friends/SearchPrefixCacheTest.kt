package com.billlocket.app.feature.friends

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchPrefixCacheTest {
    private fun user(name: String) = UserSearchItem(userId = "id-$name", userName = name, displayName = name.uppercase())

    private val ng = UserSearchResult("ng", listOf(user("nga"), user("nguyen_a"), user("nguyet"), user("ngoc")), complete = true)

    @Test
    fun `longer query is filtered in memory from a complete prefix`() {
        val cache = SearchPrefixCache()
        cache.put(ng)
        val hit = cache.lookup("ngu")!!
        assertEquals(listOf("nguyen_a", "nguyet"), hit.items.map { it.userName })
        assertEquals("ngu", hit.query)
        assertEquals(listOf("nguyen_a"), cache.lookup("Nguyen")!!.items.map { it.userName })
        assertEquals(emptyList<UserSearchItem>(), cache.lookup("ngx")!!.items)
    }

    @Test
    fun `incomplete answers are never used`() {
        val cache = SearchPrefixCache()
        cache.put(ng.copy(complete = false))
        assertNull(cache.lookup("ngu"))
        assertNull(cache.lookup("ng"))
    }

    @Test
    fun `shorter or unrelated queries miss`() {
        val cache = SearchPrefixCache()
        cache.put(UserSearchResult("ngu", listOf(user("nguyen_a")), complete = true))
        assertNull(cache.lookup("ng"))
        assertNull(cache.lookup("tha"))
    }

    @Test
    fun `the longest cached prefix wins`() {
        val cache = SearchPrefixCache()
        cache.put(ng)
        cache.put(UserSearchResult("nguy", listOf(user("nguyen_a"), user("nguyet")), complete = true))
        cache.put(UserSearchResult("ngu", listOf(user("nguyen_a")), complete = true))
        assertEquals(listOf("nguyen_a", "nguyet"), cache.lookup("nguye")!!.items.map { it.userName })
    }

    @Test
    fun `exact repeat returns the cached items and clear empties the cache`() {
        val cache = SearchPrefixCache()
        cache.put(ng)
        assertEquals(ng.items, cache.lookup(" NG ")!!.items)
        cache.clear()
        assertNull(cache.lookup("ng"))
    }

    @Test
    fun `queries are trimmed, lowercased and capped at 20 characters like the server`() {
        assertEquals("nguyen", normalizeSearchQuery("  NGUYEN "))
        assertEquals(20, normalizeSearchQuery("a".repeat(30)).length)
    }

    @Test
    fun `cache keeps at most maxEntries prefixes`() {
        val cache = SearchPrefixCache(maxEntries = 2)
        cache.put(UserSearchResult("aa", emptyList(), true))
        cache.put(UserSearchResult("bb", emptyList(), true))
        cache.put(UserSearchResult("cc", emptyList(), true))
        assertNull(cache.lookup("aa"))
        assertEquals(emptyList<UserSearchItem>(), cache.lookup("cc")!!.items)
    }
}
