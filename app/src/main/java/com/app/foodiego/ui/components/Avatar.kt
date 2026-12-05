package com.app.foodiego.ui.components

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
            .background(C.AccentSoft, CircleShape)
            .border(1.dp, C.Accent.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (name.isNullOrBlank()) FgIcon(Glyph.User, color = C.Accent)
        else Text(name.first().uppercase(), color = C.OnAccentSoft, style = MaterialTheme.typography.titleSmall)
    }
}
