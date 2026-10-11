@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*

@Composable
fun PermissionManagerScreen(
    onBack: () -> Unit,
    onPermissionClick: (String) -> Unit
) {
    val permissionGroups = listOf(
        PermissionGroupItem("CALENDAR", Icons.Default.CalendarMonth, "Access to calendar events"),
        PermissionGroupItem("CALL LOGS", Icons.Default.Call, "Read/write call history"),
        PermissionGroupItem("CAMERA", Icons.Default.CameraAlt, "Take pictures and record video"),
        PermissionGroupItem("CONTACTS", Icons.Default.Contacts, "Access your contacts"),
        PermissionGroupItem("FILES", Icons.Default.Folder, "Access photos and media"),
        PermissionGroupItem("LOCATION", Icons.Default.LocationOn, "Access device location"),
        PermissionGroupItem("MICROPHONE", Icons.Default.Mic, "Record audio"),
        PermissionGroupItem("NOTIFICATIONS", Icons.Default.Notifications, "Post notifications"),
        PermissionGroupItem("PHONE", Icons.Default.Phone, "Make and manage phone calls"),
        PermissionGroupItem("SMS", Icons.Default.Sms, "Send and view SMS messages"),
        PermissionGroupItem("PHYSICAL ACTIVITY", Icons.AutoMirrored.Filled.DirectionsRun, "Track physical activity")
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Permission Manager", fontWeight = FontWeight.Bold) },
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
            modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
        ) {
            item {
                Text(
                    "Control what apps can access. Tap a category to see which apps have been granted permissions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            items(permissionGroups) { group ->
                PermissionGroupCard(group) { onPermissionClick(group.name) }
            }
        }
    }
}

@Composable
fun PermissionGroupCard(group: PermissionGroupItem, onClick: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(ElectricCyan.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(group.icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = group.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(text = group.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

data class PermissionGroupItem(val name: String, val icon: ImageVector, val description: String)
