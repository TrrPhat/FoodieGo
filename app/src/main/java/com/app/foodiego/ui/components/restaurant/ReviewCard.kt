package com.app.foodiego.ui.components.restaurant

import com.app.foodiego.ui.components.common.Avatar
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.RemoteFoodPhoto
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.components.common.popBorder

import com.app.foodiego.ui.theme.FoodieRadii
import androidx.compose.ui.text.style.TextOverflow
import com.app.foodiego.model.Comment
import com.app.foodiego.model.Review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun ReviewCard(
    review: Review,
    onComment: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    currentUserId: String? = null,
    onEditComment: (Comment) -> Unit = {},
    onDeleteComment: (Comment) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("review-${review.id}"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Avatar(review.author)
            Column(Modifier.weight(1f)) {
                Text(review.author, style = MaterialTheme.typography.titleSmall, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val date = remember(review.createdAt) {
                    review.createdAt?.let {
                        runCatching {
                            val zone = ZoneId.of("Asia/Ho_Chi_Minh")
                            val instant = Instant.parse(it)
                            val reviewDate = instant.atZone(zone).toLocalDate()
                            val today = LocalDate.now(zone)
                            val days = ChronoUnit.DAYS.between(reviewDate, today)
                            val formatted = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(zone).format(instant)
                            when {
                                days <= 0L -> "Hôm nay · $formatted"
                                days == 1L -> "Hôm qua · $formatted"
                                days in 2L..7L -> "$days ngày trước · $formatted"
                                else -> formatted
                            }
                        }.getOrNull()
                    }
                }
                Text(
                    text = if (review.visible) date ?: "Chia sẻ trải nghiệm" else "Đánh giá đã được ẩn",
                    style = MaterialTheme.typography.bodySmall,
                    color = C.Muted
                )
            }
            SignTag(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "Đánh giá ${review.score} trên 5 sao"
                },
                color = C.PaintYellow
            ) {
                FgIcon(Glyph.Star, Modifier.size(14.dp), C.PaintInk)
                Text("${review.score}/5", style = MaterialTheme.typography.labelLarge, color = C.PaintInk)
            }
        }
        Text(review.text, style = MaterialTheme.typography.bodyLarge, color = C.Ink)
        review.photoUrl?.let {
            RemoteFoodPhoto(
                path = it,
                description = "Ảnh trải nghiệm của ${review.author}",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(FoodieRadii.control))
                    .border(popBorder(), RoundedCornerShape(FoodieRadii.control))
            )
        }
        review.comments.forEach { comment ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(C.SurfaceVariant, RoundedCornerShape(FoodieRadii.compact))
                    .padding(12.dp)
            ) {
                Text("${comment.author}: ${comment.text}", style = MaterialTheme.typography.bodyMedium, color = C.Ink)
                if (comment.userId == currentUserId) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        TextAction("Sửa", null) { onEditComment(comment) }
                        TextAction("Xóa", null) { onDeleteComment(comment) }
                    }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (review.visible) TextAction("Bình luận", Glyph.Message, onComment)
            if (onEdit != null) TextAction("Sửa đánh giá", null, onEdit)
            if (onDelete != null) TextAction("Xóa đánh giá", null, onDelete)
        }
        HorizontalDivider(color = C.Border)
    }
}
