package com.app.foodiego.ui.components.discovery

import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.components.common.UX_TRANSITION_MS
import com.app.foodiego.ui.components.common.UxAnimatedVisibility
import com.app.foodiego.ui.components.common.areUxAnimationsEnabled
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.ui.components.common.popPress
import com.app.foodiego.ui.components.common.rememberFoodieHaptic
import com.app.foodiego.ui.components.mascot.mascotDrawableFor
import com.app.foodiego.ui.components.mascot.moodColors

import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import com.app.foodiego.domain.DiscoveryMood

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke

/** Five Bếp Pin faces side by side. Tapping one lifts it and paints its tile. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodPanel(selected: DiscoveryMood?, onSelect: (DiscoveryMood?) -> Unit, onRecommendations: () -> Unit) {
    var lastSelected by remember { mutableStateOf(selected) }
    if (selected != null) lastSelected = selected
    // Five tiles only while the longest label still fits its tile
    val metrics = rememberAdaptiveMetrics()
    val tileWidth = (minOf(metrics.widthDp.dp, metrics.maxContentWidth) - metrics.horizontalPadding * 2 - 32.dp) / 5
    val perRow = if (tileWidth >= 54.dp * LocalDensity.current.fontScale) 5 else 3

    // The answer strip opens under the tiles, often below the fold: follow it while it unfolds
    val view = remember { BringIntoViewRequester() }
    var panelHeight by remember { mutableIntStateOf(0) }
    val arrivedWith = remember { selected }
    var chosenHere by remember { mutableStateOf(false) }
    LaunchedEffect(selected, panelHeight) {
        if (selected != arrivedWith) chosenHere = true
        // Scrolling back to an older choice must not pull the page
        if (chosenHere && selected != null && panelHeight > 0) view.bringIntoView()
    }

    Column(
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(view).onSizeChanged { panelHeight = it.height },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Hôm nay bạn thấy sao?", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = C.Ink)
            if (selected != null) TextAction("Bỏ chọn", null) { onSelect(null) }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = perRow
        ) {
            DiscoveryMood.entries.forEach { mood ->
                MoodTile(mood, mood == selected, Modifier.weight(1f)) { onSelect(if (mood == selected) null else mood) }
            }
        }
        UxAnimatedVisibility(visible = selected != null) {
            val activeMood = selected ?: lastSelected
            if (activeMood != null) {
                val (moodBg, moodInk) = moodColors(activeMood)
                Surface(
                    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    shape = RoundedCornerShape(FoodieRadii.control),
                    color = moodBg,
                    border = popBorder(FoodieStroke.chip)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Đã chọn: ${activeMood.label}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            color = moodInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextAction("Xem gợi ý", onClick = onRecommendations)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodTile(mood: DiscoveryMood, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val animate = areUxAnimationsEnabled()
    val haptic = rememberFoodieHaptic()
    val interactionSource = remember(mood) { MutableInteractionSource() }
    val shape = RoundedCornerShape(FoodieRadii.control)
    val container by animateColorAsState(
        targetValue = if (active) C.PaintYellow else C.Surface,
        animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
        label = "moodTile"
    )
    val hop by animateFloatAsState(
        targetValue = if (active) 1.14f else 1f,
        animationSpec = if (animate) spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow) else tween(0),
        label = "moodHop"
    )
    Surface(
        modifier = modifier
            .popPress(interactionSource, shape, FoodieStroke.dropSmall)
            .clip(shape)
            .selectable(
                selected = active,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = { haptic.tick(); onClick() }
            ),
        shape = shape,
        color = container,
        contentColor = if (active) C.PaintInk else C.Ink,
        border = popBorder()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Image(
                painter = painterResource(mascotDrawableFor(mood)),
                contentDescription = null,
                modifier = Modifier.size(44.dp).graphicsLayer {
                    scaleX = hop
                    scaleY = hop
                }
            )
            Text(
                text = mood.label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
