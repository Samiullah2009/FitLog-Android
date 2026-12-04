package com.pacelog.fitness.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.ui.theme.FitColors

@Immutable
data class TrendPoint(val label: String, val value: Float, val recorded: Boolean)

@Composable
fun SimpleTrendCanvas(
    title: String,
    unit: String,
    points: List<TrendPoint>,
    decimals: Int = 0,
    accentColor: Color = FitColors.EmeraldHero
) {
    val outline = MaterialTheme.colorScheme.outline
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val maxVal = remember(points) { (points.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f) }
    val latest = remember(points) { points.lastOrNull { it.recorded } }
    val hasValues = remember(points) { points.any { it.recorded && it.value > 0f } }
    val reusablePath = remember { Path() }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, outline),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    if (latest != null) "Latest: %.${decimals}f %s".format(latest.value, unit) else "0 $unit",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!hasValues) {
                Text(
                    "No recorded values in this period",
                    style = MaterialTheme.typography.bodySmall,
                    color = secondary
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                ) {
                    val pad = 12f
                    val usableW = size.width - pad * 2
                    val usableH = size.height - pad * 2
                    drawLine(
                        color = outline,
                        start = Offset(pad, size.height - pad),
                        end = Offset(size.width - pad, size.height - pad),
                        strokeWidth = 2f
                    )

                    reusablePath.reset()
                    points.forEachIndexed { idx, p ->
                        val x = if (points.size <= 1) size.width / 2 else pad + (idx.toFloat() / (points.size - 1)) * usableW
                        val y = size.height - pad - (p.value / maxVal) * usableH
                        if (idx == 0) reusablePath.moveTo(x, y) else reusablePath.lineTo(x, y)
                        if (p.recorded) {
                            drawCircle(color = accentColor, radius = 5.5f, center = Offset(x, y))
                        }
                    }
                    if (points.size > 1) {
                        drawPath(
                            path = reusablePath,
                            color = accentColor,
                            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(points.firstOrNull()?.label.orEmpty(), style = MaterialTheme.typography.labelSmall, color = secondary)
                    Text("Peak: %.${decimals}f %s".format(maxVal, unit), style = MaterialTheme.typography.labelSmall, color = secondary)
                    Text(points.lastOrNull()?.label.orEmpty(), style = MaterialTheme.typography.labelSmall, color = secondary)
                }
            }
        }
    }
}
