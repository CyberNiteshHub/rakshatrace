package com.rakshatrace.secure.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*

@Composable
fun SecurityScoreMeter(
    score: Int,
    modifier: Modifier = Modifier
) {
    val animatedScore = remember { Animatable(0f) }
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    LaunchedEffect(score) {
        animatedScore.animateTo(
            targetValue = score.toFloat(),
            animationSpec = tween(durationMillis = 2000, easing = FastOutSlowInEasing)
        )
    }

    val scoreColor = when {
        score >= 80 -> EmeraldSafe
        score >= 50 -> AmberWarning
        else -> RiskRed
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isLight) 0.06f else 0.03f)
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isLight) 0.06f else 0.03f)

    Box(
        modifier = modifier.size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            
            // 1. Background Track (Dull path)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth)
            )
            
            // 2. Technical Rings (Decorative)
            for (i in 1..2) {
                drawCircle(
                    color = ringColor,
                    radius = (size.minDimension / 2.8f) * (i / 2f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // 3. Dynamic Progress Arc with Multi-color Logic
            // We use a smart gradient that ends with Red to prevent the start cap from leaking Green
            val gradientBrush = Brush.sweepGradient(
                0.0f to RiskRed,
                0.4f to AmberWarning,
                0.8f to EmeraldSafe,
                0.95f to EmeraldSafe,
                1.0f to RiskRed, // Tiny sliver of Red at the end so the start cap looks Red
                center = center
            )

            val sweepAngle = (animatedScore.value / 100f) * 360f

            rotate(degrees = -90f) {
                drawArc(
                    brush = gradientBrush,
                    startAngle = 0f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // 4. Score-based Outer Glow (Pulse)
            drawArc(
                color = scoreColor.copy(alpha = pulseAlpha * 0.25f),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth * 2f, cap = StrokeCap.Round)
            )
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "SECURITY SCORE",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.outline,
                letterSpacing = 2.sp
            )
            Text(
                text = if (score == 0) "--" else animatedScore.value.toInt().toString(),
                fontSize = 72.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (score == 0) "NOT SCANNED" else getStatusText(score).uppercase(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (score == 0) MaterialTheme.colorScheme.outline else scoreColor,
                letterSpacing = 1.sp
            )
        }
    }
}

private fun getStatusText(score: Int): String {
    return when {
        score >= 90 -> "Excellent"
        score >= 80 -> "Protected"
        score >= 60 -> "Attention"
        score >= 40 -> "High Risk"
        else -> "Critical"
    }
}
