@file:Suppress("DEPRECATION")

package com.app.foodiego.ui.components.map

import com.app.foodiego.ui.components.common.InlineStatusBanner
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.mascot.categoryPaint
import com.app.foodiego.ui.components.mascot.foodStickerDrawableFor

import android.graphics.BitmapFactory
import android.graphics.RectF
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.Role
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke
import org.maplibre.android.style.layers.PropertyFactory
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.location.Location
import android.net.Uri
import android.view.MotionEvent
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import org.maplibre.android.camera.CameraUpdateFactory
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
    mapHeight: Dp = 310.dp,
    fullBleed: Boolean = false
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
    val dark = FoodieColors.darkThemeActive
    val shape = RoundedCornerShape(FoodieRadii.hero)
    val message = when {
        mapError -> "Không tải được nền bản đồ. Kiểm tra Internet; bạn vẫn có thể xem danh sách quán."
        routeOrder.isNotEmpty() -> "Đường nối theo thứ tự Sáng → Trưa → Chiều → Tối · Chạm ghim để xem trạm"
        else -> "Chạm biển món để xem nhanh · Chấm xanh là vị trí của bạn"
    }
    Column(
        modifier = if (fullBleed) Modifier.fillMaxSize() else Modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            if (fullBleed) Modifier.fillMaxSize()
            else Modifier.fillMaxWidth().height(mapHeight).clip(shape).border(popBorder(), shape)
        ) {
            AndroidView(
                factory = { view },
                modifier = Modifier.fillMaxSize(),
                update = {
                    it.dim(dark)
                    it.show(restaurants, location, radius, focusedId, routeOrder) { id -> open(id) }
                }
            )
            Surface(
                color = FoodieColors.Surface,
                shape = RoundedCornerShape(FoodieRadii.compact),
                border = popBorder(),
                modifier = Modifier.align(if (fullBleed) Alignment.CenterEnd else Alignment.TopStart).padding(12.dp)
            ) {
                Column {
                    MapControl("+", "Phóng to") { view.zoomIn() }
                    HorizontalDivider(Modifier.width(48.dp), FoodieStroke.chip, FoodieColors.Outline)
                    MapControl("−", "Thu nhỏ") { view.zoomOut() }
                    HorizontalDivider(Modifier.width(48.dp), FoodieStroke.chip, FoodieColors.Outline)
                    MapControl("⌾", if (location != null) "Về vị trí của tôi" else "Về giữa bản đồ") { view.recenter() }
                }
            }
            Box(
                contentAlignment = Alignment.BottomStart,
                modifier = Modifier
                    .align(if (fullBleed) Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(bottom = if (fullBleed) 28.dp else 0.dp)
                    .clickable(role = Role.Button) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/copyright"))) } }
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = "© OpenStreetMap contributors",
                    style = MaterialTheme.typography.labelSmall,
                    color = FoodieColors.Ink,
                    modifier = Modifier
                        .background(FoodieColors.Surface.copy(alpha = .92f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            if (fullBleed && mapError) {
                InlineStatusBanner(message, modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp))
            }
        }
        if (!fullBleed) Text(
            text = message,
            color = if (mapError) FoodieColors.Error else FoodieColors.Muted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Suppress("DEPRECATION")
private class RestaurantMapView(context: Context, onFailure: () -> Unit) : MapView(
    configure(context), MapLibreMapOptions.createFromAttributes(context).textureMode(true)
        // Paper instead of a black hole while the first tiles arrive
        .foregroundLoadColor(FoodieColors.SurfaceVariant.toArgb())
) {
    private var map: MapLibreMap? = null
    private var render: (() -> Unit)? = null
    private var focusKey = ""
    private var contentKey = ""
    private val ids = mutableMapOf<Long, String>()
    private var lastLocation: LatLng? = null
    private var home: CameraPosition? = null

    init {
        onCreate(null)
        addOnDidFailLoadingMapListener { onFailure() }
        getMapAsync { ready ->
            ready.uiSettings.isAttributionEnabled = true
            ready.setStyle(Style.Builder().fromJson(STYLE)) {
                map = ready
                applyDim()
                ready.setOnMarkerClickListener { marker ->
                    ids[marker.id]?.let { selected -> onSelected(selected) }
                    true
                }
                render?.invoke()
            }
        }
    }

    private var onSelected: (String) -> Unit = {}
    private var dimmed = false
    private val icons = mutableMapOf<String, org.maplibre.android.annotations.Icon>()

    /** Night mode only turns the light down on the same tiles. */
    fun dim(dark: Boolean) {
        if (dimmed == dark) return
        dimmed = dark
        applyDim()
    }

    private fun applyDim() {
        map?.style?.getLayer("paper")?.setProperties(PropertyFactory.backgroundColor(FoodieColors.SurfaceVariant.toArgb()))
        map?.style?.getLayer("osm")?.setProperties(
            PropertyFactory.rasterBrightnessMax(if (dimmed) 0.62f else 1f),
            PropertyFactory.rasterSaturation(if (dimmed) -0.25f else 0f)
        )
    }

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
        lastLocation = location?.let { LatLng(it.latitude, it.longitude) }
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
                            .color(FoodieColors.PaintChili.toArgb())
                            .width(5f)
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
                            .icon(if (order != null) numberSign(order, isFocused) else dishSign(r, isFocused))
                    )
                    ids[marker.id] = r.id
                }
                location?.let {
                    ready.addMarker(
                        MarkerOptions()
                            .position(LatLng(it.latitude, it.longitude))
                            .title("Vị trí của bạn")
                            .icon(hereDot())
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
                val camera = CameraPosition.Builder().target(target).zoom(zoomLevel).build()
                home = camera
                ready.cameraPosition = camera
                focusKey = nextFocus
            }
        }
        if (map != null) render?.invoke()
    }

    fun zoomIn() { map?.animateCamera(CameraUpdateFactory.zoomIn()) }

    fun zoomOut() { map?.animateCamera(CameraUpdateFactory.zoomOut()) }

    fun recenter() {
        map?.animateCamera(
            lastLocation?.let { CameraUpdateFactory.newLatLng(it) }
                ?: CameraUpdateFactory.newCameraPosition(home ?: CameraPosition.Builder().target(LatLng(16.0678, 108.2208)).zoom(13.0).build())
        )
    }

    /** Tiny shop sign: dish picture on its paint, brown frame. The chosen one is bigger with a chili frame. */
    private fun dishSign(place: Restaurant, highlighted: Boolean): org.maplibre.android.annotations.Icon {
        val res = foodStickerDrawableFor(place.categorySlug, place.category)
        return icons.getOrPut("dish:$res:$highlighted") {
            plaque(if (highlighted) 54 else 34, categoryPaint(place.categorySlug, place.category).toArgb(), highlighted) { canvas, box ->
                val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeResource(resources, res, options)?.let {
                    canvas.drawBitmap(it, null, box, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                }
            }
        }
    }

    private fun numberSign(order: Int, highlighted: Boolean) = icons.getOrPut("stop:$order:$highlighted") {
        plaque(if (highlighted) 50 else 38, (if (highlighted) FoodieColors.PaintYellow else FoodieColors.PaintChili).toArgb(), highlighted) { canvas, box ->
            val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = (if (highlighted) FoodieColors.PaintInk else FoodieColors.OnPaintChili).toArgb()
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                textSize = box.height() * 0.72f
            }
            canvas.drawText(order.toString(), box.centerX(), box.centerY() - (text.ascent() + text.descent()) / 2f, text)
        }
    }

    private fun plaque(sizeDp: Int, fill: Int, highlighted: Boolean, draw: (Canvas, RectF) -> Unit): org.maplibre.android.annotations.Icon {
        val density = resources.displayMetrics.density
        val size = (sizeDp * density).toInt()
        val image = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val line = (if (highlighted) 3f else 2f) * density
        val drop = 2f * density
        val corner = 8f * density
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val frame = RectF(line / 2, line / 2, size - line / 2 - drop, size - line / 2 - drop)
        paint.color = FoodieColors.PaintInk.toArgb()
        canvas.drawRoundRect(RectF(frame).apply { offset(drop, drop) }, corner, corner, paint)
        paint.color = fill
        canvas.drawRoundRect(frame, corner, corner, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = line
        paint.color = (if (highlighted) FoodieColors.PaintChili else FoodieColors.PaintInk).toArgb()
        canvas.drawRoundRect(frame, corner, corner, paint)
        draw(canvas, RectF(frame).apply { inset(line, line) })
        return IconFactory.getInstance(context).fromBitmap(image)
    }

    private fun hereDot() = icons.getOrPut("here") {
        val size = (30 * resources.displayMetrics.density).toInt()
        val image = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        listOf(FoodieColors.PaintInk.toArgb() to .48f, ColorWhiteArgb to .42f, HereBlueArgb to .29f).forEach { (color, radius) ->
            paint.color = color
            canvas.drawCircle(size / 2f, size / 2f, size * radius, paint)
        }
        IconFactory.getInstance(context).fromBitmap(image)
    }

    companion object {
        private const val ColorWhiteArgb = -0x1
        private val HereBlueArgb = Color(0xFF1B5FAA).toArgb()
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
        private val STYLE = """{"version":8,"sources":{"osm":{"type":"raster","tiles":["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],"tileSize":256,"maxzoom":19,"attribution":"© <a href='https://www.openstreetmap.org/copyright'>OpenStreetMap contributors</a>"}},"layers":[{"id":"paper","type":"background","paint":{"background-color":"#FFE9B8"}},{"id":"osm","type":"raster","source":"osm"}]}"""
    }
}

@Composable
private fun MapControl(label: String, description: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = description }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.titleLarge, color = FoodieColors.Ink)
        }
    }
}
