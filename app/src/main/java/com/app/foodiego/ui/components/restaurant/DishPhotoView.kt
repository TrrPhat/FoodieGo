package com.app.foodiego.ui.components.restaurant

import com.app.foodiego.ui.components.common.IllustrationTag
import com.app.foodiego.ui.components.common.UX_TRANSITION_MS
import com.app.foodiego.ui.components.common.areUxAnimationsEnabled
import com.app.foodiego.ui.components.mascot.categoryPaint

import com.app.foodiego.domain.dishGroupFor
import com.app.foodiego.domain.variantIndex
import com.app.foodiego.model.Restaurant

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An openly licensed photo of a dish. It never shows the place itself, so every use carries a label. */
data class DishPhoto(val resId: Int, val author: String, val license: String, val sourceUrl: String)

fun dishPhotoFor(restaurant: Restaurant): DishPhoto {
    val photos = dishPhotos.getValue(dishGroupFor(restaurant))
    return photos[variantIndex(restaurant, photos.size)]
}

private val dishBitmaps = object : LruCache<Int, Bitmap>(32 * 1024 * 1024) {
    override fun sizeOf(key: Int, value: Bitmap) = value.byteCount
}

private fun decodeDish(resources: Resources, resId: Int): Bitmap? =
    runCatching { BitmapFactory.decodeResource(resources, resId) }.getOrNull()?.also { dishBitmaps.put(resId, it) }

/** [compact] is for thumbnails, where a corner tag would hide the dish. */
@Composable
fun DishPhotoView(
    restaurant: Restaurant,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    labelAlignment: Alignment = Alignment.BottomStart
) {
    val photo = remember(restaurant) { dishPhotoFor(restaurant) }
    val resources = LocalContext.current.resources
    val cached = remember(photo) { dishBitmaps.get(photo.resId) }
    val bitmap by produceState(cached, photo) {
        value = cached ?: withContext(Dispatchers.IO) { decodeDish(resources, photo.resId) }
    }
    val alpha by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = if (areUxAnimationsEnabled() && cached == null) tween(UX_TRANSITION_MS) else tween(0),
        label = "dishPhotoAlpha"
    )
    Box(modifier.background(categoryPaint(restaurant.categorySlug, restaurant.category))) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null, // The label says what the picture is
                modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha },
                contentScale = ContentScale.Crop
            )
        }
        if (compact) Text(
            text = "Minh họa",
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(C.PaintCream).padding(top = 1.dp, bottom = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = C.PaintInk,
            textAlign = TextAlign.Center,
            maxLines = 1
        ) else IllustrationTag(Modifier.align(labelAlignment).padding(10.dp))
    }
}
