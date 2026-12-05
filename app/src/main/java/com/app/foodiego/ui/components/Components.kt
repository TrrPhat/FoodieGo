package com.app.foodiego.ui.components

import com.app.foodiego.model.Restaurant

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C

// Original OpenDesign outline geometry, kept as vectors at every screen density.
enum class Glyph(val path: String) {
    Search("M17.6 10.8a6.8 6.8 0 1 1-13.6 0a6.8 6.8 0 1 1 13.6 0 M16 16l4.5 4.5"),
    Pin("M19 10c0 5-7 11-7 11S5 15 5 10a7 7 0 1 1 14 0Z M14.4 10a2.4 2.4 0 1 1-4.8 0a2.4 2.4 0 1 1 4.8 0"),
    Down("M7 10l5 5l5-5"), Right("M9 5l7 7l-7 7"), Left("M15 5l-7 7l7 7"),
    Arrow("M4 12h15 M13 6l6 6l-6 6"),
    Filter("M4 7h9 M17 7h3 M4 17h3 M11 17h9 M17 7a2 2 0 1 1-4 0a2 2 0 1 1 4 0 M11 17a2 2 0 1 1-4 0a2 2 0 1 1 4 0"),
    Bookmark("M6 4h12v17l-6-4l-6 4V4Z"),
    Compass("M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0 M16 8l-2.5 5.5L8 16l2.5-5.5L16 8Z"),
    Map("M3 5l6-2l6 2l6-2v16l-6 2l-6-2l-6 2V5Z M9 3v16 M15 5v16"),
    User("M16 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0 M4 21v-2a8 8 0 0 1 16 0v2"),
    Star("M12 3l2.8 5.7l6.2.9l-4.5 4.4l1.1 6.2l-5.6-3l-5.6 3l1.1-6.2L3 9.6l6.2-.9L12 3Z"),
    Close("M6 6l12 12 M6 18L18 6"), Check("M5 12l4 4L19 6"),
    Clock("M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0 M12 7v5l3 2"),
    Bowl("M3 12h18a9 9 0 0 1-18 0Z M7 21h10 M9 8c-3-2 3-3 0-5 M15 8c-3-2 3-3 0-5"),
    Message("M21 11a8 8 0 0 1-8 8H7l-5 3l2-6a8 8 0 0 1-1-5a9 9 0 0 1 18 0Z"),
    Settings("M6 3v7 M6 14v7 M12 3v13 M12 20v1 M18 3v3 M18 10v11 M8 12a2 2 0 1 1-4 0a2 2 0 1 1 4 0 M14 18a2 2 0 1 1-4 0a2 2 0 1 1 4 0 M20 8a2 2 0 1 1-4 0a2 2 0 1 1 4 0"),
    Shield("M12 3l8 3v6c0 5-8 9-8 9s-8-4-8-9V6l8-3Z M8 12l3 3l5-6"),
    Logout("M9 4H4v16h5 M14 8l4 4l-4 4 M8 12h13"),
    External("M14 3h7v7 M21 3L11 13 M9 3H4v17h17v-5"),
    Eye("M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12Z M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0"),
    Heart("M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8Z"),
    Smile("M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0 M8 14a4.5 4.5 0 0 0 8 0 M8.5 8.5h.01 M15.5 8.5h.01"),
    Sparkles("M12 3l2.5 6.5L21 12l-6.5 2.5L12 21l-2.5-6.5L3 12l6.5-2.5L12 3Z M20 2v4 M18 4h4"),
    Shuffle("M3 6h3c5 0 7 12 12 12h3 M17 14l4 4l-4 4 M3 18h3c2 0 3.5-2 5-5 M14 9c1.2-2 2.5-3 4-3h3 M17 2l4 4l-4 4"),
    Dice("M7 3h10a4 4 0 0 1 4 4v10a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V7a4 4 0 0 1 4-4Z M7.5 7.5h.01 M16.5 7.5h.01 M12 12h.01 M7.5 16.5h.01 M16.5 16.5h.01"),
    Route("M5 19a2.5 2.5 0 1 0 0-5a2.5 2.5 0 0 0 0 5Z M19 10a2.5 2.5 0 1 0 0-5a2.5 2.5 0 0 0 0 5Z M7.5 16.5h6a3.5 3.5 0 0 0 0-7h-3a3.5 3.5 0 0 1 0-7H16.5"),
    Bell("M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9 M13.73 21a2 2 0 0 1-3.46 0"),
    Share("M18 8a3 3 0 1 0 0-6a3 3 0 0 0 0 6Z M6 15a3 3 0 1 0 0-6a3 3 0 0 0 0 6Z M18 22a3 3 0 1 0 0-6a3 3 0 0 0 0 6Z M8.6 13.5l6.8 3.9 M15.4 6.6l-6.8 3.9"),
    Sun("M12 16a4 4 0 1 0 0-8a4 4 0 0 0 0 8Z M12 2v2 M12 20v2 M4.9 4.9l1.4 1.4 M17.7 17.7l1.4 1.4 M2 12h2 M20 12h2 M6.3 17.7l-1.4 1.4 M19.1 4.9l-1.4 1.4");

