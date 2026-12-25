package com.app.foodiego.ui.components.restaurant

import com.app.foodiego.ui.components.common.LiquidProgressBar
import com.app.foodiego.ui.components.common.SecondaryButton

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C

const val RESTAURANTS_PER_BATCH = 12

@Composable
fun RestaurantLoadMore(shown: Int, total: Int, onMore: () -> Unit) {
    if (total == 0) return
    val ratio = (shown.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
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
        LiquidProgressBar(ratio, Modifier.widthIn(max = 200.dp), color = C.PaintYellow, backgroundColor = C.Surface, height = 10.dp)
        if (shown < total) {
            SecondaryButton(
                text = "Xem thêm ${minOf(RESTAURANTS_PER_BATCH, total - shown)} quán",
                modifier = Modifier.fillMaxWidth().testTag("load-more-restaurants"),
                onClick = onMore
            )
        }
    }
}
