package com.contagious.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.contagious.app.ui.theme.ContagiousColors

/**
 * Renders a person silhouette filled with the author's country flag stripes
 * and outlined with [Icons.Outlined.Person] so flag bands remain legible on both
 * dark and light surfaces.
 */
@Composable
fun FlagPersonIcon(
    countryCode: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    fallbackTint: Color = ContagiousColors.Sky,
    borderColor: Color = if (ContagiousColors.IsDark) {
        Color.White.copy(alpha = 0.5f)
    } else {
        ContagiousColors.TextPrimary.copy(alpha = 0.42f)
    }
) {
    val flagBrush = remember(countryCode) {
        CountryFlagColors.paletteFor(countryCode)?.toBrush()
    }
    if (flagBrush != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.size(size)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = countryCode,
                tint = Color.White,
                modifier = Modifier
                    .size(size)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(brush = flagBrush, blendMode = BlendMode.SrcIn)
                    }
            )
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = borderColor,
                modifier = Modifier.size(size)
            )
        }
    } else {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = fallbackTint,
            modifier = modifier.size(size - 1.dp)
        )
    }
}
