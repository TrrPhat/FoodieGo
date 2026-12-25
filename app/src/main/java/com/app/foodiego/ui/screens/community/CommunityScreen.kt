package com.app.foodiego.ui.screens.community

import com.app.foodiego.ui.components.common.InlineStatusBanner
import com.app.foodiego.ui.components.common.TextAction
import kotlinx.coroutines.isActive
import com.app.foodiego.ui.components.common.SecondaryButton
import com.app.foodiego.model.Restaurant
import com.app.foodiego.model.Review
import com.app.foodiego.ui.components.common.Avatar
import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.components.common.EmptyState
import com.app.foodiego.ui.components.common.ErrorContent
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.LoadingContent
import com.app.foodiego.ui.components.common.MainEffect
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.components.common.RemoteFoodPhoto
import com.app.foodiego.ui.components.restaurant.SignTag
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popIn
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

private const val COMMUNITY_PLACES = 8

/** A board of pinned notes. Notes come from the most-reviewed places through the existing review calls. */
@Composable
fun CommunityScreen(store: FoodieStore, onNavigate: (String) -> Unit) {
    val metrics = rememberAdaptiveMetrics()
    var fetching by remember { mutableStateOf(true) }
    var fetchError by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    MainEffect(store.refreshVersion, store.loading, retry) {
        if (store.loading) return@MainEffect
        fetching = true; fetchError = null
        try {
            store.restaurants
                .filter { !it.isOpenData && it.reviewCount > 0 }
                .sortedByDescending { it.reviewCount }
                .take(COMMUNITY_PLACES)
                .forEach { place ->
                    try { store.loadReviews(place.id) }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (failure: Exception) { store.reportFailure(failure); fetchError = failure.message ?: "Chưa tải được chia sẻ." }
                }
        } catch (cancelled: CancellationException) { throw cancelled }
        finally { if (isActive) fetching = false }
    }
    val shares = remember(store.reviews, store.restaurants) {
        val places = store.restaurants.associateBy { it.id }
        store.reviews.filter { it.visible }
            .mapNotNull { review -> places[review.restaurantId]?.let { review to it } }
            .sortedByDescending { it.first.createdAt.orEmpty() }
            .take(24)
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Ai ăn gì, ngon không, ghim hết lên đây.",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    color = C.Ink
                )
                ChefPinMascot(size = 92.dp, description = "Bếp Pin")
            }
        }
        when {
            shares.isNotEmpty() -> itemsIndexed(shares, key = { _, share -> share.first.id }) { index, (review, restaurant) ->
                PinnedNote(index, review, restaurant) { onNavigate("detail/${restaurant.id}") }
            }
            store.loading || fetching -> item { LoadingContent("Đang gom chia sẻ quanh đây…", showSkeleton = false) }
            store.error != null -> item { ErrorContent(store.error!!) { store.refresh() } }
            fetchError != null -> item { ErrorContent(fetchError!!) { retry++ } }
            else -> item {
                EmptyState(
                    title = "Chưa có chia sẻ quanh đây",
                    description = "Mở một quán và để lại đánh giá đầu tiên để bắt đầu bảng ghim của FoodieGo.",
                    action = "Khám phá quán",
                    glyph = Glyph.Message
                ) { onNavigate("explore") }
            }
        }
        if (shares.isNotEmpty() && fetchError != null) item {
            Column {
                InlineStatusBanner("Một số chia sẻ chưa tải được.")
                TextAction("Thử lại", Glyph.Shuffle) { retry++ }
            }
        }
        if (shares.isNotEmpty()) item {
            SecondaryButton("Chọn quán để viết chia sẻ", Modifier.fillMaxWidth().padding(end = 4.dp), glyph = Glyph.Search) { onNavigate("search") }
        }
    }
}

@Composable
private fun PinnedNote(index: Int, review: Review, restaurant: Restaurant, onOpen: () -> Unit) {
    val paper = listOf(C.PaintYellow, C.PaintPink, C.PaintSky, C.PaintHerb, C.PaintCream)[index % 5]
    val tilt = listOf(-1.1f, 0.9f, -0.5f, 1.2f)[index % 4]
    Box(Modifier.fillMaxWidth().padding(end = 4.dp).graphicsLayer { rotationZ = tilt }.popIn(index)) {
        PopCard(
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
            onClick = onOpen,
            color = paper,
            contentColor = C.PaintInk,
            shape = RoundedCornerShape(FoodieRadii.compact)
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(review.text, style = MaterialTheme.typography.titleMedium, color = C.PaintInk, maxLines = 5, overflow = TextOverflow.Ellipsis)
                if (!review.photoUrl.isNullOrBlank()) {
                    val shape = RoundedCornerShape(FoodieRadii.compact)
                    RemoteFoodPhoto(
                        path = review.photoUrl,
                        description = "Ảnh chia sẻ tại ${restaurant.name}",
                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(shape).border(popBorder(color = C.PaintInk), shape)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Avatar(review.author)
                    Column(Modifier.weight(1f)) {
                        Text(review.author, style = MaterialTheme.typography.titleSmall, color = C.PaintInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("tại ${restaurant.name}", style = MaterialTheme.typography.bodySmall, color = C.PaintInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SignTag(color = C.PaintCream) {
                        FgIcon(Glyph.Star, Modifier.size(13.dp), C.PaintInk)
                        Text("${review.score}/5", style = MaterialTheme.typography.labelMedium, color = C.PaintInk)
                    }
                }
            }
        }
        // The pin
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(20.dp)
                .background(C.PaintChili, CircleShape)
                .border(popBorder(FoodieStroke.card, C.PaintInk), CircleShape)
        )
    }
}
