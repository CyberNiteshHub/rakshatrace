@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.luminance
import com.rakshatrace.secure.ui.theme.*

@Composable
fun KnowledgeBaseScreen(onBack: () -> Unit) {
    val items = listOf(
        SecurityCategoryGroup("IDENTITY PROTECTION", listOf(
            SecurityItem("OTP Safety", "Never share your OTP with anyone, even if they claim to be from your bank."),
            SecurityItem("Biometric Lock", "Always keep fingerprint or face lock active for banking apps."),
            SecurityItem("Password Policy", "Use a mix of symbols, numbers and letters. Avoid birthdays or names.")
        )),
        SecurityCategoryGroup("SOCIAL ENGINEERING", listOf(
            SecurityItem("Fake KYC", "Banks never ask for KYC updates via SMS links or suspicious calls."),
            SecurityItem("Digital Arrest", "Police agencies never 'arrest' you over WhatsApp or Skype calls."),
            SecurityItem("Urgency Scams", "Be wary of messages claiming your account will be blocked 'within 1 hour'.")
        )),
        SecurityCategoryGroup("DEVICE & NETWORK", listOf(
            SecurityItem("Public Wi-Fi", "Always use a VPN on public networks to prevent data snooping."),
            SecurityItem("USB Juice Jacking", "Avoid charging at public ports. Use your own adapter or a USB data blocker."),
            SecurityItem("SIM Swap Alert", "If your SIM stops working suddenly, contact your operator immediately.")
        )),
        SecurityCategoryGroup("ADVANCED THREATS", listOf(
            SecurityItem("Screen Sharing", "Never install AnyDesk or TeamViewer based on a stranger's request."),
            SecurityItem("Malicious APKs", "Only install apps from the Play Store. Disable 'Unknown Sources' in settings."),
            SecurityItem("Phishing URLs", "Check for misspellings like 'g00gle.com' or 'yourbank-login.net'.")
        ))
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Safety Guide", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
        ) {
            items.forEach { group ->
                item {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                    )
                }
                items(group.items) { item ->
                    KnowledgeItem(item)
                }
            }
        }
    }
}

@Composable
fun KnowledgeItem(item: SecurityItem) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldSafe, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = item.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = item.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 20.sp)
        }
    }
}

data class SecurityCategoryGroup(val name: String, val items: List<SecurityItem>)
data class SecurityItem(val title: String, val description: String)