    val vector: ImageVector by lazy {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            stroke = SolidColor(Color.Black), strokeLineWidth = 1.65f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
        ).build()
    }
}

@Composable
fun FgIcon(glyph: Glyph, modifier: Modifier = Modifier, color: Color = LocalContentColor.current, description: String? = null) {
    Icon(glyph.vector, description, modifier.size(22.dp), tint = color)
}

@Composable
fun RoundAction(glyph: Glyph, label: String, modifier: Modifier = Modifier, soft: Boolean = false, selected: Boolean = false, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val animate = areUxAnimationsEnabled()
    val tint by animateColorAsState(
        targetValue = if (selected) C.Primary else C.Ink,
        animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
        label = "roundActionTint"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> C.PrimarySoft
            soft -> C.SurfaceVariant
            else -> Color.Transparent
        },
        animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
        label = "roundActionBg"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && animate) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "roundActionIconScale"
    )
    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .size(48.dp)
            .uxInteractiveFeedback(interactionSource, CircleShape, pressedScale = 0.92f)
            .background(bgColor, CircleShape)
    ) {
        FgIcon(
            glyph = glyph,
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
            color = tint,
            description = label
        )
    }
}

@Composable
fun Eyebrow(text: String, color: Color = C.Muted) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = color)
}

@Composable
fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null) TextAction(action, onClick = onAction)
    }
}

