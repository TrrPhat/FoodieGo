package com.app.foodiego.viewmodel

import com.app.foodiego.model.Restaurant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceListCacheTest {
    private var clock = 0L
    private var downloads = 0
    private fun cache(start: List<Restaurant> = emptyList()) = PlaceListCache(start, maxAgeMs = 1_000) { clock }
    private fun PlaceListCache.fetch(key: String, onLoad: () -> Unit = {}) = runBlocking { get(key) { downloads++; onLoad(); ArrayList() } }

    @Test fun sameFilterIsDownloadedOnce() {
        val cache = cache()
        val first = cache.fetch("a")
        assertSame(first, cache.fetch("a"))
        cache.fetch("b")
        cache.fetch("a")
        assertEquals(2, downloads)
    }

    @Test fun aSyncProvidesTheUnfilteredList() {
        val cache = cache()
        val synced = ArrayList<Restaurant>()
        cache.sync(1, synced)
        assertSame(synced, cache.fetch(PlaceListCache.UNFILTERED))
        assertEquals(0, downloads)
    }

    @Test fun aReviewDropsEveryListIncludingTheSyncedOne() {
        val cache = cache()
        val synced = ArrayList<Restaurant>()
        cache.sync(1, synced)
        cache.fetch("a")
        cache.sync(2, synced)
        cache.fetch("a")
        cache.fetch(PlaceListCache.UNFILTERED)
        assertEquals(3, downloads)
    }

    @Test fun aListThatWasAlreadyThereIsNotTrustedAsFresh() {
        val old = ArrayList<Restaurant>()
        val cache = cache(old)
        cache.sync(3, old)
        cache.fetch(PlaceListCache.UNFILTERED)
        assertEquals(1, downloads)
    }

    @Test fun listsExpire() {
        val cache = cache()
        cache.fetch("a")
        clock = 1_000
        cache.fetch("a")
        assertEquals(2, downloads)
    }

    @Test fun aDownloadOvertakenByAChangeIsNotKept() {
        val cache = cache()
        cache.fetch("a") { cache.sync(1, emptyList()) }
        cache.fetch("a")
        assertEquals(2, downloads)
    }

    @Test fun aFailureIsNotRemembered() {
        val cache = cache()
        assertTrue(runCatching { cache.fetch("a") { error("offline") } }.isFailure)
        cache.fetch("a")
        assertEquals(2, downloads)
    }
}
