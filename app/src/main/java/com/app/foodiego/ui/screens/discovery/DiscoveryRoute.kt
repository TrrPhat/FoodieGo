package com.app.foodiego.ui.screens.discovery

import kotlinx.coroutines.isActive
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.common.MainEffect
import com.app.foodiego.viewmodel.FoodieStore
import com.app.foodiego.viewmodel.PlaceListCache
import com.app.foodiego.viewmodel.follow
import com.app.foodiego.viewmodel.search

import androidx.compose.runtime.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
fun DiscoveryRoute(search: Boolean, store: FoodieStore, places: PlaceListCache, query: String, category: String, budget: String, sort: String,
    mood: DiscoveryMood?, onMood: (DiscoveryMood?) -> Unit, onQuery: (String) -> Unit,
    onCategory: (String) -> Unit, onSort: (String) -> Unit, navigate: (String) -> Unit, sheet: (String) -> Unit, reset: () -> Unit) {
    var list by remember { mutableStateOf<List<Restaurant>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    MainEffect(query, category, budget, sort, mood, store.district, store.refreshVersion, retry) {
        loading = true; error = null
        try {
            places.follow(store)
            if (search && !places.has(store.filterQuery(query, category, budget, sort))) delay(250)
            // A new mood only asks for new suggestions; the list itself comes from memory
            val filtered = places.search(store, query, category, budget, sort)
            if (!search) {
                val recommended = store.recommendations(store.filterQuery(query, category, budget, sort), mood).first
                val ids = recommended.map { it.id }.toSet()
                list = (recommended + filtered.filterNot { it.id in ids }).distinctBy { it.id }
            } else list = filtered.distinctBy { it.id }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { store.reportFailure(failure); error = failure.message ?: "Không tải được quán." }
        finally { if (isActive) loading = false }
    }
    DiscoveryScreen(search, list, store, query, category, budget, sort, mood, onMood, onQuery, onCategory, onSort, navigate, sheet, reset,
        loading, error, { retry++ })
}
