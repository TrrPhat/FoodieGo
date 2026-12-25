package com.app.foodiego.viewmodel

import com.app.foodiego.model.Restaurant

/**
 * Remembers the last few filtered place lists so that changing the mood, or coming back to a screen,
 * does not download the whole catalogue again. Main thread only.
 *
 * A list is dropped when the store's data changes and after [maxAgeMs], so other people's reviews still arrive.
 */
class PlaceListCache(
    private var catalogue: List<Restaurant>,
    private val maxAgeMs: Long = 5 * 60 * 1000L,
    private val now: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    private class Entry(val places: List<Restaurant>, val savedAt: Long)

    private val entries = LinkedHashMap<String, Entry>()
    private var version = 0

    /** Call with the store's values once it is not loading. A new [all] is what a sync has just downloaded. */
    fun sync(version: Int, all: List<Restaurant>) {
        val synced = all !== catalogue
        if (version == this.version && !synced) return
        entries.clear()
        this.version = version
        catalogue = all
        if (synced) save(UNFILTERED, all)
    }

    fun has(key: String): Boolean = entries[key]?.let { now() - it.savedAt < maxAgeMs } == true

    suspend fun get(key: String, load: suspend () -> List<Restaurant>): List<Restaurant> {
        if (has(key)) return entries.getValue(key).places
        val startedAt = version
        val places = load()
        if (startedAt == version) save(key, places)
        return places
    }

    private fun save(key: String, places: List<Restaurant>) {
        entries.remove(key)
        entries[key] = Entry(places, now())
        if (entries.size > MAX_ENTRIES) entries.remove(entries.keys.first())
    }

    companion object {
        /** What [FoodieStore.filterQuery] gives when nothing is filtered: the same list as a full sync. */
        const val UNFILTERED = "budget=all&sort=suggested"
        private const val MAX_ENTRIES = 8
    }
}

fun PlaceListCache.follow(store: FoodieStore) {
    if (!store.loading) sync(store.refreshVersion, store.restaurants)
}

suspend fun PlaceListCache.search(store: FoodieStore, query: String, category: String, budget: String, sort: String): List<Restaurant> {
    follow(store)
    return get(store.filterQuery(query, category, budget, sort)) { store.search(query, category, budget, sort) }
}
