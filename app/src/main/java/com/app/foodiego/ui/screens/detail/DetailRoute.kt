package com.app.foodiego.ui.screens.detail

import kotlinx.coroutines.isActive
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.common.DetailScreenSkeleton
import com.app.foodiego.ui.components.common.ErrorContent
import com.app.foodiego.ui.components.common.MainEffect
import com.app.foodiego.ui.components.common.UxFadeTransition
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

@Composable
fun DetailRoute(slug: String, store: FoodieStore, sheet: (String) -> Unit, navigate: (String) -> Unit) {
    val edge = rememberAdaptiveMetrics().horizontalPadding
    var restaurant by remember(slug) { mutableStateOf<Restaurant?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var error by remember(slug) { mutableStateOf<String?>(null) }
    var retry by remember(slug) { mutableIntStateOf(0) }
    var reviewsError by remember(slug) { mutableStateOf<String?>(null) }
    MainEffect(slug, store.refreshVersion, retry) {
        // Coming back after a check-in or a review keeps the page and scroll position on screen
        loading = restaurant == null; error = null; reviewsError = null
        try {
            val loaded = store.loadRestaurant(slug)
            if (loaded.isOpenData) store.clearReviews(slug)
            else try { store.loadReviews(slug) }
            catch (cancelled: CancellationException) { throw cancelled }
            // Reviews are extra: a failure there must not hide the place itself
            catch (failure: Exception) { store.reportFailure(failure); reviewsError = failure.message ?: "Chưa tải được đánh giá." }
            restaurant = loaded
        }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) {
            store.reportFailure(failure)
            val text = failure.message ?: "Không tải được chi tiết quán."
            if (restaurant == null) error = text else store.message = text
        }
        finally { if (isActive) loading = false }
    }
    val stateKey = when {
        loading -> "loading"
        error != null -> "error"
        restaurant != null -> "ready:${restaurant!!.id}"
        else -> "empty"
    }
    UxFadeTransition(targetState = stateKey, label = "detailStateTransition") { state ->
        when {
            state == "loading" -> DetailScreenSkeleton(Modifier.padding(horizontal = edge, vertical = 16.dp))
            state == "error" && error != null -> Box(Modifier.padding(horizontal = edge)) { ErrorContent(error!!) { retry++ } }
            restaurant != null -> DetailScreen(restaurant!!, store, sheet, navigate, reviewsError) { retry++ }
        }
    }
}
