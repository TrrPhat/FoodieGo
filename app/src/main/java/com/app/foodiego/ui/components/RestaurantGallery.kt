package com.app.foodiego.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.app.foodiego.model.Restaurant
import com.app.foodiego.model.RestaurantImage
import com.app.foodiego.ui.theme.FoodieColors as C
import kotlinx.coroutines.launch

@Composable
fun RestaurantGallery(restaurant: Restaurant) {
    val photos = restaurant.images.ifEmpty {
        restaurant.imageUrl?.let {
            listOf(RestaurantImage("cover", it, "Ảnh tại ${restaurant.name}", restaurant.credit))
        } ?: emptyList()
    }
    var fullScreen by rememberSaveable(restaurant.id) { mutableStateOf(false) }
    val pager = rememberPagerState(pageCount = { photos.size })
    val scope = rememberCoroutineScope()
    val animate = areUxAnimationsEnabled()
    if (photos.isEmpty()) {
        RestaurantPhoto(restaurant)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pager,
            key = { "${photos[it].id}:$it" },
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .testTag("restaurant-gallery")
        ) { index ->
            val photo = photos[index]
            RemoteFoodPhoto(
                path = photo.url,
                description = photo.altText,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(restaurant.ratio)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClickLabel = "Phóng to ảnh ${index + 1}") { fullScreen = true }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Ảnh ${pager.currentPage + 1}/${photos.size}",
                color = C.Muted,
                style = MaterialTheme.typography.bodySmall
            )
            if (photos.size > 1) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(photos.size.coerceAtMost(8)) { dotIndex ->
                        val isCurrent = dotIndex == pager.currentPage
                        val dotWidth by animateDpAsState(
                            targetValue = if (isCurrent) 16.dp else 6.dp,
                            animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
                            label = "galleryDotWidth"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isCurrent) C.Primary else C.Border,
                            animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
                            label = "galleryDotColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .background(dotColor, CircleShape)
                        )
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            TextAction("Phóng to", Glyph.External) { fullScreen = true }
        }
        if (photos.size > 1) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(
                    onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } },
                    enabled = pager.currentPage > 0
                ) { Text("Ảnh trước") }
                TextButton(
                    onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(photos.lastIndex)) } },
                    enabled = pager.currentPage < photos.lastIndex
                ) { Text("Ảnh sau") }
            }
        }
        photos[pager.currentPage.coerceAtMost(photos.lastIndex)].credit.takeIf { it.isNotBlank() }?.let {
            Text("Nguồn ảnh: $it", color = C.Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (fullScreen) {
        val fullPager = rememberPagerState(initialPage = pager.currentPage, pageCount = { photos.size })
        val close = { fullScreen = false; scope.launch { pager.scrollToPage(fullPager.currentPage) }; Unit }
        Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            var zoomed by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(C.Scrim)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${fullPager.currentPage + 1}/${photos.size}", Modifier.weight(1f), color = C.OnPrimary)
                    TextButton(onClick = close, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Đóng ảnh", color = C.OnPrimary)
                    }
                }
                HorizontalPager(
                    state = fullPager,
                    key = { "${photos[it].id}:$it" },
                    userScrollEnabled = !zoomed,
                    modifier = Modifier.weight(1f).testTag("fullscreen-gallery")
                ) { index ->
                    ZoomablePhoto(photos[index], active = index == fullPager.currentPage) {
                        if (index == fullPager.currentPage) zoomed = it
                    }
                }
                Text(
                    text = "Chụm hai ngón để phóng to · Vuốt đổi ảnh khi đã thu nhỏ",
                    color = C.OnPrimary,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ZoomablePhoto(photo: RestaurantImage, active: Boolean, onZoomed: (Boolean) -> Unit) {
    var scale by remember(photo.url) { mutableFloatStateOf(1f) }
    var offset by remember(photo.url) { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(active) {
        if (active) {
            scale = 1f
            offset = Offset.Zero
            onZoomed(false)
        }
    }
    fun resize(value: Float, pan: Offset = Offset.Zero) {
        scale = value.coerceIn(1f, 4f)
        val maxX = size.width * (scale - 1) / 2
        val maxY = size.height * (scale - 1) / 2
        offset = Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
        onZoomed(scale > 1.01f)
    }
    val transform = rememberTransformableState { zoom, pan, _ -> resize(scale * zoom, pan) }
    Box(Modifier.fillMaxSize().clipToBounds().onSizeChanged { size = it }) {
        RemoteFoodPhoto(
            path = photo.url,
            description = photo.altText,
            modifier = Modifier
                .fillMaxSize()
                .transformable(transform, canPan = { scale > 1.01f })
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            contentScale = ContentScale.Fit
        )
        if (active) {
            Text(
                text = "${(scale * 100).toInt()}%",
                color = C.OnPrimary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(C.Scrim.copy(alpha = 0.65f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("photo-scale")
            )
        }
        if (active) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .background(C.Scrim.copy(alpha = .82f), CircleShape)
                    .padding(horizontal = 8.dp)
            ) {
                TextButton({ resize(scale / 1.5f) }, enabled = scale > 1f) { Text("Thu nhỏ", color = C.OnPrimary) }
                TextButton({ resize(1f) }) { Text("Đặt lại", color = C.OnPrimary) }
                TextButton({ resize(scale * 1.5f) }, enabled = scale < 4f, modifier = Modifier.testTag("zoom-in")) {
                    Text("Phóng to", color = C.OnPrimary)
                }
            }
        }
    }
}
