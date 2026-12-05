package com.app.foodiego.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C

const val RESTAURANTS_PER_BATCH = 6

@Composable
fun RestaurantLoadMore(shown: Int, total: Int, onMore: () -> Unit) {
    if (total == 0) return
    val ratio = (shown.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = ratio,
        animationSpec = if (areUxAnimationsEnabled()) tween(UX_TRANSITION_MS) else tween(0),
        label = "loadMoreProgress"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("restaurant-display-progress")
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Đang hiển thị $shown/$total quán", color = C.Muted, style = MaterialTheme.typography.bodySmall)
        Box(
            modifier = Modifier
                .widthIn(max = 180.dp)
                .fillMaxWidth(0.55f)
                .height(4.dp)
                .clip(CircleShape)
                .background(C.SurfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .background(C.Primary, CircleShape)
            )
        }
        if (shown < total) {
            SecondaryButton(
                text = "Xem thêm ${minOf(RESTAURANTS_PER_BATCH, total - shown)} quán",
                modifier = Modifier.fillMaxWidth().testTag("load-more-restaurants"),
                onClick = onMore
            )
        }
    }
}
