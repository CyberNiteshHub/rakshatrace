package com.rakshatrace.secure.features.tools

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*

@Composable
fun ToolsScreen(
    onUrlScan: () -> Unit,
    onQrScan: () -> Unit,
    onAppAudit: () -> Unit,
    onHistory: () -> Unit,
    onScamCheck: () -> Unit,
    onKnowledgeBase: () -> Unit,
    onPasswordTools: () -> Unit,
    onEmergency: () -> Unit,
    onWifiSecurity: () -> Unit,
    onPrivacySentinel: () -> Unit,
    onAppVault: () -> Unit,
    onSpeedTest: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val toolCategories = listOf(
        ToolCategory("ANALYSIS", listOf(
            ToolItem("Website Safety Check", Icons.Default.Link, ElectricCyan, onUrlScan),
            ToolItem("QR Scanner", Icons.Default.QrCodeScanner, DeepViolet, onQrScan),
            ToolItem("Speed Test", Icons.Default.Speed, ElectricCyan, onSpeedTest),
            ToolItem("App Permission Check", Icons.Default.Apps, EmeraldSafe, onAppAudit),
            ToolItem("SMS Fraud Protection", Icons.Default.GppGood, RiskRed, onScamCheck)
        )),
        ToolCategory("SECURITY", listOf(
            ToolItem("Passwords", Icons.Default.Password, AmberWarning, onPasswordTools),
            ToolItem("App Locker", Icons.Default.Fingerprint, EmeraldSafe, onAppVault),
            ToolItem("Wi-Fi Security", Icons.Default.Wifi, ElectricCyan, onWifiSecurity),
            ToolItem("Cam & Mic Guard", Icons.Default.Visibility, EmeraldSafe, onPrivacySentinel),
            ToolItem("Safety Guide", Icons.Default.AutoStories, RiskRed, onKnowledgeBase),
            ToolItem("Scan History", Icons.Default.History, DeepViolet, onHistory)
        )),
        ToolCategory("EMERGENCY", listOf(
            ToolItem("Emergency SOS", Icons.Default.PriorityHigh, RiskRed, onEmergency)
        ))
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp), // More bottom space for bar
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "Security Toolkit",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }

            toolCategories.forEach { category ->
                item(span = { GridItemSpan(2) }) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black, // More professional bold
                        color = ElectricCyan.copy(alpha = 0.8f), // Consistent accent color
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                    )
                }
                items(category.tools) { tool ->
                    ToolCard(tool, isLight)
                }
            }
        }
    }
}

@Composable
fun ToolCard(tool: ToolItem, isLight: Boolean) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "Scale"
    )

    Card(
        onClick = tool.onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp) // Slightly shorter for compactness
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp),
        border = if (!isLight) {
            androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), Color.Transparent)
                )
            )
        } else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tool.color.copy(alpha = 0.1f)), // Subtle soft tint
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = null,
                    tint = tool.color,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                lineHeight = 16.sp
            )
        }
    }
}

data class ToolCategory(val name: String, val tools: List<ToolItem>)
data class ToolItem(val label: String, val icon: ImageVector, val color: Color, val onClick: () -> Unit)
