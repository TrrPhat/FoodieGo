package com.app.foodiego.ui.components.common

import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.components.mascot.SunburstPlate
import com.app.foodiego.ui.components.mascot.foodStickerDrawableFor
import com.app.foodiego.ui.components.restaurant.SignTag

import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.PaddingValues
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.model.Restaurant

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieSpacing
import com.app.foodiego.ui.theme.FoodieStroke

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
    Price("M3 12V3h9l9 9-9 9-9-9Z M7.6 7.6h.01"),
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
    Moon("M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5Z"),
    Sun("M12 16a4 4 0 1 0 0-8a4 4 0 0 0 0 8Z M12 2v2 M12 20v2 M4.9 4.9l1.4 1.4 M17.7 17.7l1.4 1.4 M2 12h2 M20 12h2 M6.3 17.7l-1.4 1.4 M19.1 4.9l-1.4 1.4");

    val vector: ImageVector by lazy {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f,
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
    val animate = areUxAnimationsEnabled()
    val plateShape = RoundedCornerShape(FoodieRadii.compact)
    val plate by animateColorAsState(
        targetValue = if (selected) C.PaintYellow else if (soft) C.Surface else Color.Transparent,
        animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
        label = "roundActionPlate"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && animate) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "roundActionIconScale"
    )
    // 48dp touch area around a 40dp painted plate
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(plate, plateShape)
                .then(if (selected || soft) Modifier.border(popBorder(FoodieStroke.chip), plateShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            FgIcon(
                glyph = glyph,
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
                color = if (selected) C.PaintInk else C.Ink,
                description = label
            )
        }
    }
}

@Composable
fun Eyebrow(text: String, color: Color = C.Muted) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = C.Ink, modifier = Modifier.weight(1f))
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
            .uxInteractiveFeedback(interactionSource, RoundedCornerShape(FoodieRadii.compact), pressedScale = 0.97f)
    ) {
        Text(text, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge, color = C.PrimaryStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (glyph != null) {
            Spacer(Modifier.width(4.dp))
            FgIcon(glyph, Modifier.size(16.dp), C.PrimaryStrong)
        }
    }
}

/** Signboard button: brown brush line, hard drop, sinks when pressed. */
@Composable
fun PopButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glyph: Glyph? = null,
    container: Color = C.PaintYellow,
    content: Color = C.PaintInk,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FoodieRadii.control)
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 52.dp)
            .popPress(interactionSource, shape, FoodieStroke.dropSmall, enabled),
        shape = shape,
        border = popBorder(color = if (enabled) C.Outline else C.Border),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = C.SurfaceVariant,
            disabledContentColor = C.Muted
        ),
        elevation = null,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (glyph != null) {
            FgIcon(glyph, Modifier.size(18.dp), LocalContentColor.current)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, glyph: Glyph? = null, onClick: () -> Unit) {
    PopButton(text, modifier, enabled, glyph, container = C.PaintChili, content = C.OnPaintChili, onClick = onClick)
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, glyph: Glyph? = null, onClick: () -> Unit) {
    PopButton(text, modifier, true, glyph, container = C.Surface, content = C.Ink, onClick = onClick)
}

/** Painted tag used for every filter and single-choice option. */
@Composable
fun PopChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Checkbox,
    label: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = rememberFoodieHaptic()
    val shape = RoundedCornerShape(FoodieRadii.compact)
    val container by animateColorAsState(
        targetValue = if (selected) C.PaintYellow else C.Surface,
        animationSpec = if (areUxAnimationsEnabled()) tween(UX_TRANSITION_MS) else tween(0),
        label = "popChip"
    )
    Surface(
        modifier = modifier
            .uxInteractiveFeedback(interactionSource, shape, pressedScale = 0.95f)
            .clip(shape)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = role,
                onClick = { haptic.tick(); onClick() }
            )
            .heightIn(min = 48.dp),
        shape = shape,
        color = container,
        contentColor = if (selected) C.PaintInk else C.Ink,
        border = popBorder(if (selected) FoodieStroke.card else FoodieStroke.chip)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) { label() }
        }
    }
}

