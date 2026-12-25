package com.app.foodiego.ui.screens.profile

import com.app.foodiego.ui.components.common.AccountMissing
import com.app.foodiego.ui.components.common.accountMissing
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.ui.components.common.popSurface
import com.app.foodiego.ui.components.common.EmptyState
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.restaurant.ReviewCard
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C

@Composable
fun HistoryScreen(store: FoodieStore, onNavigate: (String) -> Unit, onSheet: (String) -> Unit) {
    val list = store.myReviews
    LazyColumn(contentPadding = PaddingValues(horizontal = rememberAdaptiveMetrics().horizontalPadding, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (store.profile == null) item { EmptyState("Lưu lại trải nghiệm", "Đăng nhập để xem và viết đánh giá của bạn.", "Đăng nhập", Glyph.Message) { onNavigate("login") } }
        else if (list.isEmpty() && store.accountMissing) item { AccountMissing(store) }
        else if (list.isEmpty()) item { EmptyState("Chưa có câu chuyện nào", "Ghé một quán và chia sẻ trải nghiệm đầu tiên của bạn.", "Khám phá quán", Glyph.Message) { onNavigate("explore") } }
        items(list, key = { it.restaurantId }) { review ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .popSurface(C.Surface)
                    .padding(16.dp)
            ) {
                TextAction(review.restaurantName, Glyph.Right) { onNavigate("detail/${review.restaurantId}") }
                ReviewCard(review, onComment = { onSheet("comment/${review.id}") }, onEdit = { onSheet("review/${review.restaurantId}") }, onDelete = { onSheet("delete-review/${review.id}") })
            }
        }
    }
}

