package com.rakshatrace.secure.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun FancyRadarLoader(title: String = "RAKSHA SCANNER", subtitleList: List<String> = listOf("Analyzing...")) {
    val infiniteTransition = rememberInfiniteTransition(label = "loader")
    
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val scanLineY by infiniteTransition.animateFloat(
        initialValue = -50f,
        targetValue = 50f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanLine"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                // Background Glow
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }
                        .background(
                            Brush.radialGradient(
                                listOf(ElectricCyan.copy(alpha = 0.15f), Color.Transparent)
                            ),
                            CircleShape
                        )
                )

                // Rotating Radar Ring
                Canvas(modifier = Modifier.size(140.dp).graphicsLayer { rotationZ = rotation }) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, ElectricCyan, Color.Transparent),
                            center = center
                        ),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx())
                    )
                }

                // Inner Circle with Icon
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape) // Ensure scan line stays inside
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .border(1.dp, ElectricCyan.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(80.dp),
                        color = ElectricCyan.copy(alpha = 0.5f),
                        strokeWidth = 2.dp
                    )

                    Icon(
                        imageVector = Icons.Default.Radar,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = ElectricCyan
                    )
                    
                    // Moving Scan Line
                    Box(
                        modifier = Modifier
                            .width(80.dp)
                            .height(2.dp)
                            .offset(y = scanLineY.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, ElectricCyan, Color.Transparent)
                                )
                            )
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(40.dp))
            
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = 4.sp
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            var currentTextIndex by remember { mutableIntStateOf(0) }
            
            LaunchedEffect(Unit) {
                while(true) {
                    delay(800)
                    currentTextIndex = (currentTextIndex + 1) % subtitleList.size
                }
            }
            
            Text(
                text = subtitleList[currentTextIndex],
                style = MaterialTheme.typography.bodySmall,
                color = ElectricCyan,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
