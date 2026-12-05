package com.app.foodiego.ui.screens

import com.app.foodiego.data.remote.encoded
import com.app.foodiego.ui.components.EmptyState
import com.app.foodiego.ui.components.ErrorContent
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.LoadingContent
import com.app.foodiego.ui.components.MainEffect
import com.app.foodiego.ui.components.RESTAURANTS_PER_BATCH
import com.app.foodiego.ui.components.RestaurantGridCard
import com.app.foodiego.ui.components.RestaurantLoadMore
import com.app.foodiego.ui.components.SearchInput
import com.app.foodiego.ui.components.foodieTextFieldColors
import com.app.foodiego.ui.components.restaurantGridColumns
import com.app.foodiego.viewmodel.FoodieStore

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.app.foodiego.domain.normalized
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

private data class SavedCollection(val id: String, val name: String, val slugs: Set<String> = emptySet())

@Composable
fun SavedScreen(store: FoodieStore, onNavigate: (String) -> Unit) {
    val metrics = rememberAdaptiveMetrics()
    val userId = store.profile?.id
    var collections by remember(userId) { mutableStateOf<List<SavedCollection>?>(null) }
    var selectedId by rememberSaveable(userId) { mutableStateOf<String?>(null) }
    var filterText by rememberSaveable(userId) { mutableStateOf("") }
    var create by remember(userId) { mutableStateOf(false) }
    var name by rememberSaveable(userId) { mutableStateOf("") }
    var deleting by remember(userId) { mutableStateOf<SavedCollection?>(null) }
    var assigningSlug by remember(userId) { mutableStateOf<String?>(null) }
    var error by remember(userId) { mutableStateOf<String?>(null) }
    var dialogError by remember(userId) { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    MainEffect(userId, retry, store.saved) {
        if (userId == null) return@MainEffect
        error = null
        try {
            val data = store.api.request("GET", "/me/collections").getJSONArray("data")
            val loaded = (0 until data.length()).map { index ->
                val row = data.getJSONObject(index)
                val slugs = row.getJSONArray("slugs")
                SavedCollection(row.getString("id"), row.getString("name"), (0 until slugs.length()).map(slugs::getString).toSet())
            }
            collections = loaded
            if (loaded.none { it.id == selectedId }) selectedId = null
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { store.reportFailure(failure); error = failure.message ?: "Không tải được bộ sưu tập." }
    }
    val selected = collections?.find { it.id == selectedId }
    val normalizedFilter = normalized(filterText)
    val saved = store.savedRestaurants.filter {
        (selected == null || it.id in selected.slugs) &&
            (normalizedFilter.isBlank() || normalized("${it.name} ${it.category} ${it.district}").contains(normalizedFilter))
    }
    var visibleLimit by rememberSaveable(userId, selectedId, filterText) { mutableIntStateOf(RESTAURANTS_PER_BATCH) }
    LazyVerticalGrid(
        columns = restaurantGridColumns(),
        modifier = Modifier.testTag("saved-grid"),
        contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(if (metrics.isCompactWidth) 10.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Quán đã lưu", style = MaterialTheme.typography.headlineLarge, color = C.Ink)
                Text("Những địa chỉ bạn muốn quay lại.", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (userId == null) item(span = { GridItemSpan(maxLineSpan) }) {
            EmptyState("Lưu quán theo tài khoản", "Đăng nhập để đồng bộ danh sách quán đã lưu.", "Đăng nhập", Glyph.Bookmark) { onNavigate("login") }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = C.Surface,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.dp, C.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Bộ sưu tập", style = MaterialTheme.typography.titleMedium, color = C.Ink)
                        when {
                            error != null -> ErrorContent(error!!) { retry++ }
                            collections == null -> LoadingContent("Đang tải bộ sưu tập…", showSkeleton = false)
                            else -> {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item { FilterChip(selectedId == null, { selectedId = null }, label = { Text("Tất cả quán") }) }
                                    items(collections.orEmpty(), key = { it.id }) { collection ->
                                        FilterChip(collection.id == selectedId, { selectedId = collection.id }, label = { Text(collection.name, maxLines = 1) })
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton({ name = ""; dialogError = null; create = true }, enabled = !store.busy) { Text("Tạo bộ sưu tập") }
                                    if (selected != null) TextButton({ deleting = selected }, enabled = !store.busy) { Text("Xóa bộ sưu tập") }
                                }
                            }
                        }
                    }
                }
            }
            if (store.savedRestaurants.size > 3) item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Lọc nhanh trong quán đã lưu") },
                    colors = foodieTextFieldColors()
                )
            }
            if (saved.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                if (normalizedFilter.isNotBlank()) EmptyState("Không có quán khớp từ khóa", "Thử xóa bớt chữ trong ô lọc để xem toàn bộ quán đã lưu.", "Xóa lọc", Glyph.Search) { filterText = "" }
                else if (selected != null) EmptyState("Bộ sưu tập đang trống", "Thêm quán từ danh sách đã lưu của bạn.", "Xem tất cả quán", Glyph.Bookmark) { selectedId = null }
                else EmptyState("Để dành một bữa ngon", "Chạm biểu tượng lưu trên quán yêu thích. Danh sách của bạn sẽ xuất hiện ở đây.", "Khám phá ngay", Glyph.Bookmark) { onNavigate("explore") }
            }
        }
        items(saved.take(visibleLimit), key = { "restaurant-${it.id}" }) { r ->
            Column {
                RestaurantGridCard(r, true, { onNavigate("detail/${r.id}") }, { store.toggleSaved(r.id) })
                if (!collections.isNullOrEmpty() && error == null) TextButton({ dialogError = null; assigningSlug = r.id }, enabled = !store.busy) { Text("Chọn bộ sưu tập") }
            }
        }
        if (saved.isNotEmpty()) item(key = "load-more", span = { GridItemSpan(maxLineSpan) }) {
            RestaurantLoadMore(minOf(visibleLimit, saved.size), saved.size) { visibleLimit += RESTAURANTS_PER_BATCH }
        }
    }
    if (create) AlertDialog(
        onDismissRequest = { if (!store.busy) create = false },
        title = { Text("Tạo bộ sưu tập") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.take(60) }, label = { Text("Tên bộ sưu tập") }, singleLine = true, colors = foodieTextFieldColors())
                dialogError?.let { Text(it, color = C.Error) }
            }
        },
        confirmButton = {
            TextButton({
                dialogError = null
                store.perform(onSuccess = { create = false }, onError = { dialogError = it }) {
                    val row = store.api.request("POST", "/me/collections", JSONObject().put("name", name.trim())).getJSONObject("data")
                    val collection = SavedCollection(row.getString("id"), row.getString("name"))
                    collections = (collections.orEmpty() + collection).sortedBy { it.name }
                    selectedId = collection.id
                }
            }, enabled = name.isNotBlank() && !store.busy) { Text("Tạo") }
        },
        dismissButton = { TextButton({ create = false }, enabled = !store.busy) { Text("Hủy") } }
    )
    deleting?.let { collection ->
        AlertDialog(
            onDismissRequest = { if (!store.busy) deleting = null },
            title = { Text("Xóa ${collection.name}?") },
            text = { Text("Bạn vẫn có thể tìm các quán trong mục Tất cả quán.") },
            confirmButton = {
                TextButton({
                    store.perform(onSuccess = { deleting = null }) {
                        store.api.request("DELETE", "/me/collections/${collection.id}")
                        collections = collections.orEmpty().filterNot { it.id == collection.id }
                        selectedId = null
                    }
                }, enabled = !store.busy) { Text("Xóa") }
            },
            dismissButton = { TextButton({ deleting = null }, enabled = !store.busy) { Text("Hủy") } }
        )
    }
    assigningSlug?.let { slug ->
        AlertDialog(
            onDismissRequest = { if (!store.busy) assigningSlug = null },
            title = { Text("Chọn bộ sưu tập") },
            text = {
                Column {
                    Text(store.savedRestaurants.find { it.id == slug }?.name.orEmpty(), color = C.Muted)
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(collections.orEmpty(), key = { it.id }) { collection ->
                            val checked = slug in collection.slugs
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(checked, { add ->
                                    dialogError = null
                                    store.perform(onError = { dialogError = it }) {
                                        store.api.request(if (add) "PUT" else "DELETE", "/me/collections/${collection.id}/restaurants/${encoded(slug)}")
                                        collections = collections.orEmpty().map {
                                            if (it.id != collection.id) it else it.copy(slugs = if (add) it.slugs + slug else it.slugs - slug)
                                        }
                                    }
                                }, enabled = !store.busy)
                                Text(collection.name)
                            }
                        }
                    }
                    dialogError?.let { Text(it, color = C.Error) }
                }
            },
            confirmButton = { TextButton({ assigningSlug = null }, enabled = !store.busy) { Text("Xong") } }
        )
    }
}
