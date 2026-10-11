@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.profile

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.ui.MainViewModel
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.service.RealTimeGuardService

@Composable
fun AppSettingsScreen(onBack: () -> Unit, viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val realTimeGuardEnabled by viewModel.realTimeGuardEnabled.collectAsState()
    val webHeuristicEnabled by viewModel.webHeuristicEnabled.collectAsState()
    val webSafeBrowsingEnabled by viewModel.webSafeBrowsingEnabled.collectAsState()
    val smsScamScanEnabled by viewModel.smsScamScanEnabled.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("App Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp)
        ) {
            item {
                SettingsSectionHeader("System Protection")
            }

            item {
                SettingsToggleItem(
                    title = "Real-time Guard",
                    description = "24/7 background monitoring for app threats.",
                    icon = Icons.Default.Security,
                    checked = realTimeGuardEnabled,
                    onCheckedChange = { checked ->
                        viewModel.setRealTimeGuard(checked)
                        val intent = Intent(context, RealTimeGuardService::class.java)
                        if (checked) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                context.startForegroundService(intent)
                            } else {
                                context.startService(intent)
                            }
                        } else {
                            context.stopService(intent)
                        }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsSectionHeader("Web Protection")
            }

            item {
                SettingsToggleItem(
                    title = "Smart Phishing Shield",
                    description = "Advanced detection to identify fake websites and deceptive links.",
                    icon = Icons.Default.Phishing,
                    checked = webHeuristicEnabled,
                    onCheckedChange = { viewModel.setWebHeuristic(it) }
                )
            }

            item {
                SettingsToggleItem(
                    title = "Safety Warning Screen",
                    description = "Shows a full-screen warning before opening dangerous links.",
                    icon = Icons.Default.GppMaybe,
                    checked = webSafeBrowsingEnabled,
                    onCheckedChange = { viewModel.setWebSafeBrowsing(it) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsSectionHeader("Messages & SMS")
            }

            item {
                SettingsToggleItem(
                    title = "SMS Fraud Protection",
                    description = "Auto-scan incoming SMS for malicious links.",
                    icon = Icons.Default.Sms,
                    checked = smsScamScanEnabled,
                    onCheckedChange = { viewModel.setSmsScamScan(it) }
                )
            }
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.outline,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
fun SettingsToggleItem(
    title: String,
    description: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(ElectricCyan.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                Text(text = description, color = MaterialTheme.colorScheme.outline, fontSize = 12.sp, lineHeight = 16.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ElectricCyan,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}
