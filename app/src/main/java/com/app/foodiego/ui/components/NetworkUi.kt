package com.app.foodiego.ui.components

import com.app.foodiego.BuildConfig
import com.app.foodiego.model.Restaurant

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val foodImages = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

@Composable
fun FoodPhoto(restaurant: Restaurant, modifier: Modifier = Modifier) {
    RemoteFoodPhoto(
        path = restaurant.imageUrl,
        description = "Món ăn tại ${restaurant.name}",
        modifier = modifier,
        categorySlug = restaurant.categorySlug,
        categoryName = restaurant.category
    )
}

@Composable
fun RemoteFoodPhoto(
    path: String?,
    description: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    categorySlug: String? = null,
    categoryName: String? = null
) {
    val cacheable = path?.startsWith("/uploads/") == true
    val reviewPhoto = path?.matches(Regex("/api/reviews/[1-9][0-9]*/photo(?:\\?v=[0-9]+)?")) == true
    val cachedBitmap = remember(path) { if (cacheable) foodImages.get(path.orEmpty()) else null }
    var attempt by remember(path) { mutableIntStateOf(0) }
    var failed by remember(path, attempt) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(cachedBitmap, path, attempt) {
        if (cachedBitmap != null && attempt == 0) {
            value = cachedBitmap
            failed = false
            return@produceState
        }
        value = null; failed = false
        if (path == null || (!cacheable && !reviewPhoto) || path.contains("..")) { failed = true; return@produceState }
        if (cacheable) foodImages.get(path)?.let { value = it; return@produceState }
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL(BuildConfig.API_BASE_URL + path).openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout = 8000; connection.readTimeout = 10000; connection.instanceFollowRedirects = false
                    check(connection.responseCode == 200)
                    val bytes = connection.inputStream.use { input ->
                        val output = java.io.ByteArrayOutputStream(); val chunk = ByteArray(8192)
                        while (true) { val n = input.read(chunk); if (n < 0) break; output.write(chunk, 0, n); check(output.size() <= 6 * 1024 * 1024) }
                        output.toByteArray()
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    check(bounds.outWidth > 0 && bounds.outHeight > 0)
                    val options = BitmapFactory.Options().apply { inSampleSize = 1; while (bounds.outWidth / inSampleSize > 1200 || bounds.outHeight / inSampleSize > 1200) inSampleSize *= 2 }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.also { if (cacheable) foodImages.put(path, it) }
                } finally { connection.disconnect() }
            }.getOrNull()
        }
        withContext(Dispatchers.Main.immediate) { value = loaded; failed = loaded == null }
    }
    val imageAlpha by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = if (areUxAnimationsEnabled() && cachedBitmap == null) tween(UX_TRANSITION_MS) else tween(0),
        label = "remotePhotoAlpha"
    )
    val placeholderBg = if (path == null && (categorySlug != null || categoryName != null)) {
        categoryPastelBg(categorySlug, categoryName)
    } else C.SurfaceVariant

    Box(modifier.background(placeholderBg), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = description,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = imageAlpha },
                contentScale = contentScale
            )
        } else if (path == null) {
            if (categorySlug != null || categoryName != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(10.dp)
                ) {
                    FoodCategorySticker(categorySlug, categoryName, size = 56.dp)
                    Text(
                        text = "Chưa có ảnh",
                        color = C.Muted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    FgIcon(Glyph.Bowl, Modifier.size(22.dp), C.Muted)
                    Text("Chưa có ảnh", color = C.Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else if (failed) {
            TextButton(
                onClick = { attempt++ },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                FgIcon(Glyph.Shuffle, Modifier.size(16.dp), C.PrimaryStrong)
                Spacer(Modifier.width(6.dp))
                Text("Tải lại ảnh", style = MaterialTheme.typography.bodySmall, color = C.PrimaryStrong)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .uxShimmer(RectangleShape),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = C.Primary,
                    trackColor = C.PrimarySoft
                )
            }
        }
    }
}

@Composable
fun LoadingContent(
    text: String = "Đang tải dữ liệu…",
    showSkeleton: Boolean = true
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showSkeleton) {
            ConcentricDotsSpinner(size = 112.dp) {
                ChefPinMascot(size = 54.dp, description = text)
            }
            Text(text, color = C.InkSecondary, style = MaterialTheme.typography.bodyMedium)
            RestaurantGridSkeleton(cardCount = 2, showFilterBar = false)
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = C.Primary,
                    trackColor = C.PrimarySoft
                )
                Text(text, color = C.Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun ErrorContent(message: String, onRetry: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(26.dp),
        color = C.Surface,
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ChefPinMascot(mood = com.app.foodiego.domain.DiscoveryMood.Sad, size = 76.dp)
            Text(
                text = message,
                color = C.InkSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            PrimaryButton("Thử lại", onClick = onRetry)
        }
    }
}
