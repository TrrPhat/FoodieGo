package com.app.foodiego.ui.screens.map

import kotlinx.coroutines.isActive
import com.app.foodiego.domain.normalized
import com.app.foodiego.ui.components.common.FgIcon
import com.app.foodiego.ui.components.common.PopButton
import com.app.foodiego.ui.components.common.PopCard
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popIn
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.common.CategoryChips
import com.app.foodiego.ui.components.common.EditorialCard
import com.app.foodiego.ui.components.common.EmptyState
import com.app.foodiego.ui.components.common.ErrorContent
import com.app.foodiego.ui.components.common.FoodPhoto
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.LoadingContent
import com.app.foodiego.ui.components.common.MainEffect
import com.app.foodiego.ui.components.map.OsmRestaurantMap
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.restaurant.RESTAURANTS_PER_BATCH
import com.app.foodiego.ui.components.restaurant.RestaurantGridCard
import com.app.foodiego.ui.components.restaurant.RestaurantLoadMore
import com.app.foodiego.ui.components.common.SecondaryButton
import com.app.foodiego.ui.components.common.SectionTitle
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.components.restaurant.restaurantGridColumns
import com.app.foodiego.viewmodel.FoodieStore

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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

private const val LOCATION_DENIED = "FoodieGo chưa được phép xem vị trí. Bấm Thử lại, hoặc bật quyền Vị trí trong Cài đặt. Bạn vẫn xem được quán theo khu vực bên dưới."

private const val RECENT_FIX_MS = 10 * 60 * 1000L

/**
 * Lấy vị trí theo thứ tự: vị trí gần nhất đã lưu trên máy (còn mới trong 10 phút),
 * rồi GPS và mạng lần lượt. GPS nguội hoặc ở trong nhà thường không ra vị trí trong vài giây đầu.
 */
