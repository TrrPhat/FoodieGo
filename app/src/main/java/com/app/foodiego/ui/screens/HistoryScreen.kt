package com.app.foodiego.ui.screens

import com.app.foodiego.ui.components.EmptyState
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.ReviewCard
import com.app.foodiego.ui.components.TextAction
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C

@Composable
fun HistoryScreen(store: FoodieStore, onNavigate: (String) -> Unit, onSheet: (String) -> Unit) {
    val list = store.myReviews
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (store.profile == null) item { EmptyState("Lưu lại trải nghiệm", "Đăng nhập để xem và viết đánh giá của bạn.", "Đăng nhập", Glyph.Message) { onNavigate("login") } }
        else if (list.isEmpty()) item { EmptyState("Chưa có câu chuyện nào", "Ghé một quán và chia sẻ trải nghiệm đầu tiên của bạn.", "Khám phá quán", Glyph.Message) { onNavigate("explore") } }
        items(list, key = { it.restaurantId }) { review ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(C.Surface, RoundedCornerShape(18.dp))
                    .border(1.dp, C.Border, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                TextAction(review.restaurantName) { onNavigate("detail/${review.restaurantId}") }
                ReviewCard(review, onComment = { onSheet("comment/${review.id}") }, onEdit = { onSheet("review/${review.restaurantId}") }, onDelete = { onSheet("delete-review/${review.id}") })
            }
        }
    }
}

