@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*

@Composable
fun NotificationScreen(onBack: () -> Unit) {
    val notifications = listOf(
        SecurityAlert(
            "System Scan Complete",
            "Your weekly security audit is finished. 2 minor risks detected in 'Device Shield'.",
            "2 hours ago",
            AlertSeverity.INFO
        ),
        SecurityAlert(
            "New App Installed",
            " 'Flashlight Pro' was installed. It requested sensitive 'Camera' and 'Location' access. Review now.",
            "1 day ago",
            AlertSeverity.WARNING
        ),
        SecurityAlert(
            "Database Update",
            "SMS Fraud Protection database updated to version 2026.08.15. New phishing patterns added.",
            "2 days ago",
            AlertSeverity.INFO
        ),
        SecurityAlert(
            "Unauthorized Access Attempt",
            "A login attempt was blocked from an unrecognized device in 'Dublin, IE'.",
            "3 days ago",
            AlertSeverity.CRITICAL
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Security Alerts", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (notifications.isEmpty()) {
            EmptyNotificationsView(padding)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
            ) {
                items(notifications) { alert ->
                    AlertCard(alert)
                }
            }
        }
    }
}

@Composable
fun AlertCard(alert: SecurityAlert) {
    val color = when(alert.severity) {
        AlertSeverity.CRITICAL -> RiskRed
        AlertSeverity.WARNING -> AmberWarning
        AlertSeverity.INFO -> ElectricCyan
    }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp)
    ) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (alert.severity == AlertSeverity.CRITICAL) Icons.Default.GppBad else Icons.Default.Notifications,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = alert.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = alert.message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = alert.time, color = MaterialTheme.colorScheme.outline, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun EmptyNotificationsView(padding: PaddingValues) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.NotificationsNone, contentDescription = null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(16.dp))
        Text("No security alerts yet.", color = MaterialTheme.colorScheme.outline)
        Text("We'll notify you if we find new risks.", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    }
}

data class SecurityAlert(
    val title: String,
    val message: String,
    val time: String,
    val severity: AlertSeverity
)

enum class AlertSeverity { INFO, WARNING, CRITICAL }
