package com.app.foodiego.ui.screens

import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.CategoryChips
import com.app.foodiego.ui.components.EditorialCard
import com.app.foodiego.ui.components.EmptyState
import com.app.foodiego.ui.components.ErrorContent
import com.app.foodiego.ui.components.Eyebrow
import com.app.foodiego.ui.components.FoodPhoto
import com.app.foodiego.ui.components.Glyph
import com.app.foodiego.ui.components.LoadingContent
import com.app.foodiego.ui.components.MainEffect
import com.app.foodiego.ui.components.OsmRestaurantMap
import com.app.foodiego.ui.components.PrimaryButton
import com.app.foodiego.ui.components.RESTAURANTS_PER_BATCH
import com.app.foodiego.ui.components.RestaurantGridCard
import com.app.foodiego.ui.components.RestaurantLoadMore
import com.app.foodiego.ui.components.RoundAction
import com.app.foodiego.ui.components.SecondaryButton
import com.app.foodiego.ui.components.SectionTitle
import com.app.foodiego.ui.components.TextAction
import com.app.foodiego.ui.components.restaurantGridColumns
import com.app.foodiego.viewmodel.FoodieStore

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@Composable
fun MapScreen(store: FoodieStore, initialId: String?, onNavigate: (String) -> Unit, onSheet: (String) -> Unit, onMessage: (String) -> Unit) {
    val metrics = rememberAdaptiveMetrics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var location by remember { mutableStateOf<Location?>(null) }
    var radius by rememberSaveable { mutableIntStateOf(5) }
    var nearby by remember { mutableStateOf<List<Restaurant>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var locating by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var selected by rememberSaveable(initialId) { mutableStateOf(initialId) }
    val listState = rememberLazyGridState()
    fun locate() {
        scope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
            locating = true; error = null
            try {
                val manager = context.getSystemService(LocationManager::class.java)
                val precise = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val provider = if (precise && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
                if (!manager.isProviderEnabled(provider)) throw IllegalStateException("Bật vị trí trên thiết bị để tìm quán gần bạn.")
                location = withTimeoutOrNull(15000) {
                    suspendCancellableCoroutine { continuation ->
                        val signal = CancellationSignal()
                        continuation.invokeOnCancellation { signal.cancel() }
                        manager.getCurrentLocation(provider, signal, context.mainExecutor) { value -> if (continuation.isActive) continuation.resume(value) }
                    }
                } ?: throw IllegalStateException("Chưa lấy được vị trí. Thử lại ở nơi có tín hiệu tốt hơn.")
                selected = null
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { error = failure.message ?: "Không lấy được vị trí." }
            finally { locating = false }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) locate() else error = "Bạn chưa cho phép vị trí. Vẫn có thể khám phá quán theo khu vực bên dưới."
    }
    MainEffect(location, radius, retry, store.refreshVersion, store.district) {
        val current = location ?: return@MainEffect
        loading = true; error = null; nearby = emptyList()
        try { nearby = store.nearby(current.latitude, current.longitude, radius) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { error = failure.message }
        finally { loading = false }
    }
    val region = store.restaurants.filter { store.district == "Đà Nẵng" || it.district == store.district }
    val list = if (location == null) region else nearby
    val focusedPlace = remember(selected, list, store.restaurants) {
        selected?.let { id -> list.find { it.id == id } ?: store.restaurants.find { it.id == id } }
    }
    var visibleLimit by rememberSaveable(radius, store.district, location?.latitude, location?.longitude) { mutableIntStateOf(RESTAURANTS_PER_BATCH) }

    LazyVerticalGrid(
        columns = restaurantGridColumns(),
        state = listState,
        modifier = Modifier.testTag("nearby-grid"),
        contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(if (metrics.isCompactWidth) 10.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Quán gần bạn",
                        style = MaterialTheme.typography.headlineLarge,
                        color = C.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    RoundAction(Glyph.Pin, "Chọn khu vực", soft = true) { onSheet("location") }
                }
                Text("Tìm theo vị trí hiện tại hoặc khám phá khu vực đã chọn.", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton(if (locating) "Đang lấy vị trí…" else "Vị trí của tôi", Modifier.weight(1f), enabled = !locating) {
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (coarse || fine) locate() else permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                }
                SecondaryButton(if (store.district == "Đà Nẵng") "Khu vực" else store.district) { onSheet("location") }
            }
        }
        if (location != null) item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(C.BlueSoft.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                    .border(1.dp, C.Blue.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryChips(listOf(1, 2, 5, 10).map { "$it km" }, "$radius km") { radius = it.substringBefore(' ').toInt() }
                Text("GPS: ${String.format(java.util.Locale.US, "%.5f, %.5f", location!!.latitude, location!!.longitude)}", color = C.BlueText, style = MaterialTheme.typography.bodySmall)
            }
        }
        item(key = "osm-map", span = { GridItemSpan(maxLineSpan) }) {
            OsmRestaurantMap(list, location, radius, selected, onOpenRestaurant = { clickedId ->
                selected = clickedId
            }, mapHeight = if (metrics.isCompactHeight) 220.dp else 300.dp)
        }
        if (focusedPlace != null) item(key = "focused-preview", span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = C.Surface,
                shadowElevation = 5.dp
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FoodPhoto(
                            restaurant = focusedPlace,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Eyebrow("Đang chọn trên bản đồ", C.PrimaryStrong)
                            Text(focusedPlace.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${focusedPlace.category} · ${focusedPlace.price}", style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1)
                        }
                        RoundAction(Glyph.Close, "Bỏ chọn ghim") { selected = null }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton("Xem quán", Modifier.weight(1f)) { onNavigate("detail/${focusedPlace.id}") }
                        SecondaryButton("Check-in") { onSheet("checkin/${focusedPlace.id}") }
                    }
                }
            }
        }
        if (error != null) item(span = { GridItemSpan(maxLineSpan) }) { ErrorContent(error!!) { if (location != null) retry++ else locate() } }
        if (loading) item(span = { GridItemSpan(maxLineSpan) }) { LoadingContent("Đang tìm quán trong bán kính $radius km…") }
        else {
            if (location != null && list.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorialCard("Chưa có quán trong bán kính này", "Kiểm tra vị trí GPS ở trên, thử tăng bán kính hoặc xem quán theo khu vực. Quán thiếu tọa độ sẽ không được tính khoảng cách.", Glyph.Pin)
                    TextAction("Xem quán theo khu vực", Glyph.Arrow) { location = null }
                }
            }
            if (location == null) item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("${store.district} · ${list.size} quán", "Đổi khu vực") { onSheet("location") } }
            items(list.take(visibleLimit), key = { "restaurant-${it.id}" }) { r ->
                val distanceText = if (location != null && r.latitude != null && r.longitude != null) {
                    val distance = FloatArray(1)
                    Location.distanceBetween(location!!.latitude, location!!.longitude, r.latitude, r.longitude, distance)
                    "${String.format(java.util.Locale.US, "%.1f", distance[0] / 1000)} km đường chim bay"
                } else if (r.latitude == null || r.longitude == null) "Chưa có tọa độ xác minh" else null
                RestaurantGridCard(
                    r, r.id in store.saved, { onNavigate("detail/${r.id}") }, { store.toggleSaved(r.id) },
                    supportingText = distanceText,
                    onShowMap = if (r.latitude != null && r.longitude != null) ({
                        selected = r.id
                        scope.launch { listState.animateScrollToItem(if (location != null) 3 else 2) }
                        Unit
                    }) else null
                )
            }
            if (list.isNotEmpty()) item(key = "load-more", span = { GridItemSpan(maxLineSpan) }) {
                RestaurantLoadMore(minOf(visibleLimit, list.size), list.size) { visibleLimit += RESTAURANTS_PER_BATCH }
            }
            if (location == null && list.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState("Khu vực chưa có quán", "Chọn khu vực khác để khám phá.", "Đổi khu vực", Glyph.Map) { onSheet("location") }
            }
        }
    }
}
