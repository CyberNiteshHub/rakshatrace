package com.rakshatrace.secure.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Transparency Center", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground) },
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
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp)
        ) {
            item {
                PrivacySummaryCard()
            }

            item {
                Text(
                    text = "DETAILED POLICIES",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }

            item {
                PolicyDetailCard(
                    title = "Data Minimization",
                    icon = Icons.Default.CloudOff,
                    content = "RakshaTrace follows a 'Device-First' approach. No personal files, SMS bodies, or browsing history are ever uploaded to our servers. All scanning is performed locally using the device's CPU."
                )
            }

            item {
                PolicyDetailCard(
                    title = "Permission Usage",
                    icon = Icons.Default.VerifiedUser,
                    content = "Permissions like Camera, Mic, and SMS are used exclusively for auditing. For example, SMS permission is used solely to identify phishing links in your inbox, and Camera access is used only when you trigger the QR scanner."
                )
            }

            item {
                PolicyDetailCard(
                    title = "Authentication Security",
                    icon = Icons.Default.Https,
                    content = "When you sign in with Google, we use Supabase as our secure backend. We only store your public profile name and email to manage your session. Your passwords or private keys are never requested."
                )
            }

            item {
                PolicyDetailCard(
                    title = "Your Privacy Rights",
                    icon = Icons.Default.Gavel,
                    content = "You have full control over your data. You can clear your scan history, revoke app permissions, or delete your entire account and associated profile data permanently via the app settings. We do not sell user data to advertisers."
                )
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Last Updated: August 2026",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Support: niteshkumar3133845@gmail.com",
                        fontSize = 13.sp,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { 
                                RakshaIntents.sendEmail(context, "niteshkumar3133845@gmail.com", "RakshaTrace Support")
                            }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacySummaryCard() {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 8.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, Brush.linearGradient(listOf(ElectricCyan.copy(alpha = 0.4f), Color.Transparent))) else null
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).background(ElectricCyan.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text("Privacy First", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            SummaryItem(Icons.Default.DeviceHub, "100% On-Device Processing")
            SummaryItem(Icons.Default.Storage, "No Cloud Data Storage")
            SummaryItem(Icons.Default.Lock, "Encrypted Local Database")
        }
    }
}

@Composable
fun SummaryItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Icon(icon, contentDescription = null, tint = EmeraldSafe, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PolicyDetailCard(title: String, icon: ImageVector, content: String) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)) else null
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = content,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Justify
            )
        }
    }
}
