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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Prismatic Kinetic Chronograph Splash (~820ms single-shot reveal).
 * Renders a 24-tick chronograph bezel ring, counter-sweeping luminous arcs, and beveled liquid-glass crest
 * with zero infinite idle animations so 1GB RAM / 1500mAh devices settle cleanly to 0% idle CPU.
 */
@Composable
fun StartupSplashScreen(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.84f) }
    val contentAlpha = remember { Animatable(0f) }
    val sweepProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { contentAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
        launch { logoScale.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
        sweepProgress.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        onFinished()
    }

    val prismGlow = Brush.radialGradient(
        colors = listOf(Color(0x4610B981), Color(0x2438BDF8), Color(0xFF060C14)),
        radius = 960f
    )
    val glassBoxBrush = Brush.linearGradient(
        colors = listOf(Color(0xF01C2F47), Color(0xDE0B1525))
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(Color(0xAAFFFFFF), Color(0x442EE5A8), Color(0x3838BDF8))
    )
    val pulseBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF2EE5A8), Color(0xFF38BDF8), Color(0xFFFBBF24))
    )
    val secondaryArcBrush = Brush.linearGradient(
        colors = listOf(Color(0xCC38BDF8), Color(0x44A78BFA))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060C14)),
        contentAlignment = Alignment.Center
    ) {
        // Atmospheric Liquid Mesh Canvas (single static pass)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = prismGlow)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2E38BDF8), Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.20f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.86f, size.height * 0.20f),
                radius = size.width * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x28A78BFA), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.84f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.14f, size.height * 0.84f),
                radius = size.width * 0.6f
            )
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
                modifier = Modifier.size(154.dp),
                contentAlignment = Alignment.Center
            ) {
                // Outer 24-tick chronograph bezel & dual sweeping arcs
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f
                    val tickOuter = radius - 3f
                    for (i in 0 until 24) {
                        val angleRad = ((i * 15f) - 90f) * (PI / 180.0)
                        val major = i % 6 == 0
                        val tickInner = if (major) tickOuter - 14f else tickOuter - 8f
                        drawLine(
                            color = if (major) Color(0xAA38BDF8) else Color(0x4694A3B8),
                            start = Offset(
                                center.x + (cos(angleRad) * tickInner).toFloat(),
                                center.y + (sin(angleRad) * tickInner).toFloat()
                            ),
                            end = Offset(
                                center.x + (cos(angleRad) * tickOuter).toFloat(),
                                center.y + (sin(angleRad) * tickOuter).toFloat()
                            ),
                            strokeWidth = if (major) 3.4f else 1.8f,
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
                    // Primary sweeping arc
                    drawArc(
                        brush = pulseBrush,
                        startAngle = -90f,
                        sweepAngle = 360f * sweepProgress.value,
                        useCenter = false,
                        topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                        size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                    // Secondary counter-arc trail
                    drawArc(
                        brush = secondaryArcBrush,
                        startAngle = 90f - (140f * sweepProgress.value),
                        sweepAngle = 110f * sweepProgress.value,
                        useCenter = false,
                        topLeft = Offset(center.x - (arcRadius - 8f), center.y - (arcRadius - 8f)),
                        size = androidx.compose.ui.geometry.Size((arcRadius - 8f) * 2f, (arcRadius - 8f) * 2f),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                    )
                }

                // Beveled Frosted Glass Emblem
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(glassBoxBrush, RoundedCornerShape(26.dp))
                        .border(1.3.dp, rimBrush, RoundedCornerShape(26.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val reusablePath = remember { Path() }
                    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        val w = size.width
                        val h = size.height
                        reusablePath.reset()
                        reusablePath.moveTo(w * 0.12f, h * 0.56f)
                        reusablePath.lineTo(w * 0.30f, h * 0.56f)
                        reusablePath.lineTo(w * 0.43f, h * 0.24f)
                        reusablePath.lineTo(w * 0.57f, h * 0.76f)
                        reusablePath.lineTo(w * 0.72f, h * 0.36f)
                        reusablePath.lineTo(w * 0.88f, h * 0.49f)

                        drawPath(
                            path = reusablePath,
                            brush = pulseBrush,
                            style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawCircle(
                            color = Color(0xFFFBBF24),
                            radius = 6f,
                            center = Offset(w * 0.84f, h * 0.21f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "StridePulse",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Precision Chronograph · 10 Athlete Tools · Zero Idle Drain",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFA7F3D0),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(26.dp))

            LinearProgressIndicator(
                progress = { sweepProgress.value },
                color = Color(0xFF2EE5A8),
                trackColor = Color(0x28FFFFFF),
                modifier = Modifier
                    .size(width = 186.dp, height = 5.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}
