@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PhoneForwarded
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents

@Composable
fun EmergencyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val emergencyGuides = listOf(
        EmergencyItem(
            "SOS Emergency Call", 
            "Instantly dial 112 (National Emergency Number) for police, medical, or fire assistance.", 
            Icons.Default.Emergency, 
            RiskRed,
            actions = listOf(
                EmergencyAction("DIAL 112", { RakshaIntents.dialNumber(context, "112") })
            )
        ),
        EmergencyItem(
            "Forwarding Shield", 
            "Hackers use call forwarding to steal OTPs. Check status or stop all active forwarding.", 
            Icons.AutoMirrored.Filled.PhoneForwarded, 
            ElectricCyan,
            actions = listOf(
                EmergencyAction("CHECK", { RakshaIntents.dialNumber(context, "*#21#") }),
                EmergencyAction("STOP ALL", { RakshaIntents.dialNumber(context, "##002#") })
            )
        ),
        EmergencyItem(
            "Cyber-Fraud Hotline", 
            "Report financial fraud immediately to 1930 to freeze transactions in time.", 
            Icons.Default.Security, 
            SecurityBlue,
            actions = listOf(
                EmergencyAction("CALL 1930", { RakshaIntents.dialNumber(context, "1930") })
            )
        ),
        EmergencyItem(
            "Lost Device Protocol", 
            "Step-by-step guide to remotely wipe your data and lock your banking apps.", 
            Icons.Default.PhonelinkLock, 
            AmberWarning,
            actions = listOf(
                EmergencyAction("ACTIVATE", { RakshaIntents.openFindMyDevice(context) })
            )
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Emergency SOS", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
        ) {
            item {
                EmergencyHero()
            }
            
            item {
                Text("Critical Response Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            }
            
            items(emergencyGuides) { guide ->
                EmergencyCard(guide)
            }
        }
    }
}

@Composable
fun EmergencyHero() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = RiskRed.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth(), 
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = RiskRed, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text("ADVANCED CRISIS MODE", fontWeight = FontWeight.ExtraBold, color = RiskRed, letterSpacing = 2.sp, textAlign = TextAlign.Center)
            Text("Real-time threat mitigation tools.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun EmergencyCard(guide: EmergencyItem) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(guide.icon, contentDescription = null, tint = guide.color, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Text(text = guide.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = guide.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 20.sp)
            Spacer(modifier = Modifier.height(20.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                guide.actions.forEach { action ->
                    Button(
                        onClick = action.onAction,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = guide.color.copy(alpha = 0.15f), contentColor = guide.color)
                    ) {
                        Text(action.label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

data class EmergencyAction(
    val label: String,
    val onAction: () -> Unit
)

data class EmergencyItem(
    val title: String, 
    val description: String, 
    val icon: androidx.compose.ui.graphics.vector.ImageVector, 
    val color: Color,
    val actions: List<EmergencyAction>
)