/** Lets a scrolling row run to the screen edge instead of being cut at the page margin. */
fun Modifier.bleedHorizontally(edge: Dp): Modifier = layout { measurable, constraints ->
    val extra = edge.roundToPx()
    val width = constraints.maxWidth + extra * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

@Composable
fun CategoryChips(values: List<String>, selected: String, showStickers: Boolean = false, onSelect: (String) -> Unit) {
    val edge = rememberAdaptiveMetrics().horizontalPadding
    LazyRow(
        modifier = Modifier.bleedHorizontally(edge),
        contentPadding = PaddingValues(horizontal = edge),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(values, key = { it }) { value ->
            PopChip(selected = selected == value, onClick = { onSelect(value) }, role = Role.RadioButton) {
                if (showStickers && value != "Tất cả") {
                    Image(
                        painter = painterResource(foodStickerDrawableFor(null, value)),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(value, maxLines = 1)
            }
        }
    }
}

@Composable
fun SearchInput(query: String?, onQuery: (String) -> Unit, onOpen: () -> Unit, onFilter: () -> Unit, activeFilters: Boolean) {
    val focus = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    val searchInteraction = remember { MutableInteractionSource() }
    val filterInteraction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FoodieRadii.control)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (query == null) Modifier.popPress(searchInteraction, shape, FoodieStroke.dropSmall)
                    else Modifier.popShadow(shape, FoodieStroke.dropSmall)
                ),
            shape = shape,
            color = C.Surface,
            border = popBorder(color = if (isFocused) C.Primary else C.Outline)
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
                    .heightIn(min = 52.dp)
                    .padding(start = 14.dp, end = if (query.isNullOrEmpty()) 14.dp else 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FgIcon(Glyph.Search, color = if (isFocused) C.Primary else C.Ink)
                if (query == null) {
                    Text(
                        "Tìm quán hoặc món bạn thích",
                        style = MaterialTheme.typography.bodyMedium,
                        color = C.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                                if (query.isEmpty()) Text("Tên quán hoặc món ăn", color = C.Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                field()
                            }
                        }
                    )
                    if (query.isNotEmpty()) RoundAction(Glyph.Close, "Xóa từ khóa tìm kiếm") { onQuery("") }
                }
            }
        }
        IconButton(
            onClick = onFilter,
            interactionSource = filterInteraction,
            modifier = Modifier
                .size(52.dp)
                .popPress(filterInteraction, shape, FoodieStroke.dropSmall)
                .clip(shape)
                .background(if (activeFilters) C.PaintYellow else C.Surface)
                .border(popBorder(), shape)
                .semantics { stateDescription = if (activeFilters) "Đang bật bộ lọc" else "Mặc định" }
        ) {
            FgIcon(Glyph.Filter, color = if (activeFilters) C.PaintInk else C.Ink, description = "Bộ lọc tìm kiếm")
        }
    }
}

@Composable
fun RestaurantPhoto(restaurant: Restaurant, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(FoodieRadii.hero)
    FoodPhoto(
        restaurant,
        modifier
            .fillMaxWidth()
            .aspectRatio(restaurant.ratio.coerceIn(1.3f, 1.9f))
            .clip(shape)
            .border(popBorder(), shape)
    )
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
            .background(containerColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        color = contentColor,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}


/** Square paint tile that carries an icon in rows and cards. */
@Composable
fun PaintTile(glyph: Glyph, paint: Color, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val shape = RoundedCornerShape(FoodieRadii.compact)
    Box(
        modifier = modifier
            .size(size)
            .background(paint, shape)
            .border(popBorder(FoodieStroke.chip), shape),
        contentAlignment = Alignment.Center
    ) { FgIcon(glyph, Modifier.size(size * 0.48f), if (paint == C.PaintChili) C.OnPaintChili else C.PaintInk) }
}

@Composable
fun EditorialCard(title: String, description: String, glyph: Glyph = Glyph.Bowl, action: String? = null, onAction: () -> Unit = {}) {
    PopCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(FoodieSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(FoodieSpacing.sm)
        ) {
            PaintTile(glyph, C.PaintPink)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = C.Ink)
                Spacer(Modifier.height(4.dp))
                Text(description, style = MaterialTheme.typography.bodyMedium, color = C.InkSecondary)
                if (action != null) TextAction(action, Glyph.Arrow, onAction)
            }
        }
    }
}

