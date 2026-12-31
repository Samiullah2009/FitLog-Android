package com.pacelog.fitness.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.valentinilk.shimmer.shimmer
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * StridePulse v6.00 Chronograph Splash (~780ms single-shot reveal).
 * Integrates Core Splashscreen handoff and a refined shimmer sweep over the wordmark
 * with zero lingering idle animations.
 */
@Composable
fun StartupSplashScreen(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.88f) }
    val contentAlpha = remember { Animatable(0f) }
    val sweepProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { contentAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
        launch { logoScale.animateTo(1f, tween(440, easing = FastOutSlowInEasing)) }
        sweepProgress.animateTo(1f, tween(740, easing = FastOutSlowInEasing))
        onFinished()
    }

    val backdropGlow = Brush.radialGradient(
        colors = listOf(Color(0x3D10B981), Color(0x1E38BDF8), Color(0xFF060C14)),
        radius = 900f
    )
    val glassBoxBrush = Brush.linearGradient(
        colors = listOf(Color(0xF01B2E45), Color(0xDE0B1424))
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(Color(0xAAFFFFFF), Color(0x442EE5A8), Color(0x3838BDF8))
    )
    val pulseBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF10B981), Color(0xFF38BDF8), Color(0xFFFBBF24))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060C14)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = backdropGlow)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(32.dp)
                .graphicsLayer {
                    alpha = contentAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                }
        ) {
            Box(
                modifier = Modifier.size(148.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f
                    val tickOuter = radius - 3f
                    for (i in 0 until 12) {
                        val angleRad = ((i * 30f) - 90f) * (PI / 180.0)
                        val major = i % 3 == 0
                        val tickInner = if (major) tickOuter - 14f else tickOuter - 8f
                        drawLine(
                            color = if (major) Color(0xCC38BDF8) else Color(0x4894A3B8),
                            start = Offset(
                                center.x + (cos(angleRad) * tickInner).toFloat(),
                                center.y + (sin(angleRad) * tickInner).toFloat()
                            ),
                            end = Offset(
                                center.x + (cos(angleRad) * tickOuter).toFloat(),
                                center.y + (sin(angleRad) * tickOuter).toFloat()
                            ),
                            strokeWidth = if (major) 4f else 2f,
                            cap = StrokeCap.Round
                        )
                    }

                    val arcRadius = radius - 20f
                    drawCircle(
                        color = Color(0x22FFFFFF),
                        radius = arcRadius,
                        center = center,
                        style = Stroke(width = 3.5f)
                    )
                    drawArc(
                        brush = pulseBrush,
                        startAngle = -90f,
                        sweepAngle = 360f * sweepProgress.value,
                        useCenter = false,
                        topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                        size = Size(arcRadius * 2f, arcRadius * 2f),
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(glassBoxBrush, RoundedCornerShape(26.dp))
                        .border(1.3.dp, rimBrush, RoundedCornerShape(26.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val pulsePath = remember { Path() }
                    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        val w = size.width
                        val h = size.height
                        pulsePath.reset()
                        pulsePath.moveTo(w * 0.12f, h * 0.55f)
                        pulsePath.lineTo(w * 0.30f, h * 0.55f)
                        pulsePath.lineTo(w * 0.43f, h * 0.24f)
                        pulsePath.lineTo(w * 0.57f, h * 0.76f)
                        pulsePath.lineTo(w * 0.72f, h * 0.36f)
                        pulsePath.lineTo(w * 0.88f, h * 0.49f)
                        drawPath(
                            path = pulsePath,
                            brush = pulseBrush,
                            style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawCircle(
                            color = Color(0xFFFBBF24),
                            radius = 5.5f,
                            center = Offset(w * 0.84f, h * 0.22f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "StridePulse",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.shimmer()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Cloud Sync · Precision Timing · Offline JSON",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF9FB0C6),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            LinearProgressIndicator(
                progress = { sweepProgress.value },
                color = Color(0xFF10B981),
                trackColor = Color(0x28FFFFFF),
                modifier = Modifier
                    .size(width = 180.dp, height = 4.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}
