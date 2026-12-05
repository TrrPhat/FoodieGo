package com.app.foodiego.ui.screens

import android.content.Intent
import com.app.foodiego.domain.OpenStatus
import com.app.foodiego.domain.evaluateOpeningHours
import com.app.foodiego.domain.openStatusLabel
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.EditorialCard
import com.app.foodiego.ui.components.Eyebrow
import com.app.foodiego.ui.components.FgIcon
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.PrimaryButton
import com.app.foodiego.ui.components.RestaurantGallery
import com.app.foodiego.ui.components.ReviewCard
import com.app.foodiego.ui.components.RoundAction
import com.app.foodiego.ui.components.SecondaryButton
import com.app.foodiego.ui.components.SectionTitle
import com.app.foodiego.ui.components.Tag
import com.app.foodiego.ui.components.TextAction
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun DetailScreen(r: Restaurant, store: FoodieStore, onSheet: (String) -> Unit, onNavigate: (String) -> Unit) {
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
    val openStatusText = remember(openStatus) { openStatusLabel(openStatus) }
    val openStatusColor = when (openStatus) {
        is OpenStatus.OpenNow, OpenStatus.Open24Hours -> C.Secondary
        is OpenStatus.ClosedNow -> C.Error
        OpenStatus.Unknown -> C.Muted
    }

    LazyColumn(
        Modifier.testTag("detail-list"),
        contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Box {
                RestaurantGallery(r)
                if (!r.isOpenData) {
                    Surface(
                        Modifier.align(Alignment.TopEnd).padding(10.dp),
                        shape = CircleShape,
                        color = C.Surface.copy(alpha = 0.94f),
                        shadowElevation = 0.dp,
                        border = BorderStroke(1.dp, C.Border)
                    ) {
                        RoundAction(
                            glyph = Glyph.Bookmark,
                            label = if (r.id in store.saved) "Bỏ lưu quán" else "Lưu quán",
                            selected = r.id in store.saved,
                            onClick = { store.toggleSaved(r.id) }
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Eyebrow("${r.category} · ${r.district}", C.PrimaryStrong)
                Text(r.name, style = MaterialTheme.typography.headlineLarge, color = C.Ink)
                if (r.isOpenData) Text("Địa điểm từ OpenStreetMap", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FgIcon(Glyph.Pin, Modifier.size(18.dp), color = C.Primary)
                    Text(r.address, color = C.InkSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                if (r.tags.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        r.tags.forEach { Tag(it) }
                    }
                }
                if (metrics.isCompactWidth) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickInfoTile(
                                title = "Khoảng giá",
                                value = r.price,
                                subtitle = if (!r.pricesKnown) "Chưa xác minh" else if (r.pricesVerified) "Giá xác minh" else "Tham khảo",
                                accent = C.Ink,
                                modifier = Modifier.weight(1f)
                            )
                            QuickInfoTile(
                                title = "Đánh giá",
                                value = if (r.averageRating == null) "Chưa có" else "${String.format(java.util.Locale.US, "%.1f", r.averageRating)} ★",
                                subtitle = if (r.reviewCount == 0) "Chờ chia sẻ" else "${r.reviewCount} chia sẻ",
                                accent = if (r.averageRating == null) C.Muted else C.OnTertiarySoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        QuickInfoTile(
                            title = "Giờ mở cửa",
                            value = openStatusText,
                            subtitle = r.openingHours ?: "Hỏi quán khi ghé",
                            accent = openStatusColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickInfoTile(
                            title = "Khoảng giá",
                            value = r.price,
                            subtitle = if (!r.pricesKnown) "Chưa xác minh" else if (r.pricesVerified) "Giá xác minh" else "Tham khảo",
                            accent = C.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        QuickInfoTile(
                            title = "Đánh giá",
                            value = if (r.averageRating == null) "Chưa có" else "${String.format(java.util.Locale.US, "%.1f", r.averageRating)} ★",
                            subtitle = if (r.reviewCount == 0) "Chờ chia sẻ" else "${r.reviewCount} chia sẻ",
                            accent = if (r.averageRating == null) C.Muted else C.OnTertiarySoft,
                            modifier = Modifier.weight(1f)
                        )
                        QuickInfoTile(
                            title = "Giờ mở cửa",
                            value = openStatusText,
                            subtitle = r.openingHours ?: "Hỏi quán",
                            accent = openStatusColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (metrics.isCompactWidth) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton("Ghé quán · Check-in", Modifier.fillMaxWidth()) { onSheet("checkin/${r.id}") }
                        SecondaryButton("Xem vị trí quán", Modifier.fillMaxWidth()) { onNavigate("map/${r.id}") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton("Ghé quán · Check-in", Modifier.weight(1f)) { onSheet("checkin/${r.id}") }
                        SecondaryButton("Xem vị trí quán", Modifier.weight(1f)) { onNavigate("map/${r.id}") }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { openExternalDirections(context, r) { store.message = it } },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, C.Border),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = C.Surface, contentColor = C.Ink)
                    ) {
                        FgIcon(Glyph.External, Modifier.size(16.dp), C.Ink)
                        Spacer(Modifier.width(6.dp))
                        Text("Chỉ đường Google Maps", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, r.name)
                                putExtra(Intent.EXTRA_TEXT, "${r.name} (${r.category} · ${r.district})\nĐịa chỉ: ${r.address}\nGiá: ${r.price}\n— Gợi ý từ FoodieGo")
                            }
                            runCatching { context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ quán ngon")) }
                                .onFailure { store.message = "Chưa mở được trình chia sẻ." }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, C.Border),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = C.Surface, contentColor = C.Ink)
                    ) {
                        FgIcon(Glyph.Share, Modifier.size(16.dp), C.Primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Chia sẻ", maxLines = 1)
                    }
                }
                HorizontalDivider(color = C.Border)
                Text("Một chút về quán", style = MaterialTheme.typography.titleLarge, color = C.Ink)
                Text(r.description, color = C.InkSecondary, style = MaterialTheme.typography.bodyLarge)
                if (r.isOpenData) {
                    TextButton(onClick = { uriHandler.openUri(r.sourceUrl.orEmpty()) }) {
                        Text("Xem dữ liệu OpenStreetMap")
                    }
                } else {
                    TextAction("Báo thông tin sai", null) { onSheet("report/${r.id}") }
                }
            }
        }
        if (r.isOpenData) item {
            TextButton(onClick = { uriHandler.openUri("https://www.openstreetmap.org/copyright") }) {
                Text("© OpenStreetMap contributors · Dữ liệu theo ODbL")
            }
        } else item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Trải nghiệm tại quán", "Viết đánh giá") { onSheet("review/${r.id}") }
                if (photoReviewsCount > 0) {
                    FilterChip(
                        selected = onlyPhotoReviews,
                        onClick = { onlyPhotoReviews = !onlyPhotoReviews },
                        label = { Text("Chỉ xem có ảnh ($photoReviewsCount)") }
                    )
                }
            }
        }
        if (!r.isOpenData && reviews.isEmpty()) item {
            EditorialCard(
                if (onlyPhotoReviews) "Chưa có đánh giá kèm ảnh" else "Bạn đã thử quán này?",
                if (onlyPhotoReviews) "Thử bỏ lọc ảnh để xem toàn bộ trải nghiệm tại quán." else "Chia sẻ đầu tiên của bạn sẽ giúp những người mê ăn có thêm một góc nhìn.",
                Glyph.Message
            )
        }
        items(reviews, key = { it.id }) { review ->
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
        if (!r.isOpenData) item {
            Text("Ảnh: ${r.credit}. Giá trong bản mẫu chưa phải bảng giá của quán.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun QuickInfoTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = C.Surface,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, C.Border)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = C.Muted)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
