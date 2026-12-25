package com.app.foodiego.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C

@Composable
fun Avatar(name: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(48.dp)
            .background(C.PaintYellow, CircleShape)
            .border(popBorder(), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (name.isNullOrBlank()) FgIcon(Glyph.User, color = C.PaintInk)
        else Text(name.first().uppercase(), color = C.PaintInk, style = MaterialTheme.typography.titleMedium)
    }
}
