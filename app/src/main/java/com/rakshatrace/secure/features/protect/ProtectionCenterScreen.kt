package com.rakshatrace.secure.features.protect

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.features.home.viewmodel.HomeViewModel
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.domain.model.SecurityCategory

@Composable
fun ProtectionCenterScreen(
    onNetworkGuard: () -> Unit,
    onDeviceSecurity: () -> Unit,
    onAppWatch: () -> Unit,
    onScamShield: () -> Unit,
    onWifiSecurity: () -> Unit,
    onWifiIntruder: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val securityState by viewModel.securityState.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp)
        ) {
            item {
                Text(
                    text = "Protection Center",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Active security shields monitoring your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            item {
                val score = securityState?.categoryScores?.get(SecurityCategory.DEVICE) ?: -1
                ProtectionShieldItem(
                    title = "Device Integrity",
                    status = if (score == -1) "ANALYZING..." else if (score >= 80) "SECURE" else "REVIEW",
                    icon = Icons.Default.Dns,
                    color = if (score == -1) ElectricCyan else if (score >= 80) EmeraldSafe else AmberWarning,
                    score = score,
                    isLoading = score == -1,
                    onClick = onDeviceSecurity
                )
            }

            item {
                val score = securityState?.categoryScores?.get(SecurityCategory.APPS) ?: -1
                ProtectionShieldItem(
                    title = "App Watch",
                    status = if (score == -1) "SCANNING..." else if (score >= 80) "MONITORING" else "WARNING",
                    icon = Icons.Default.VerifiedUser,
                    color = if (score == -1) ElectricCyan else if (score >= 80) ElectricCyan else AmberWarning,
                    score = score,
                    isLoading = score == -1,
                    onClick = onAppWatch
                )
            }

            item {
                val score = securityState?.categoryScores?.get(SecurityCategory.NETWORK) ?: -1
                ProtectionShieldItem(
                    title = "Network Guard",
                    status = if (score == -1) "CHECKING..." else "ACTIVE",
                    icon = Icons.Default.Lan,
                    color = if (score == -1) ElectricCyan else DeepViolet,
                    score = score,
                    isLoading = score == -1,
                    onClick = onNetworkGuard
                )
            }

            item {
                ProtectionShieldItem(
                    title = "Wi-Fi Analysis",
                    status = "REAL-TIME",
                    icon = Icons.Default.Wifi,
                    color = ElectricCyan,
                    score = 0,
                    onClick = onWifiSecurity
                )
            }

            item {
                ProtectionShieldItem(
                    title = "Network Intruder",
                    status = "READY",
                    icon = Icons.Default.Devices,
                    color = SecurityBlue,
                    score = 0,
                    onClick = onWifiIntruder
                )
            }

            item {
                ProtectionShieldItem(
                    title = "SMS Fraud Protection",
                    status = "READY",
                    icon = Icons.Default.GppGood,
                    color = RiskRed,
                    score = 0,
                    onClick = onScamShield
                )
            }
        }
    }
}

@Composable
fun ProtectionShieldItem(title: String, status: String, icon: ImageVector, color: Color, score: Int, isLoading: Boolean = false, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = color, strokeWidth = 2.dp)
                } else {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(text = status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = color, letterSpacing = 1.sp)
            }
            if (score > 0 && !isLoading) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { score / 100f },
                        modifier = Modifier.size(48.dp),
                        color = color,
                        strokeWidth = 3.dp,
                        trackColor = Color.White.copy(alpha = 0.05f)
                    )
                    Text(text = "$score", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