@Composable
fun TextAction(text: String, glyph: Glyph? = Glyph.Right, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    TextButton(
        onClick = onClick,
        interactionSource = interactionSource,
        contentPadding = PaddingValues(horizontal = 4.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = C.PrimaryStrong),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .uxInteractiveFeedback(interactionSource, RoundedCornerShape(8.dp), pressedScale = 0.97f)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = C.PrimaryStrong)
        if (glyph != null) {
            Spacer(Modifier.width(4.dp))
            FgIcon(glyph, Modifier.size(16.dp), C.PrimaryStrong)
        }
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 54.dp)
            .uxInteractiveFeedback(interactionSource, CircleShape, pressedScale = 0.98f),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (C.darkThemeActive) C.Primary else C.Ink,
            contentColor = Color.White
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 54.dp)
            .uxInteractiveFeedback(interactionSource, CircleShape, pressedScale = 0.98f),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = C.SurfaceVariant, contentColor = C.Ink),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun CategoryChips(values: List<String>, selected: String, showStickers: Boolean = false, onSelect: (String) -> Unit) {
    val animate = areUxAnimationsEnabled()
    val haptic = rememberFoodieHaptic()
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(values, key = { it }) { value ->
            val active = selected == value
            val interactionSource = remember { MutableInteractionSource() }
            val bgColor by animateColorAsState(
                targetValue = if (active) (if (C.darkThemeActive) C.Primary else C.Ink) else C.Surface,
                animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
                label = "chipBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (active) Color.White else C.Ink,
                animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
                label = "chipText"
            )
            Surface(
                modifier = Modifier
                    .uxInteractiveFeedback(interactionSource, CircleShape, pressedScale = 0.96f)
                    .selectable(
                        selected = active,
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = { haptic.tick(); onSelect(value) },
                        role = Role.RadioButton
                    )
                    .heightIn(min = 48.dp),
                shape = CircleShape,
                color = bgColor,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, if (active) Color.Transparent else C.Border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (showStickers && value != "Tất cả") {
                        Image(
                            painter = painterResource(foodStickerDrawableFor(null, value)),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = value,
                        color = textColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SearchInput(query: String?, onQuery: (String) -> Unit, onOpen: () -> Unit, onFilter: () -> Unit, activeFilters: Boolean) {
    val focus = LocalFocusManager.current
    val animate = areUxAnimationsEnabled()
    var isFocused by remember { mutableStateOf(false) }
    val searchInteraction = remember { MutableInteractionSource() }
    val filterInteraction = remember { MutableInteractionSource() }
    val fieldBorder by animateColorAsState(
        targetValue = if (isFocused) C.Primary else C.Border,
        animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
        label = "searchFieldBorder"
    )
    val filterBg by animateColorAsState(
        targetValue = if (activeFilters) C.Primary else (if (C.darkThemeActive) C.SurfaceVariant else C.Ink),
        animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
        label = "filterBtnBg"
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .then(if (query == null) Modifier.uxInteractiveFeedback(searchInteraction, CircleShape, pressedScale = 0.99f) else Modifier),
            shape = CircleShape,
            color = C.Surface,
            shadowElevation = 0.dp,
            border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, fieldBorder)
        ) {
            Row(
                modifier = Modifier
                    .then(
                        if (query == null) {
                            Modifier.clickable(
                                interactionSource = searchInteraction,
                                indication = LocalIndication.current,
                                role = Role.Button,
                                onClick = onOpen
                            )
                        } else Modifier
                    )
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FgIcon(Glyph.Search, color = if (isFocused) C.Blue else C.Muted)
                if (query == null) {
                    Text("Tìm quán hoặc món bạn thích", style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                } else {
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isFocused = it.isFocused }
                            .semantics { contentDescription = "Tìm quán hoặc món ăn" },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = C.Ink),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                        cursorBrush = SolidColor(C.Primary),
                        decorationBox = { field ->
                            Box {
                                if (query.isEmpty()) Text("Tên quán hoặc món ăn", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                                field()
                            }
                        }
                    )
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(C.SurfaceVariant)
                                .clickable(role = Role.Button, onClickLabel = "Xóa từ khóa") { onQuery("") }
                                .semantics { contentDescription = "Xóa từ khóa tìm kiếm" },
                            contentAlignment = Alignment.Center
                        ) {
                            FgIcon(Glyph.Close, Modifier.size(14.dp), C.Muted)
                        }
                    }
                }
            }
        }
        Box {
            IconButton(
                onClick = onFilter,
                interactionSource = filterInteraction,
                modifier = Modifier
                    .size(54.dp)
                    .uxInteractiveFeedback(filterInteraction, CircleShape, pressedScale = 0.95f)
                    .clip(CircleShape)
                    .background(filterBg)
                    .semantics { stateDescription = if (activeFilters) "Đang bật bộ lọc" else "Mặc định" }
            ) {
                FgIcon(Glyph.Filter, color = Color.White, description = "Bộ lọc tìm kiếm")
            }
            if (activeFilters) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(8.dp)
                        .background(C.Tertiary, CircleShape)
                )
            }
        }
    }
}

@Composable
fun RestaurantPhoto(restaurant: Restaurant, modifier: Modifier = Modifier) {
    FoodPhoto(restaurant, modifier.fillMaxWidth().aspectRatio(restaurant.ratio).clip(RoundedCornerShape(18.dp)))
}

