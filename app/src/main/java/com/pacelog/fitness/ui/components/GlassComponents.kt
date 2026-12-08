package com.pacelog.fitness.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.domain.CalorieRange
import com.pacelog.fitness.ui.theme.LocalGlassPalette

/**
 * Ultra-lightweight Liquid Glass card designed for 1GB RAM / 1500mAh devices.
 * Achieves specular frosted depth using cached multi-stop gradients, inner refractive
 * top-edge sheen, and beveled gradient borders with ZERO GPU RenderEffect blur so scrolling stays 60fps.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    accentBorder: Color? = null,
    tintedFill: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bgBrush = remember(glass, tintedFill) {
        if (tintedFill != null) {
            Brush.verticalGradient(
                colors = listOf(tintedFill.copy(alpha = 0.96f), tintedFill.copy(alpha = 0.84f))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(glass.glassFillTop, glass.glassFillBottom)
            )
        }
    }
    val borderBrush = remember(glass, accentBorder) {
        if (accentBorder != null) {
            Brush.linearGradient(
                colors = listOf(accentBorder.copy(alpha = 0.85f), glass.glassBorderEnd)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(glass.glassBorderStart, glass.glassBorderEnd)
            )
        }
    }
    val sheenBrush = remember(glass) {
        Brush.verticalGradient(
            colors = listOf(glass.liquidHighlight, Color.Transparent)
        )
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush, shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickableModifier)
    ) {
        // Subtle refractive top-edge liquid sheen band
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .background(sheenBrush)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun GlassHeroCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val heroBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(glass.heroGradStart, glass.heroGradEnd)
        )
    }
    val rimBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0x88FFFFFF), Color(0x20FFFFFF))
        )
    }
    val sheenBrush = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0x36FFFFFF), Color.Transparent)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(heroBrush, shape)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(sheenBrush)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun GlassStatTile(
    label: String,
    value: String,
    subtitle: String? = null,
    bg: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = bg,
        modifier = modifier.border(
            width = 1.dp,
            color = accent.copy(alpha = 0.28f),
            shape = shape
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CalorieRangeRow(
    title: String,
    range: CalorieRange,
    subtitle: String? = null,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = bg,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.28f), shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${range.minKcal} – ${range.maxKcal} kcal",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "min – max",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = glass.accentColor,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = androidx.compose.ui.unit.TextUnit(0.9f, androidx.compose.ui.unit.TextUnitType.Sp)
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
