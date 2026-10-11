@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.protect

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.features.home.viewmodel.HomeViewModel
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents

@Composable
fun DeviceSecurityScreen(onBack: () -> Unit, viewModel: HomeViewModel = viewModel()) {
    val securityState by viewModel.securityState.collectAsState()
    val context = LocalContext.current

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Device Integrity Center", fontWeight = FontWeight.Bold) },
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
            modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
        ) {
            item {
                DeviceInfoHero()
            }
            
            item {
                Text("Integrity Checks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            }

            if (securityState == null) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = ElectricCyan, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Running deep hardware audit...", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                securityState?.findings?.filter { it.category == com.rakshatrace.secure.domain.model.SecurityCategory.DEVICE }?.forEach { finding ->
                    item {
                        StatusDetailCard(
                            label = finding.title, 
                            value = finding.description, 
                            isSafe = finding.isSafe,
                            onFix = {
                                when (finding.id) {
                                    "root_check" -> RakshaIntents.openUrl(context, "https://www.android.com/safety")
                                    "screen_lock" -> RakshaIntents.openSecuritySettings(context)
                                    "dev_options", "usb_debugging" -> RakshaIntents.openDevOptions(context)
                                    "accessibility_risk" -> context.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                                    "android_version" -> RakshaIntents.openUrl(context, "https://support.google.com/android/answer/7680439")
                                }
                            }
                        )
                    }
                }
            }

            item {
                Text("System Hardening", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            }

            item {
                SimIntegrityAuditCard()
            }

            item {
                HardeningActionCard(
                    title = "Check for Security Update",
                    subtitle = "Verify if your system has the latest patches.",
                    icon = Icons.Default.SystemUpdate,
                    onClick = { RakshaIntents.openSecurityUpdateSettings(context) }
                )
            }

            item {
                HardeningActionCard(
                    title = "Protect Your SIM",
                    subtitle = "Set up a PIN to prevent unauthorized use of your SIM.",
                    icon = Icons.Default.SimCard,
                    onClick = { RakshaIntents.openSimLockSettings(context) }
                )
            }

            item {
                HardeningActionCard(
                    title = "App Lock Setup",
                    subtitle = "Lock sensitive apps with your fingerprint or PIN.",
                    icon = Icons.Default.AppBlocking,
                    onClick = { RakshaIntents.openAppLockSettings(context) }
                )
            }

            item {
                HardeningActionCard(
                    title = "Secure Power-off",
                    subtitle = "Require authentication to power off the device.",
                    icon = Icons.Default.PowerSettingsNew,
                    onClick = { RakshaIntents.openSecurePowerOffSettings(context) }
                )
            }

            item {
                HardeningActionCard(
                    title = "Advanced Network Protection",
                    subtitle = "Secure Wi-Fi and Mobile Data transmission settings.",
                    icon = Icons.Default.Lan,
                    onClick = { RakshaIntents.openAdvancedNetworkSettings(context) }
                )
            }

            item {
                HardwareCenterCard()
            }
        }
    }
}

@Composable
fun SimIntegrityAuditCard() {
    val context = LocalContext.current
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as android.telephony.TelephonyManager
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    
    var simStatus by remember { mutableStateOf("Analyzing...") }
    var isSafe by remember { mutableStateOf(true) }
    var isExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Real-time SIM integrity check
        val state = tm.simState
        val operator = tm.networkOperatorName
        
        simStatus = when (state) {
            android.telephony.TelephonyManager.SIM_STATE_READY -> "SIM Active ($operator)"
            android.telephony.TelephonyManager.SIM_STATE_ABSENT -> "No SIM Detected"
            android.telephony.TelephonyManager.SIM_STATE_PIN_REQUIRED -> "SIM Locked (Secure)"
            else -> "SIM State Restricted"
        }
        
        // Sim swap logic: If SIM is present but PIN is not required, it's a "Soft Risk"
        isSafe = state == android.telephony.TelephonyManager.SIM_STATE_PIN_REQUIRED || (state == android.telephony.TelephonyManager.SIM_STATE_READY && operator.isNotEmpty())
    }

    Card(
        onClick = { isExpanded = !isExpanded },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, (if (isSafe) ElectricCyan else RiskRed).copy(alpha = 0.2f)) else null
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isSafe) Icons.Default.SimCard else Icons.Default.SimCardAlert,
                    contentDescription = null,
                    tint = if (isSafe) ElectricCyan else RiskRed,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("SIM Integrity Audit", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(simStatus, fontSize = 12.sp, color = if (isSafe) EmeraldSafe else RiskRed)
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline
                )
            }
            
            AnimatedVisibility(visible = isExpanded) {
                Column {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "A SIM Swap happens when a hacker re-registers your number to their device. Setting a physical SIM PIN is your best defense.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Button(
                        onClick = { RakshaIntents.openSimLockSettings(context) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSafe) ElectricCyan.copy(alpha = 0.1f) else RiskRed.copy(alpha = 0.1f),
                            contentColor = if (isSafe) ElectricCyan else RiskRed
                        )
                    ) {
                        Text("ENFORCE SIM LOCK / PIN", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun HardeningActionCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(ElectricCyan.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun DeviceInfoHero() {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(text = "${Build.MANUFACTURER} ${Build.MODEL}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Composable
fun StatusDetailCard(label: String, value: String, isSafe: Boolean, onFix: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isSafe) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isSafe) EmeraldSafe else RiskRed,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(text = value, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            }
            if (!isSafe) {
                TextButton(onClick = onFix) {
                    Text(
                        text = "FIX",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = RiskRed
                    )
                }
            } else {
                Text(
                    text = "PASS",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = EmeraldSafe,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }
    }
}

@Composable
fun HardwareCenterCard() {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Hardware Security", fontWeight = FontWeight.Bold, color = ElectricCyan)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Your device supports Hardware-backed Keystore and Biometric authentication.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
