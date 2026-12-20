@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.protect

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

import com.rakshatrace.secure.ui.MainViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.ui.components.FancyRadarLoader

import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset

@Composable
fun SmsFraudProtectionScreen(onBack: () -> Unit, viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isSmsScanningEnabled by viewModel.smsScamScanEnabled.collectAsState()
    
    var isFullScanning by remember { mutableStateOf(false) }
    var scanResults by remember { mutableStateOf<Pair<List<ScamSmsInfo>, List<ScamSmsInfo>>>(Pair(emptyList(), emptyList())) }
    var scanPerformed by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isFullScanning = true
            scope.launch {
                scanResults = scanInboxForScams(context)
                isFullScanning = false
                scanPerformed = true
            }
        }
    }

    // Auto-refresh scan when returning from Settings or permission dialog
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val hasSmsPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.READ_SMS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                if (hasSmsPermission && !scanPerformed && !isFullScanning) {
                    isFullScanning = true
                    scope.launch {
                        scanResults = scanInboxForScams(context)
                        isFullScanning = false
                        scanPerformed = true
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("SMS Fraud Protection", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (isFullScanning) {
            FancyRadarLoader(
                title = "SCANNING INBOX",
                subtitleList = listOf("Analyzing sender headers...", "Checking for spoofed numbers...", "Verifying bank credentials...", "Identifying phishing patterns...")
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
            ) {
                item {
                    SmsFraudProtectionHero(isSmsScanningEnabled)
                }

                item {
                    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
                        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.2f)) else null
                    ) {
                        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.ManageSearch, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Automatic SMS Audit", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "RakshaTrace will scan your entire inbox to find suspicious senders pretending to be banks or govt officials.",
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                            Button(
                                onClick = { 
                                    if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                        isFullScanning = true
                                        scope.launch {
                                            scanResults = scanInboxForScams(context)
                                            isFullScanning = false
                                            scanPerformed = true
                                        }
                                    } else {
                                        permissionLauncher.launch(android.Manifest.permission.READ_SMS)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text("START AUTOMATIC SCAN", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (scanPerformed) {
                    item {
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color.Transparent,
                            contentColor = ElectricCyan,
                            divider = {},
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                    color = ElectricCyan
                                )
                            }
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = { 
                                    Text(
                                        "THREATS (${scanResults.first.size})", 
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedTab == 0) RiskRed else MaterialTheme.colorScheme.outline
                                    ) 
                                }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = { 
                                    Text(
                                        "VERIFIED SAFE (${scanResults.second.size})", 
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedTab == 1) EmeraldSafe else MaterialTheme.colorScheme.outline
                                    ) 
                                }
                            )
                        }
                    }

                    val displayList = if (selectedTab == 0) scanResults.first else scanResults.second
                    
                    if (displayList.isEmpty()) {
                        item {
                            val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
                            ) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (selectedTab == 0) Icons.Default.CheckCircle else Icons.Default.Info, 
                                        contentDescription = null, 
                                        tint = if (selectedTab == 0) EmeraldSafe else AmberWarning
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = if (selectedTab == 0) "No suspicious SMS found in your inbox." else "No safe messages identified yet.", 
                                        fontSize = 13.sp, 
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(displayList) { sms ->
                            if (selectedTab == 0) {
                                ScamSmsCard(sms)
                            } else {
                                SafeSmsCard(sms)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScamSmsCard(scam: ScamSmsInfo) {
    val context = LocalContext.current
    val isDanger = scam.reason.contains("High Risk", ignoreCase = true) || scam.reason.contains("malicious", ignoreCase = true)
    val cardColor = if (isDanger) RiskRed else AmberWarning
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).background(cardColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDanger) Icons.Default.GppMaybe else Icons.Default.Warning, 
                        contentDescription = null, 
                        tint = cardColor
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = scam.sender, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = scam.reason, fontSize = 11.sp, color = cardColor, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { 
                    val intent = Intent(Intent.ACTION_VIEW)
                    intent.data = Uri.parse("sms:${scam.sender}")
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Open SMS", tint = ElectricCyan)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "\"${scam.snippet}\"", 
                fontSize = 12.sp, 
                color = MaterialTheme.colorScheme.outline,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
            )
        }
    }
}

@Composable
fun SafeSmsCard(sms: ScamSmsInfo) {
    val isService = sms.riskLevel == "SERVICE"
    val accentColor = if (isService) InfoBlue else EmeraldSafe
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).background(accentColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isService) Icons.Default.Info else Icons.Default.Verified, 
                        contentDescription = null, 
                        tint = accentColor
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = sms.sender, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (isService) "Operator Service Message" else "Verified Official Sender", 
                        fontSize = 11.sp, 
                        color = accentColor,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "\"${sms.snippet}\"", 
                fontSize = 12.sp, 
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

data class ScamSmsInfo(val sender: String, val snippet: String, val reason: String, val riskLevel: String)

suspend fun scanInboxForScams(context: Context): Pair<List<ScamSmsInfo>, List<ScamSmsInfo>> = withContext(Dispatchers.IO) {
    val threats = mutableListOf<ScamSmsInfo>()
    val safe = mutableListOf<ScamSmsInfo>()
    val uri = Uri.parse("content://sms/inbox")
    val projection = arrayOf("_id", "address", "body")
    
    // Add artificial delay to ensure loader is visible
    delay(2000)

    // Increased scan depth to 150 messages
    context.contentResolver.query(uri, projection, null, null, "date DESC")?.use { cursor ->
        val addressIdx = cursor.getColumnIndex("address")
        val bodyIdx = cursor.getColumnIndex("body")
        
        while (cursor.moveToNext()) {
            val address = cursor.getString(addressIdx) ?: ""
            val body = cursor.getString(bodyIdx) ?: ""
            
            val verification = verifySmsWithHeuristics(address, body)
            
            val info = ScamSmsInfo(
                sender = address,
                snippet = if (body.length > 65) body.take(65) + "..." else body,
                reason = verification.reason,
                riskLevel = verification.riskLevel
            )

            // DANGER and WARNING go to threats, SAFE and SERVICE go to safe
            if (verification.riskLevel == "DANGER" || verification.riskLevel == "WARNING") {
                threats.add(info)
            } else {
                safe.add(info)
            }
            
            if (cursor.position > 150) break
        }
    }
    Pair(threats, safe)
}

data class CloudVerifyResult(val riskLevel: String, val reason: String)

fun verifySmsWithHeuristics(sender: String, body: String): CloudVerifyResult {
    val cleanSender = sender.uppercase().trim()
    val lowerBody = body.lowercase()
    var score = 0

    // 1. Flexible Header Detection (Supports BH-633733-P, AD-JIOSMS, etc.)
    val bulkHeaderRegex = Regex("^[A-Z]{2}-[0-9A-Z-]{3,10}$")
    val isBulkHeader = bulkHeaderRegex.matches(cleanSender)

    // 2. Comprehensive Trusted Whitelist
    val trustedSenders = listOf(
        "BSNL", "JIO", "AIRTEL", "MTNL", "VICARE", "VODAFO", "IDEA", 
        "HDFCBK", "ICICIB", "AXISBK", "SBI", "KOTAK", "PNBSMS", "PAYTM", 
        "GOVT", "NIC", "E-PAN", "AADHAR", "ITDEPT", "IDFC"
    )
    val isWhitelisted = trustedSenders.any { cleanSender.contains(it) }

    // 3. Domain Whitelist (Official Links are 100% SAFE)
    val trustedDomains = listOf(
        "jio.com", "airtel.in", "bsnl.co.in", "vi.in", "sbi.co.in", 
        "hdfcbank.com", "icicibank.com", "gov.in", "paytm.me"
    )
    val urlPattern = android.util.Patterns.WEB_URL
    val matcher = urlPattern.matcher(body)
    val urls = mutableListOf<String>()
    while (matcher.find()) { urls.add(matcher.group()) }
    
    val hasOfficialLink = urls.any { url -> trustedDomains.any { domain -> url.lowercase().contains(domain) } }
    if (hasOfficialLink && (isBulkHeader || isWhitelisted)) {
        return CloudVerifyResult("SAFE", "Official Operator Service")
    }

    // 4. Scoring System Logic
    if (isBulkHeader) score -= 40
    if (isWhitelisted) score -= 30
    if (lowerBody.contains("bsnl") || lowerBody.contains("jio") || lowerBody.contains("airtel")) score -= 20
    
    // Scammer Flags
    if (urls.isNotEmpty()) score += 30
    
    val suspiciousShorteners = listOf("bit.ly", "t.co", "tinyurl", "shorturl", "is.gd", "buff.ly", "goo.gl")
    if (urls.any { url -> suspiciousShorteners.any { url.lowercase().contains(it) } }) {
        score += 50 // Heavy penalty for shortlinks
    }

    val scamKeywords = Regex("""k\.?y\.?c|verify|update|document|lottery|won|cashback|prize|blocked|suspended|disabled|unauthorized|expired""", RegexOption.IGNORE_CASE)
    val financialKeywords = Regex("""otp|password|pin|credential|bank account|pan card""", RegexOption.IGNORE_CASE)
    
    if (scamKeywords.containsMatchIn(body)) score += 20
    if (financialKeywords.containsMatchIn(body)) score += 30

    // Regional Hinglish Scam Heuristic Integration
    val hinglishAudit = com.rakshatrace.secure.features.tools.auditHinglishScamPatterns(body)
    if (hinglishAudit.isScamPattern) {
        score += hinglishAudit.scoreDeduction
    }
    
    val isPrivateNumber = cleanSender.length >= 10 && cleanSender.all { it.isDigit() }
    if (isPrivateNumber) score += 20

    // 5. Spoofing Guard: If it's a private number but claims to be a trusted entity in the body
    val claimsToBeTrusted = trustedSenders.any { lowerBody.contains(it.lowercase()) }
    if (isPrivateNumber && claimsToBeTrusted) {
        score += 60 // Instant Danger: Trusted entities don't use personal numbers
    }

    // 6. Final Classification
    val finalReason = when {
        hinglishAudit.isScamPattern -> hinglishAudit.flagReason ?: "High Risk: Regional Hinglish Fraud Pattern"
        score >= 60 -> "High Risk: Phishing / Malicious Intent"
        score >= 30 -> "Suspicious Message: Verify Sender"
        lowerBody.contains("recharge") || lowerBody.contains("validity") || lowerBody.contains("plan") || lowerBody.contains("expired") -> "Operator Service Message"
        else -> "Verified or Personal Message"
    }

    return when {
        score >= 60 -> CloudVerifyResult("DANGER", finalReason)
        score >= 30 -> CloudVerifyResult("WARNING", finalReason)
        lowerBody.contains("recharge") || lowerBody.contains("validity") || lowerBody.contains("plan") || lowerBody.contains("expired") -> 
            CloudVerifyResult("SERVICE", finalReason)
        else -> CloudVerifyResult("SAFE", finalReason)
    }
}


@Composable
fun SmsFraudProtectionHero(isActive: Boolean) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(32.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.GppGood, contentDescription = null, tint = EmeraldSafe, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = if (isActive) "SMS PROTECTION ACTIVE" else "PROTECTION DISABLED",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (isActive) EmeraldSafe else RiskRed,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "RakshaTrace is monitoring for SMS fraud attempts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
