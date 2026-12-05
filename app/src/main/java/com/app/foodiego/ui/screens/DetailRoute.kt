package com.app.foodiego.ui.screens

import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.DetailScreenSkeleton
import com.app.foodiego.ui.components.ErrorContent
import com.app.foodiego.ui.components.MainEffect
import com.app.foodiego.ui.components.UxFadeTransition
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

@Composable
fun DetailRoute(slug: String, store: FoodieStore, sheet: (String) -> Unit, navigate: (String) -> Unit) {
    var restaurant by remember(slug) { mutableStateOf<Restaurant?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var error by remember(slug) { mutableStateOf<String?>(null) }
    var retry by remember(slug) { mutableIntStateOf(0) }
    MainEffect(slug, store.refreshVersion, retry) {
        loading = true; error = null
        try {
            restaurant = store.loadRestaurant(slug)
            if (restaurant?.isOpenData == true) {
                store.clearReviews(slug)
            } else store.loadReviews(slug)
        }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { store.reportFailure(failure); error = failure.message ?: "Không tải được chi tiết quán." }
        finally { loading = false }
    }
    val stateKey = when {
        loading -> "loading"
        error != null -> "error"
        restaurant != null -> "ready:${restaurant!!.id}"
        else -> "empty"
    }
    UxFadeTransition(targetState = stateKey, label = "detailStateTransition") { state ->
        when {
            state == "loading" -> DetailScreenSkeleton(Modifier.padding(horizontal = 24.dp, vertical = 16.dp))
            state == "error" && error != null -> Box(Modifier.padding(horizontal = 24.dp)) { ErrorContent(error!!) { retry++ } }
            restaurant != null -> DetailScreen(restaurant!!, store, sheet, navigate)
        }
    }
}
