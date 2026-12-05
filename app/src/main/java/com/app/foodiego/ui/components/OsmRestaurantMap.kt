@file:Suppress("DEPRECATION")

package com.app.foodiego.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.location.Location
import android.net.Uri
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.theme.FoodieColors
import okhttp3.Cache
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.IconFactory
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.annotations.PolylineOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.module.http.HttpRequestUtil
import java.io.File

/** OSM raster tiles: normal interactive viewing only, HTTP cache and visible attribution. */
@Composable
fun OsmRestaurantMap(
    restaurants: List<Restaurant>,
    location: Location?,
    radius: Int,
    focusedId: String?,
    onOpenRestaurant: (String) -> Unit,
    routeOrder: Map<String, Int> = emptyMap(),
    mapHeight: Dp = 310.dp
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val open by rememberUpdatedState(onOpenRestaurant)
    var mapError by remember { mutableStateOf(false) }
    val view = remember(context) { RestaurantMapView(context) { mapError = true } }
    DisposableEffect(view, owner) {
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStart()
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onResume()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            view.onPause(); view.onStop(); view.onDestroy()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(mapHeight)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, FoodieColors.Border, RoundedCornerShape(24.dp))
        ) {
            AndroidView(
                factory = { view },
                modifier = Modifier.fillMaxWidth().height(mapHeight),
                update = { it.show(restaurants, location, radius, focusedId, routeOrder) { id -> open(id) } }
            )
            Surface(
                color = FoodieColors.Surface.copy(alpha = .94f),
                shape = RoundedCornerShape(topStart = 12.dp),
                border = BorderStroke(1.dp, FoodieColors.Border),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/copyright"))) } }
            ) {
                Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                    Text("© OpenStreetMap contributors", style = MaterialTheme.typography.bodySmall, color = FoodieColors.Ink)
                }
            }
        }
        Text(
            text = when {
                mapError -> "Không tải được nền bản đồ. Kiểm tra Internet; bạn vẫn có thể xem danh sách quán."
                routeOrder.isNotEmpty() -> "Đường nối theo thứ tự Sáng → Trưa → Chiều → Tối · Chạm ghim để mở quán"
                else -> "Chạm ghim cam để xem nhanh · Chấm xanh là vị trí của bạn"
            },
            color = if (mapError) FoodieColors.Error else FoodieColors.Muted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Suppress("DEPRECATION")
private class RestaurantMapView(context: Context, onFailure: () -> Unit) : MapView(
    configure(context), MapLibreMapOptions.createFromAttributes(context).textureMode(true)
) {
    private var map: MapLibreMap? = null
    private var render: (() -> Unit)? = null
    private var focusKey = ""
    private var contentKey = ""
    private val ids = mutableMapOf<Long, String>()

    init {
        onCreate(null)
        addOnDidFailLoadingMapListener { onFailure() }
        getMapAsync { ready ->
            ready.uiSettings.isAttributionEnabled = true
            ready.setStyle(Style.Builder().fromJson(STYLE)) {
                map = ready
                ready.setOnMarkerClickListener { marker ->
                    ids[marker.id]?.let { selected -> onSelected(selected) }
                    true
                }
                render?.invoke()
            }
        }
    }

    private var onSelected: (String) -> Unit = {}

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(event.actionMasked != MotionEvent.ACTION_UP && event.actionMasked != MotionEvent.ACTION_CANCEL)
        return super.onTouchEvent(event)
    }

    fun show(
        rows: List<Restaurant>,
        location: Location?,
        radius: Int,
        focusedId: String?,
        routeOrder: Map<String, Int>,
        onSelected: (String) -> Unit
    ) {
        this.onSelected = onSelected
        render = {
            val ready = map!!
            val valid = rows.filter { it.latitude != null && it.longitude != null }
            val routeSig = routeOrder.entries.sortedBy { it.value }.joinToString(",") { "${it.key}:${it.value}" }
            val key = valid.joinToString { "${it.id}:${it.latitude}:${it.longitude}" } + ":${location?.latitude}:${location?.longitude}:$focusedId:$routeSig"
            if (key != contentKey) {
                ready.clear(); ids.clear()
                val mapCenter = location?.let { LatLng(it.latitude, it.longitude) } ?: LatLng(16.0678, 108.2208)
                val visibleMarkers = if (routeOrder.isNotEmpty()) {
                    valid.filter { it.id in routeOrder }.sortedBy { routeOrder[it.id] ?: 99 }
                } else {
                    val selectedPlace = valid.firstOrNull { it.id == focusedId }
                    val corePlaces = valid.filterNot { it.isOpenData }
                    val nearbyOpenPlaces = valid.filter { it.isOpenData }.sortedBy {
                        val latDistance = it.latitude!! - mapCenter.latitude
                        val lonDistance = (it.longitude!! - mapCenter.longitude) * kotlin.math.cos(Math.toRadians(mapCenter.latitude))
                        latDistance * latDistance + lonDistance * lonDistance
                    }
                    val placesByCell = linkedMapOf<String, Restaurant>()
                    nearbyOpenPlaces.forEach { place ->
                        val cell = "${kotlin.math.floor(place.latitude!! / .004)}:${kotlin.math.floor(place.longitude!! / .004)}"
                        if (cell !in placesByCell) placesByCell[cell] = place
                    }
                    val openPlaces = placesByCell.values.take(40)
                    (corePlaces + openPlaces + listOfNotNull(selectedPlace)).distinctBy { it.id }
                }

                if (routeOrder.isNotEmpty() && visibleMarkers.size >= 2) {
                    val pts = visibleMarkers.map { LatLng(it.latitude!!, it.longitude!!) }
                    ready.addPolyline(
                        PolylineOptions()
                            .addAll(pts)
                            .color(android.graphics.Color.parseColor("#FF5A36"))
                            .width(4.5f)
                    )
                }

                visibleMarkers.forEach { r ->
                    val isFocused = r.id == focusedId
                    val order = routeOrder[r.id]
                    val marker = ready.addMarker(
                        MarkerOptions()
                            .position(LatLng(r.latitude!!, r.longitude!!))
                            .title(if (order != null) "Trạm $order · ${r.name}" else r.name)
                            .snippet(r.price)
                            .icon(icon(FoodieColors.Primary.toArgb(), highlighted = isFocused, badgeNumber = order))
                    )
                    ids[marker.id] = r.id
                }
                location?.let {
                    ready.addMarker(
                        MarkerOptions()
                            .position(LatLng(it.latitude, it.longitude))
                            .title("Vị trí của bạn")
                            .icon(icon(FoodieColors.Blue.toArgb(), highlighted = false, badgeNumber = null))
                    )
                }
                contentKey = key
            }
            val selected = valid.find { it.id == focusedId }
            val nextFocus = "$focusedId:${selected?.latitude}:${location?.latitude}:${location?.longitude}:$radius:${routeOrder.keys.joinToString()}"
            if (focusKey != nextFocus) {
                val orderedCoords = valid.filter { it.id in routeOrder }
                val target = selected?.let { LatLng(it.latitude!!, it.longitude!!) }
                    ?: orderedCoords.takeIf { it.isNotEmpty() }?.let { list ->
                        LatLng(list.map { it.latitude!! }.average(), list.map { it.longitude!! }.average())
                    }
                    ?: location?.let { LatLng(it.latitude, it.longitude) }
                    ?: valid.firstOrNull()?.let { LatLng(it.latitude!!, it.longitude!!) }
                    ?: LatLng(16.0678, 108.2208)
                val zoomLevel = when {
                    selected != null -> 15.0
                    routeOrder.isNotEmpty() -> 12.6
                    location != null -> when (radius) { 1 -> 14.0; 2 -> 13.0; 5 -> 12.0; else -> 11.0 }
                    else -> 13.0
                }
                ready.cameraPosition = CameraPosition.Builder().target(target).zoom(zoomLevel).build()
                focusKey = nextFocus
            }
        }
        if (map != null) render?.invoke()
    }

    private fun icon(color: Int, highlighted: Boolean, badgeNumber: Int?): org.maplibre.android.annotations.Icon {
        val baseDp = if (highlighted || badgeNumber != null) 42 else 34
        val size = (baseDp * resources.displayMetrics.density).toInt()
        val image = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (highlighted) {
            paint.color = FoodieColors.Tertiary.toArgb()
            canvas.drawCircle(size / 2f, size / 2f, size * .46f, paint)
        }
        paint.color = ColorWhiteArgb
        canvas.drawCircle(size / 2f, size / 2f, size * .41f, paint)
        paint.color = color
        canvas.drawCircle(size / 2f, size / 2f, size * (if (badgeNumber != null) .35f else .29f), paint)
        if (badgeNumber != null) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = ColorWhiteArgb
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                textSize = size * 0.42f
            }
            val fm = textPaint.fontMetrics
            val yPos = size / 2f - (fm.ascent + fm.descent) / 2f
            canvas.drawText(badgeNumber.toString(), size / 2f, yPos, textPaint)
        }
        return IconFactory.getInstance(context).fromBitmap(image)
    }

    companion object {
        private const val ColorWhiteArgb = -0x1
        private var configured = false
        private fun configure(context: Context): Context {
            MapLibre.getInstance(context)
            if (!configured) {
                HttpRequestUtil.setOkHttpClient(OkHttpClient.Builder()
                    .cache(Cache(File(context.cacheDir, "osm-http"), 50L * 1024 * 1024))
                    .addInterceptor { chain -> chain.proceed(chain.request().newBuilder()
                        .header("User-Agent", "FoodieGo/3.0 (com.app.foodiego; Android)").build()) }.build())
                configured = true
            }
            return context
        }
        private val STYLE = """{"version":8,"sources":{"osm":{"type":"raster","tiles":["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],"tileSize":256,"maxzoom":19,"attribution":"© <a href='https://www.openstreetmap.org/copyright'>OpenStreetMap contributors</a>"}},"layers":[{"id":"osm","type":"raster","source":"osm"}]}"""
    }
}