@Composable
fun EmptyState(title: String, description: String, action: String, glyph: Glyph = Glyph.Search, onAction: () -> Unit) {
    PopCard(Modifier.fillMaxWidth().padding(vertical = 8.dp), shape = RoundedCornerShape(FoodieRadii.hero)) {
        Column(
            modifier = Modifier.padding(horizontal = FoodieSpacing.lg, vertical = FoodieSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                SunburstPlate(size = 128.dp) { ChefPinMascot(size = 92.dp, description = "Bếp Pin") }
                PaintTile(glyph, C.PaintSky, Modifier.align(Alignment.BottomEnd), size = 40.dp)
            }
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, color = C.Ink)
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
    focusedContainerColor = C.Surface,
    unfocusedContainerColor = C.Surface,
    disabledContainerColor = C.SurfaceVariant,
    errorContainerColor = C.ErrorSoft,
    focusedBorderColor = C.Primary,
    unfocusedBorderColor = C.Outline,
    disabledBorderColor = C.Border,
    errorBorderColor = C.Error,
    disabledTextColor = C.InkSecondary,
    focusedLabelColor = C.Primary,
    unfocusedLabelColor = C.Muted,
    disabledLabelColor = C.Muted
)

@Composable
fun MenuRow(title: String, help: String, glyph: Glyph, paint: Color = C.PaintYellow, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .uxInteractiveFeedback(interactionSource, RoundedCornerShape(FoodieRadii.control), pressedScale = 0.99f)
            .clip(RoundedCornerShape(FoodieRadii.control))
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
        PaintTile(glyph, paint, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = C.Ink)
            Text(help, style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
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
    val borderColor = if (isError) C.Error else C.Secondary
    val contentColor = if (isError) C.OnErrorSoft else C.OnSuccessSoft
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(FoodieRadii.compact))
            .border(FoodieStroke.chip, borderColor, RoundedCornerShape(FoodieRadii.compact))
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
            TextButton(onClick = { runCatching { uriHandler.openUri("https://www.openstreetmap.org/copyright") } }) { Text("Nguồn và giấy phép") }
        }
    }
}

/** Quiet outlined action for secondary jobs inside a card. */
@Composable
fun SmallAction(
    text: String,
    glyph: Glyph? = null,
    modifier: Modifier = Modifier,
    container: Color = C.Surface,
    content: Color = C.Ink,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(FoodieRadii.compact)
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.uxInteractiveFeedback(interactionSource, shape, pressedScale = 0.95f),
        shape = shape,
        color = container,
        contentColor = content,
        border = popBorder(FoodieStroke.chip)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            if (glyph != null) FgIcon(glyph, Modifier.size(16.dp), content)
            Text(text, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

/** One tap target for a checkbox or switch and its sentence, so screen readers announce both together. */
@Composable
fun ToggleLine(
    text: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    asSwitch: Boolean = false,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(FoodieRadii.compact))
            .toggleable(checked, enabled = enabled, role = if (asSwitch) Role.Switch else Role.Checkbox, onValueChange = onChange)
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (asSwitch) Switch(checked, onCheckedChange = null, enabled = enabled) else Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = C.Ink)
    }
}

/** Material dialog in the painted-block frame. */
@Composable
fun PopDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(FoodieRadii.hero)
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.border(popBorder(), shape),
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        shape = shape,
        containerColor = C.Surface,
        titleContentColor = C.Ink,
        textContentColor = C.InkSecondary,
        tonalElevation = 0.dp
    )
}

/** Marks a dish picture that stands in for a missing photo of the place. */
@Composable
fun IllustrationTag(modifier: Modifier = Modifier) {
    SignTag(modifier, C.PaintCream) { Text("Hình minh họa", style = MaterialTheme.typography.labelSmall, color = C.PaintInk) }
}
