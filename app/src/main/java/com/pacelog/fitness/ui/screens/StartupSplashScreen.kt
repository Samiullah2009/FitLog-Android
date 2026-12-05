package com.pacelog.fitness.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.ui.theme.FitColors

@Composable
fun StartupSplashScreen(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.78f) }
    val contentAlpha = remember { Animatable(0f) }
    val pulseProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        pulseProgress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FitColors.EmeraldHero),
        contentAlignment = Alignment.Center
    ) {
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
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = FitColors.EmeraldHeroDark,
                modifier = Modifier.size(104.dp)
            ) {
                val reusablePath = remember { Path() }
                Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    val w = size.width
                    val h = size.height
                    reusablePath.reset()
                    reusablePath.moveTo(0f, h * 0.56f)
                    reusablePath.lineTo(w * 0.25f, h * 0.56f)
                    reusablePath.lineTo(w * 0.41f, h * 0.24f)
                    reusablePath.lineTo(w * 0.58f, h * 0.78f)
                    reusablePath.lineTo(w * 0.76f, h * 0.36f)
                    reusablePath.lineTo(w, h * 0.48f)

                    drawPath(
                        path = reusablePath,
                        color = Color.White,
                        style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawCircle(
                        color = Color(0xFFFBBF24),
                        radius = 7f,
                        center = Offset(w * 0.88f, h * 0.20f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "StridePulse",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Personal Fitness Journal · Pace · Strength",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD1FAE5)
            )

            Spacer(modifier = Modifier.height(28.dp))

            LinearProgressIndicator(
                progress = { pulseProgress.value },
                color = Color.White,
                trackColor = FitColors.EmeraldHeroDark,
                modifier = Modifier.size(width = 160.dp, height = 5.dp)
            )
        }
    }
}