private suspend fun currentFix(manager: LocationManager, context: android.content.Context, precise: Boolean): Location? {
    val providers = buildList {
        if (precise && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
        if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
    }
    if (providers.isEmpty()) throw IllegalStateException("Bật vị trí trên thiết bị để tìm quán gần bạn.")
    val now = System.currentTimeMillis()
    providers.asSequence()
        .mapNotNull { manager.getLastKnownLocation(it) }
        .firstOrNull { now - it.time < RECENT_FIX_MS }
        ?.let { return it }
    for (provider in providers) {
        val fix = withTimeoutOrNull(12_000) {
            suspendCancellableCoroutine { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                manager.getCurrentLocation(provider, signal, context.mainExecutor) { value -> if (continuation.isActive) continuation.resume(value) }
            }
        }
        if (fix != null) return fix
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(store: FoodieStore, initialId: String?, onNavigate: (String) -> Unit, onSheet: (String) -> Unit, onMessage: (String) -> Unit) {
    val metrics = rememberAdaptiveMetrics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var location by rememberSaveable { mutableStateOf<Location?>(null) }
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
                location = currentFix(manager, context, precise)
                    ?: throw IllegalStateException("Chưa lấy được vị trí. Thử lại ở nơi có tín hiệu tốt hơn.")
                selected = null
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (denied: SecurityException) { error = LOCATION_DENIED }
            catch (failure: Exception) { error = failure.message ?: "Không lấy được vị trí." }
            finally { locating = false }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) locate() else error = LOCATION_DENIED
    }
    MainEffect(location, radius, retry, store.refreshVersion, store.district) {
        val current = location ?: return@MainEffect
        loading = true; error = null; nearby = emptyList()
        try { nearby = store.nearby(current.latitude, current.longitude, radius).distinctBy { it.id } }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { store.reportFailure(failure); error = failure.message ?: "Không tìm được quán gần bạn." }
        finally { if (isActive) loading = false }
    }
    val region = remember(store.restaurants, store.district) {
        val wanted = normalized(store.district)
        store.restaurants.filter { store.district == "Đà Nẵng" || normalized(it.district) == wanted }.distinctBy { it.id }
    }
    val list = if (location == null) region else nearby
    val focusedPlace = remember(selected, list, store.restaurants) {
        selected?.let { id -> list.find { it.id == id } ?: store.restaurants.find { it.id == id } }
    }
    var visibleLimit by rememberSaveable(radius, store.district, location?.latitude, location?.longitude) { mutableIntStateOf(RESTAURANTS_PER_BATCH) }

    val sheetState = rememberBottomSheetScaffoldState()
    val requestLocation = {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (coarse || fine) locate() else permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
    }
    fun focusOnMap(id: String) {
        selected = id
        scope.launch {
            listState.scrollToItem(0)
            sheetState.bottomSheetState.partialExpand()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The map keeps the space above the resting sheet, so the camera centre is always visible
        val peek = (maxHeight * 0.46f).coerceIn(minOf(220.dp, maxHeight * 0.6f), 420.dp)
        val sheetMax = maxHeight - 72.dp
        BottomSheetScaffold(
            scaffoldState = sheetState,
            sheetPeekHeight = peek,
            sheetMaxWidth = metrics.maxContentWidth,
            sheetShape = RoundedCornerShape(topStart = FoodieRadii.hero, topEnd = FoodieRadii.hero),
            sheetContainerColor = C.Background,
            sheetContentColor = C.Ink,
            sheetShadowElevation = 0.dp,
            sheetTonalElevation = 0.dp,
            containerColor = C.Background,
            sheetDragHandle = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalDivider(thickness = 2.5.dp, color = C.Outline)
                    BottomSheetDefaults.DragHandle(color = C.Outline, width = 44.dp, height = 5.dp)
                }
            },
            sheetContent = {
                LazyVerticalGrid(
                    columns = restaurantGridColumns(),
                    state = listState,
                    modifier = Modifier.fillMaxWidth().height(sheetMax).testTag("nearby-grid"),
                    contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, bottom = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (focusedPlace != null) item(key = "focused-preview", span = { GridItemSpan(maxLineSpan) }) {
                        FocusedPlaceCard(
                            place = focusedPlace,
                            onClear = { selected = null },
                            onOpen = { onNavigate("detail/${focusedPlace.id}") },
                            onCheckin = { onSheet("checkin/${focusedPlace.id}") }
                        )
                    }
                    item(key = "heading", span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Quán gần bạn", style = MaterialTheme.typography.headlineMedium, color = C.Ink)
                            Text("Tìm theo vị trí hiện tại hoặc khám phá khu vực đã chọn.", color = C.InkSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (location != null) item(key = "radius", span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CategoryChips(listOf(1, 2, 5, 10).map { "$it km" }, "$radius km") { radius = it.substringBefore(' ').toInt() }
                            Text("Tìm quanh vị trí hiện tại, không giới hạn theo khu vực đã chọn.", color = C.BlueText, style = MaterialTheme.typography.bodySmall)
                            TextAction("Xem quán theo khu vực", Glyph.Arrow) { location = null; error = null }
                        }
                    }
                    if (error != null) item(key = "error", span = { GridItemSpan(maxLineSpan) }) { ErrorContent(error!!) { if (location != null) retry++ else requestLocation() } }
                    if (loading) item(key = "loading", span = { GridItemSpan(maxLineSpan) }) { LoadingContent("Đang tìm quán trong bán kính $radius km…") }
                    else {
                        if (location != null && list.isEmpty() && error == null) item(key = "empty-radius", span = { GridItemSpan(maxLineSpan) }) {
                            EditorialCard("Chưa có quán trong bán kính này", "Thử tăng bán kính hoặc xem quán theo khu vực. Quán thiếu tọa độ sẽ không được tính khoảng cách.", Glyph.Pin)
                        }
                        if (location == null) item(key = "region", span = { GridItemSpan(maxLineSpan) }) { SectionTitle("${store.district} · ${list.size} quán", "Đổi khu vực") { onSheet("location") } }
                        items(list.take(visibleLimit), key = { "restaurant-${it.id}" }) { r ->
                            val distanceText = if (location != null && r.latitude != null && r.longitude != null) {
                                val distance = FloatArray(1)
                                Location.distanceBetween(location!!.latitude, location!!.longitude, r.latitude, r.longitude, distance)
                                "${String.format(java.util.Locale.US, "%.1f", distance[0] / 1000)} km đường chim bay"
                            } else if (r.latitude == null || r.longitude == null) "Chưa có tọa độ xác minh" else null
                            RestaurantGridCard(
                                r, r.id in store.saved, { onNavigate("detail/${r.id}") }, { store.toggleSaved(r.id) },
                                supportingText = distanceText,
                                onShowMap = if (r.latitude != null && r.longitude != null) ({ focusOnMap(r.id) }) else null
                            )
                        }
                        if (list.isNotEmpty()) item(key = "load-more", span = { GridItemSpan(maxLineSpan) }) {
                            RestaurantLoadMore(minOf(visibleLimit, list.size), list.size) { visibleLimit += RESTAURANTS_PER_BATCH }
                        }
                        if (location == null && list.isEmpty()) item(key = "empty-region", span = { GridItemSpan(maxLineSpan) }) {
                            EmptyState("Khu vực chưa có quán", "Chọn khu vực khác để khám phá.", "Đổi khu vực", Glyph.Map) { onSheet("location") }
                        }
                    }
                }
            }
        ) {
            Box(Modifier.fillMaxWidth().height(this@BoxWithConstraints.maxHeight - peek + 24.dp)) {
                OsmRestaurantMap(remember(list, focusedPlace) { (list + listOfNotNull(focusedPlace)).distinctBy { it.id } }, location, radius, selected, onOpenRestaurant = { focusOnMap(it) }, fullBleed = true)
                Row(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = metrics.horizontalPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PopButton(
                        text = if (locating) "Đang lấy vị trí…" else "Vị trí của tôi",
                        modifier = Modifier.weight(1f),
                        enabled = !locating,
                        glyph = Glyph.Pin,
                        onClick = requestLocation
                    )
                    SecondaryButton(
                        text = if (store.district == "Đà Nẵng") "Khu vực" else store.district,
                        modifier = Modifier.weight(0.8f),
                        glyph = Glyph.Map
                    ) { onSheet("location") }
                }
            }
        }
    }
}

@Composable
private fun FocusedPlaceCard(place: Restaurant, onClear: () -> Unit, onOpen: () -> Unit, onCheckin: () -> Unit) {
    PopCard(Modifier.fillMaxWidth().padding(end = 4.dp).popIn(), color = C.PaintYellow, contentColor = C.PaintInk, raised = true) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val shape = RoundedCornerShape(FoodieRadii.compact)
                FoodPhoto(place, Modifier.size(76.dp).clip(shape).border(popBorder(color = C.PaintInk), shape), compact = true)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(place.name, style = MaterialTheme.typography.titleMedium, color = C.PaintInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(place.category, style = MaterialTheme.typography.bodySmall, color = C.PaintInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(place.price, style = MaterialTheme.typography.labelMedium, color = C.PaintInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onClear, modifier = Modifier.size(48.dp)) { FgIcon(Glyph.Close, color = C.PaintInk, description = "Bỏ chọn ghim") }
            }
            if (place.latitude == null || place.longitude == null) Text(
                "Quán chưa có tọa độ xác minh nên chưa có ghim. Tìm theo địa chỉ: ${place.address}",
                style = MaterialTheme.typography.bodySmall,
                color = C.PaintInk
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryButton("Xem quán", Modifier.weight(1f), onClick = onOpen)
                SecondaryButton("Check-in", Modifier.weight(1f), onClick = onCheckin)
            }
        }
    }
}
