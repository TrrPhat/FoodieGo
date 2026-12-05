package com.app.foodiego.ui.components

import com.app.foodiego.domain.DiscoveryMood

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodPanel(selected: DiscoveryMood?, onSelect: (DiscoveryMood?) -> Unit, onRecommendations: () -> Unit) {
    val animate = areUxAnimationsEnabled()
    val haptic = rememberFoodieHaptic()
    var lastSelected by remember { mutableStateOf(selected) }
    if (selected != null) lastSelected = selected

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Hôm nay bạn thấy sao?", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = C.Ink)
            if (selected != null) TextAction("Bỏ chọn", null) { onSelect(null) }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiscoveryMood.entries.forEach { mood ->
                val active = mood == selected
                val (pastelBg, accentColor) = moodColors(mood)
                val interactionSource = remember(mood) { MutableInteractionSource() }
                val bgColor by animateColorAsState(
                    targetValue = if (active) pastelBg else C.Surface,
                    animationSpec = if (animate) tween(UX_TRANSITION_MS) else tween(0),
                    label = "moodPillBg"
                )
                Surface(
                    modifier = Modifier
                        .uxInteractiveFeedback(interactionSource, CircleShape, pressedScale = 0.96f)
                        .toggleable(
                            value = active,
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            role = Role.Checkbox,
                            onValueChange = {
                                haptic.tick()
                                onSelect(if (active) null else mood)
                            }
                        )
                        .heightIn(min = 44.dp),
                    shape = CircleShape,
                    color = bgColor,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.dp, if (active) accentColor else C.Border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Image(
                            painter = painterResource(mascotDrawableFor(mood)),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp).clip(CircleShape)
                        )
                        Text(
                            text = mood.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) accentColor else C.Ink,
                            maxLines = 1
                        )
                        if (active) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(accentColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                FgIcon(Glyph.Check, Modifier.size(10.dp), Color.White)
                            }
                        }
                    }
                }
            }
        }
        UxAnimatedVisibility(visible = selected != null) {
            val activeMood = selected ?: lastSelected
            if (activeMood != null) {
                val (pastelBg, accentColor) = moodColors(activeMood)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pastelBg, RoundedCornerShape(14.dp))
                        .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Đã chọn: ${activeMood.label}",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                    TextAction("Xem gợi ý", onClick = onRecommendations)
                }
            }
        }
    }
}
