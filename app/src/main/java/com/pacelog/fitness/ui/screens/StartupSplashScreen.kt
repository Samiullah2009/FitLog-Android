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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Luminous Liquid-Glass Startup Screen.
 * Single-shot hardware-accelerated reveal (~740ms) with zero infinite animations so
 * 1GB RAM / 1500mAh devices render smoothly and settle straight to zero idle CPU.
 */
@Composable
fun StartupSplashScreen(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.84f) }
    val contentAlpha = remember { Animatable(0f) }
    val sweepProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { contentAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
        launch { logoScale.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        sweepProgress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
        onFinished()
    }

    val prismGlow = Brush.radialGradient(
        colors = listOf(Color(0x4010B981), Color(0x1E38BDF8), Color(0xFF060C14)),
        radius = 900f
    )
    val glassBoxBrush = Brush.linearGradient(
        colors = listOf(Color(0xEE1A2B42), Color(0xD60C1626))
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(Color(0x88FFFFFF), Color(0x302EE5A8))
    )
    val pulseBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF2EE5A8), Color(0xFF38BDF8), Color(0xFFFBBF24))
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
                    colors = listOf(Color(0x2838BDF8), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.22f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.22f),
                radius = size.width * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x22A78BFA), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.82f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.82f),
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
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(glassBoxBrush, RoundedCornerShape(30.dp))
                    .border(1.2.dp, rimBrush, RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center
            ) {
                val reusablePath = remember { Path() }
                Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    val w = size.width
                    val h = size.height

                    // Outer sweeping chronograph ring
                    drawArc(
                        color = Color(0x22FFFFFF),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = pulseBrush,
                        startAngle = -90f,
                        sweepAngle = 360f * sweepProgress.value,
                        useCenter = false,
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )

                    // Pulse wave crest inside prism
                    reusablePath.reset()
                    reusablePath.moveTo(w * 0.14f, h * 0.56f)
                    reusablePath.lineTo(w * 0.32f, h * 0.56f)
                    reusablePath.lineTo(w * 0.44f, h * 0.28f)
                    reusablePath.lineTo(w * 0.57f, h * 0.74f)
                    reusablePath.lineTo(w * 0.72f, h * 0.38f)
                    reusablePath.lineTo(w * 0.86f, h * 0.50f)

                    drawPath(
                        path = reusablePath,
                        brush = pulseBrush,
                        style = Stroke(width = 8.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawCircle(
                        color = Color(0xFFFBBF24),
                        radius = 6.5f,
                        center = Offset(w * 0.82f, h * 0.22f)
                    )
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
                text = "Liquid-Glass Journal · Chronograph · 8 Athlete Tools",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFA7F3D0)
            )

            Spacer(modifier = Modifier.height(26.dp))

            LinearProgressIndicator(
                progress = { sweepProgress.value },
                color = Color(0xFF2EE5A8),
                trackColor = Color(0x28FFFFFF),
                modifier = Modifier
                    .size(width = 176.dp, height = 5.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}
