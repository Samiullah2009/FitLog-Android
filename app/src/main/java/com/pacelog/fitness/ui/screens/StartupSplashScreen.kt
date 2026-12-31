package com.pacelog.fitness.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.valentinilk.shimmer.shimmer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * StridePulse v7.00 Bold Icon-Matched Splash (~860ms single-shot reveal).
 * Mirrors /public/icon.svg faithfully on a full-bleed emerald backdrop with
 * animated C-arc sweep, white pulse waveform draw, and golden accent dot pop.
 */
@Composable
fun StartupSplashScreen(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.86f) }
    val contentAlpha = remember { Animatable(0f) }
    val arcProgress = remember { Animatable(0f) }
    val waveProgress = remember { Animatable(0f) }
    val dotScale = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0.06f) }

    LaunchedEffect(Unit) {
        launch { contentAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
        launch { logoScale.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        launch { arcProgress.animateTo(1f, tween(560, easing = FastOutSlowInEasing)) }
        launch {
            delay(90)
            waveProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            delay(360)
            dotScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.52f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        barProgress.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        delay(80)
        onFinished()
    }

    val backgroundBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF10B981), Color(0xFF059669), Color(0xFF065F46)),
        start = Offset.Zero,
        end = Offset(1000f, 1800f)
    )
    val topGlowBrush = Brush.radialGradient(
        colors = listOf(Color(0x6634D399), Color.Transparent),
        radius = 850f
    )
    val iconGradBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF10B981), Color(0xFF059669), Color(0xFF065F46))
    )

    val cArcFullPath = remember { Path() }
    val cArcTrimPath = remember { Path() }
    val waveFullPath = remember { Path() }
    val waveTrimPath = remember { Path() }
    val arcMeasure = remember { PathMeasure() }
    val waveMeasure = remember { PathMeasure() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush),
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial lift + faint concentric chronograph halo rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = topGlowBrush,
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.5f, size.height * 0.28f)
            )
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = 260.dp.toPx(),
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.13f),
                radius = 180.dp.toPx(),
                center = c,
                style = Stroke(width = 1.dp.toPx())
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
            // Exact StridePulse squircle app icon reproduction (512x512 coordinate space)
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(34.dp),
                        ambientColor = Color(0xFF022C22),
                        spotColor = Color(0xFF022C22)
                    )
                    .clip(RoundedCornerShape(34.dp))
                    .border(1.2.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(34.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sx = size.width / 512f
                    val sy = size.height / 512f
                    val s = minOf(sx, sy)

                    // Emerald gradient squircle base
                    drawRoundRect(
                        brush = iconGradBrush,
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(116f * s, 116f * s)
                    )

                    // Soft mint inner halo circle
                    drawCircle(
                        color = Color(0xFF14D89C).copy(alpha = 0.20f),
                        radius = 196f * s,
                        center = Offset(256f * s, 256f * s)
                    )

                    // Mint C-arc matching /public/icon.svg
                    cArcFullPath.reset()
                    cArcFullPath.moveTo(148f * s, 336f * s)
                    cArcFullPath.cubicTo(
                        172f * s, 370f * s,
                        212f * s, 388f * s,
                        256f * s, 388f * s
                    )
                    cArcFullPath.cubicTo(
                        332f * s, 388f * s,
                        388f * s, 332f * s,
                        388f * s, 256f * s
                    )
                    cArcFullPath.cubicTo(
                        388f * s, 212f * s,
                        370f * s, 176f * s,
                        342f * s, 152f * s
                    )
                    arcMeasure.setPath(cArcFullPath, false)
                    cArcTrimPath.reset()
                    arcMeasure.getSegment(0f, arcMeasure.length * arcProgress.value, cArcTrimPath, true)
                    drawPath(
                        path = cArcTrimPath,
                        color = Color(0xFFA7F3D0),
                        style = Stroke(width = 24f * s, cap = StrokeCap.Round)
                    )

                    // Bold white pulse waveform matching /public/icon.svg
                    waveFullPath.reset()
                    waveFullPath.moveTo(124f * s, 270f * s)
                    waveFullPath.lineTo(190f * s, 270f * s)
                    waveFullPath.lineTo(228f * s, 190f * s)
                    waveFullPath.lineTo(270f * s, 314f * s)
                    waveFullPath.lineTo(314f * s, 218f * s)
                    waveFullPath.lineTo(352f * s, 246f * s)
                    waveMeasure.setPath(waveFullPath, false)
                    waveTrimPath.reset()
                    waveMeasure.getSegment(0f, waveMeasure.length * waveProgress.value, waveTrimPath, true)
                    drawPath(
                        path = waveTrimPath,
                        color = Color.White,
                        style = Stroke(
                            width = 30f * s,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Golden accent dot pop
                    if (dotScale.value > 0.01f) {
                        drawCircle(
                            color = Color(0xFFFBBF24),
                            radius = (22f * s) * dotScale.value,
                            center = Offset(366f * s, 148f * s)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "StridePulse",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.shimmer()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Daily Training · Precision Timing · Auto Rest Days",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFE6FFF5).copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            LinearProgressIndicator(
                progress = { barProgress.value },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.24f),
                modifier = Modifier
                    .size(width = 188.dp, height = 5.dp)
                    .clip(CircleShape)
            )
        }
    }
}
