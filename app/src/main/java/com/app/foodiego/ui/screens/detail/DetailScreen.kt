package com.app.foodiego.ui.screens.detail

import com.app.foodiego.ui.screens.foodtour.openExternalDirections

import com.app.foodiego.ui.components.common.FoodPhoto
import com.app.foodiego.ui.components.restaurant.dishPhotoFor
import com.app.foodiego.ui.components.common.InlineStatusBanner
import com.app.foodiego.ui.components.common.PaintTile
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.components.common.PopChip
import com.app.foodiego.ui.components.common.SmallAction
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popIn
import com.app.foodiego.ui.components.common.popPress
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import android.content.Intent
import com.app.foodiego.domain.evaluateOpeningHours
import com.app.foodiego.domain.openStatusLabel
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.common.EditorialCard
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.restaurant.RestaurantGallery
import com.app.foodiego.ui.components.restaurant.ReviewCard
import com.app.foodiego.ui.components.common.SecondaryButton
import com.app.foodiego.ui.components.common.SectionTitle
import com.app.foodiego.ui.components.common.Tag
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun DetailScreen(
    r: Restaurant,
    store: FoodieStore,
    onSheet: (String) -> Unit,
    onNavigate: (String) -> Unit,
    reviewsError: String? = null,
    onRetryReviews: () -> Unit = {}
) {
    val metrics = rememberAdaptiveMetrics()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val allReviews = store.reviews.filter { it.restaurantId == r.id }
    val photoReviewsCount = remember(allReviews) { allReviews.count { it.hasPhoto || !it.photoUrl.isNullOrBlank() } }
    var onlyPhotoReviews by rememberSaveable(r.id) { mutableStateOf(false) }
    val reviews = remember(allReviews, onlyPhotoReviews) {
        if (onlyPhotoReviews) allReviews.filter { it.hasPhoto || !it.photoUrl.isNullOrBlank() } else allReviews
    }
    val openStatus = remember(r.openingHours) { evaluateOpeningHours(r.openingHours) }
    val side = Modifier.padding(horizontal = metrics.horizontalPadding)
    val hasPhotos = r.images.isNotEmpty() || !r.imageUrl.isNullOrBlank()

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f).testTag("detail-list"),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Box {
                    if (hasPhotos) Box(side.padding(top = 16.dp)) { RestaurantGallery(r) }
                    else DishBoard(r, if (metrics.isCompactHeight) 200.dp else 248.dp, side)
                    if (!r.isOpenData) {
                        val saved = r.id in store.saved
                        IconButton(
                            onClick = { store.toggleSaved(r.id) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = if (hasPhotos) 26.dp else 14.dp, end = if (hasPhotos) metrics.horizontalPadding + 10.dp else 14.dp)
                                .size(52.dp)
                                .background(if (saved) C.PaintYellow else C.Surface, CircleShape)
                                .border(popBorder(), CircleShape)
                        ) {
                            FgIcon(Glyph.Bookmark, Modifier.size(22.dp), if (saved) C.PaintInk else C.Ink, if (saved) "Bỏ lưu quán" else "Lưu quán")
                        }
                    }
                }
            }
            item {
                Column(side.popIn(0), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(r.name, style = MaterialTheme.typography.headlineLarge, color = C.Ink)
                    Text("${r.category} · ${r.district}", style = MaterialTheme.typography.titleSmall, color = C.InkSecondary)
                    if (r.tags.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            r.tags.forEach { Tag(it) }
                        }
                    }
                }
            }
            item {
                PopCard(side.fillMaxWidth().popIn(1)) {
                    Column {
                        InfoLine(Glyph.Pin, C.PaintSky, r.address, null)
                        HorizontalDivider(thickness = FoodieStroke.chip, color = C.Border)
                        InfoLine(
                            Glyph.Price, C.PaintYellow, r.price,
                            if (!r.pricesKnown) "Hỏi giá tại quán trước khi gọi món" else if (r.pricesVerified) "Giá đã xác minh" else "Giá tham khảo"
                        )
                        HorizontalDivider(thickness = FoodieStroke.chip, color = C.Border)
                        InfoLine(
                            Glyph.Clock, C.PaintHerb, openStatusLabel(openStatus),
                            r.openingHours?.takeIf { it.isNotBlank() } ?: "Nên gọi hoặc hỏi quán trước khi ghé"
                        )
                        if (!r.isOpenData) {
                            HorizontalDivider(thickness = FoodieStroke.chip, color = C.Border)
                            InfoLine(
                                Glyph.Star, C.PaintPink,
                                r.averageRating?.let { "${String.format(java.util.Locale.US, "%.1f", it)} trên 5" } ?: "Chưa có đánh giá",
                                if (r.reviewCount == 0) "Bạn có thể là người đầu tiên" else "${r.reviewCount} chia sẻ"
                            )
                        }
                    }
                }
            }
            item {
                Row(side.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallAction("Google Maps", Glyph.External, Modifier.weight(1f)) { openExternalDirections(context, r) { store.message = it } }
                    SmallAction("Chia sẻ", Glyph.Share, Modifier.weight(1f)) {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, r.name)
                            putExtra(Intent.EXTRA_TEXT, "${r.name} (${r.category} · ${r.district})\nĐịa chỉ: ${r.address}\nGiá: ${r.price}\nGợi ý từ FoodieGo")
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ quán ngon")) }
                            .onFailure { store.message = "Chưa mở được trình chia sẻ." }
                    }
                }
            }
            item {
                Column(side, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Một chút về quán", style = MaterialTheme.typography.titleLarge, color = C.Ink)
                    Text(r.description, color = C.InkSecondary, style = MaterialTheme.typography.bodyLarge)
                    if (r.isOpenData) {
                        Text("Địa điểm từ OpenStreetMap, dữ liệu theo giấy phép ODbL.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (!r.sourceUrl.isNullOrBlank()) TextAction("Xem dữ liệu gốc", Glyph.External) { runCatching { uriHandler.openUri(r.sourceUrl) } }
                            TextAction("© OpenStreetMap contributors", null) { runCatching { uriHandler.openUri("https://www.openstreetmap.org/copyright") } }
                        }
                    } else {
                        TextAction("Báo thông tin sai", null) { onSheet("report/${r.id}") }
                    }
                }
            }
            if (!r.isOpenData) item {
                Column(side, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Trải nghiệm tại quán", "Viết đánh giá") { onSheet("review/${r.id}") }
                    if (photoReviewsCount > 0) {
                        PopChip(selected = onlyPhotoReviews, onClick = { onlyPhotoReviews = !onlyPhotoReviews }) { Text("Chỉ xem có ảnh ($photoReviewsCount)") }
                    }
                    if (reviewsError != null) {
                        InlineStatusBanner(reviewsError)
                        SecondaryButton("Tải lại đánh giá", glyph = Glyph.Shuffle, onClick = onRetryReviews)
                    }
                }
            }
            if (!r.isOpenData && reviews.isEmpty() && reviewsError == null) item {
                Box(side) {
                    EditorialCard(
                        if (onlyPhotoReviews) "Chưa có đánh giá kèm ảnh" else "Bạn đã thử quán này?",
                        if (onlyPhotoReviews) "Thử bỏ lọc ảnh để xem toàn bộ trải nghiệm tại quán." else "Chia sẻ đầu tiên của bạn sẽ giúp những người mê ăn có thêm một góc nhìn.",
                        Glyph.Message
                    )
                }
            }
            items(reviews, key = { it.id }) { review ->
                Box(side) {
                    ReviewCard(
                        review,
                        onComment = { onSheet("comment/${review.id}") },
                        onEdit = if (review.userId == store.profile?.id) ({ onSheet("review/${r.id}") }) else null,
                        onDelete = if (review.userId == store.profile?.id) ({ onSheet("delete-review/${review.id}") }) else null,
                        currentUserId = store.profile?.id,
                        onEditComment = { onSheet("edit-comment/${it.id}") },
                        onDeleteComment = { onSheet("delete-comment/${it.id}") }
                    )
                }
            }
            if (!r.isOpenData && !r.pricesVerified) item {
                Text("Giá chỉ để tham khảo, hãy hỏi quán trước khi gọi.", side, color = C.Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
        // Always within thumb reach
        Column(Modifier.background(C.Surface)) {
            HorizontalDivider(thickness = FoodieStroke.card, color = C.Outline)
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = metrics.horizontalPadding, end = metrics.horizontalPadding + 3.dp, top = 10.dp, bottom = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrimaryButton("Ghé quán · Check-in", Modifier.weight(1f), glyph = Glyph.Check) { onSheet("checkin/${r.id}") }
                val interaction = remember { MutableInteractionSource() }
                val shape = RoundedCornerShape(FoodieRadii.control)
                IconButton(
                    onClick = { onNavigate("map/${r.id}") },
                    interactionSource = interaction,
                    modifier = Modifier
                        .size(52.dp)
                        .popPress(interaction, shape, FoodieStroke.dropSmall)
                        .clip(shape)
                        .background(C.PaintSky)
                        .border(popBorder(), shape)
                ) { FgIcon(Glyph.Map, color = C.PaintInk, description = "Xem vị trí quán") }
            }
        }
    }
}

/** Most places have no photo of their own, so a labelled, credited photo of the dish stands in. */
@Composable
private fun DishBoard(r: Restaurant, height: Dp, side: Modifier) {
    val photo = remember(r) { dishPhotoFor(r) }
    val uriHandler = LocalUriHandler.current
    Column {
        FoodPhoto(r, Modifier.fillMaxWidth().height(height))
        HorizontalDivider(thickness = FoodieStroke.card, color = C.Outline)
        Row(side.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Ảnh minh họa món, không chụp tại quán. Ảnh: ${photo.author} · ${photo.license}",
                Modifier.weight(1f).padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = C.Muted
            )
            TextAction("Nguồn ảnh", null) { runCatching { uriHandler.openUri(photo.sourceUrl) } }
        }
    }
}

@Composable
private fun InfoLine(glyph: Glyph, paint: Color, value: String, help: String?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PaintTile(glyph, paint, size = 38.dp)
        Column(Modifier.weight(1f)) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = C.Ink)
            if (help != null) Text(help, style = MaterialTheme.typography.bodySmall, color = C.Muted)
        }
    }
}