@Composable
fun FeaturedRestaurant(r: Restaurant, saved: Boolean, onOpen: () -> Unit, onSave: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier.uxInteractiveFeedback(interactionSource, RoundedCornerShape(18.dp), pressedScale = 0.99f)
    ) {
        Box {
            RestaurantPhoto(
                restaurant = r,
                modifier = Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onOpen
                )
            )
            Surface(Modifier.padding(14.dp), color = C.Brown.copy(alpha = .9f), shape = CircleShape) {
                Text("HƯƠNG VỊ MIỀN TRUNG", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelSmall, color = C.OnBrown)
            }
            Surface(Modifier.align(Alignment.TopEnd).padding(10.dp), shape = CircleShape, color = C.Surface, shadowElevation = 2.dp) {
                RoundAction(Glyph.Bookmark, if (saved) "Bỏ lưu ${r.name}" else "Lưu ${r.name}", selected = saved, onClick = onSave)
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open-restaurant-${r.id}")
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onOpen
                )
        ) {
            Text(r.name, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text("${r.category} · ${r.district}", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            r.tags.forEach { Tag(it) }
            Spacer(Modifier.weight(1f))
            Text(r.price, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

@Composable
fun Tag(
    text: String,
    containerColor: Color = C.SurfaceVariant,
    contentColor: Color = C.InkSecondary
) {
    Text(
        text = text,
        modifier = Modifier
            .background(containerColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        color = contentColor,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium
    )
}

@Composable
fun RestaurantRow(r: Restaurant, saved: Boolean, onOpen: () -> Unit, onSave: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .uxInteractiveFeedback(interactionSource, RoundedCornerShape(14.dp), pressedScale = 0.99f)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        FoodPhoto(
            restaurant = r,
            modifier = Modifier
                .width(108.dp)
                .aspectRatio(r.ratio)
                .clip(RoundedCornerShape(12.dp))
                .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onOpen)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .testTag("open-restaurant-${r.id}")
                .clickable(interactionSource = interactionSource, indication = null, onClick = onOpen)
        ) {
            Text(r.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(5.dp))
            Text("${r.category} · ${r.district}", style = MaterialTheme.typography.bodySmall, color = C.Muted)
            Spacer(Modifier.height(8.dp))
            Text(r.price, style = MaterialTheme.typography.labelMedium)
        }
        RoundAction(Glyph.Bookmark, if (saved) "Bỏ lưu ${r.name}" else "Lưu ${r.name}", selected = saved, onClick = onSave)
    }
}

@Composable
fun EditorialCard(title: String, description: String, glyph: Glyph = Glyph.Bowl, action: String? = null, onAction: () -> Unit = {}) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = C.Surface,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, C.Border)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(C.PrimarySoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                FgIcon(glyph, Modifier.size(20.dp), color = C.Primary)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = C.Ink)
                Spacer(Modifier.height(4.dp))
                Text(description, style = MaterialTheme.typography.bodyMedium, color = C.InkSecondary)
                if (action != null) TextAction(action, Glyph.Arrow, onAction)
            }
        }
    }
}

@Composable
fun EmptyState(title: String, description: String, action: String, glyph: Glyph = Glyph.Search, onAction: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp, horizontal = 2.dp),
        shape = RoundedCornerShape(24.dp),
        color = C.Surface,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, C.Border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(C.SurfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ChefPinMascot(size = 64.dp, description = title)
            }
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, color = C.Ink)
            Text(
                text = description,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(top = 8.dp, bottom = 20.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = C.InkSecondary,
                textAlign = TextAlign.Center
            )
            PrimaryButton(action, onClick = onAction)
        }
    }
}

@Composable
fun foodieTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = C.Background,
    unfocusedContainerColor = C.Background,
    disabledContainerColor = C.SurfaceVariant,
    errorContainerColor = C.ErrorSoft.copy(alpha = 0.35f),
    focusedBorderColor = C.Blue,
    unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    errorBorderColor = C.Error
)

@Composable
fun MenuRow(title: String, help: String, glyph: Glyph, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .uxInteractiveFeedback(interactionSource, RoundedCornerShape(14.dp), pressedScale = 0.99f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .heightIn(min = 58.dp)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(C.SurfaceVariant, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            FgIcon(glyph, Modifier.size(18.dp), C.Ink)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = C.Ink)
            Text(help, style = MaterialTheme.typography.bodySmall, color = C.Muted, modifier = Modifier.padding(top = 2.dp))
        }
        FgIcon(Glyph.Right, Modifier.size(17.dp), C.Muted)
    }
}

@Composable
fun InlineStatusBanner(
    text: String,
    isError: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isError) C.ErrorSoft else C.SuccessSoft
    val borderColor = if (isError) C.Error.copy(alpha = 0.32f) else C.Secondary.copy(alpha = 0.32f)
    val contentColor = if (isError) C.OnErrorSoft else C.OnSuccessSoft
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(12.dp))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FgIcon(
            glyph = if (isError) Glyph.Shield else Glyph.Check,
            modifier = Modifier.size(18.dp),
            color = contentColor
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SampleNote(openStreetMapIncluded: Boolean = false) {
    HorizontalDivider(color = C.Border)
    Column(Modifier.padding(top = 14.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Giá quán chưa xác minh sẽ không tham gia lọc theo ngân sách.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
        if (openStreetMapIncluded) {
            Text("Danh sách có dữ liệu địa điểm từ OpenStreetMap theo ODbL.", color = C.Muted, style = MaterialTheme.typography.bodySmall)
            val uriHandler = LocalUriHandler.current
            TextButton(onClick = { uriHandler.openUri("https://www.openstreetmap.org/copyright") }) { Text("Nguồn và giấy phép") }
        }
    }
}
