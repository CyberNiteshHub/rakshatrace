package com.rakshatrace.secure.features.home

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.rakshatrace.secure.R
import com.rakshatrace.secure.data.datastore.UserData
import com.rakshatrace.secure.features.home.viewmodel.HomeViewModel
import com.rakshatrace.secure.ui.MainViewModel
import com.rakshatrace.secure.ui.components.SecurityScoreMeter
import com.rakshatrace.secure.ui.theme.*

@Composable
fun HomeScreen(
    userData: UserData? = null,
    currentTheme: String = "SYSTEM",
    onScanClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onThemeToggle: () -> Unit = {},
    onUrlScan: () -> Unit = {},
    onQrScan: () -> Unit = {},
    onAppAudit: () -> Unit = {},
    onDeviceSecurity: () -> Unit = {},
    onNetworkGuard: () -> Unit = {},
    onPermissionManager: () -> Unit = {},
    onPrivacyDashboard: () -> Unit = {},
    onSpyAppScanner: () -> Unit = {},
    onFileScanner: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    viewModel: HomeViewModel = viewModel(),
    mainViewModel: MainViewModel = viewModel()
) {
    val securityState by viewModel.securityState.collectAsState()
    val aiBriefing by mainViewModel.aiBriefing.collectAsState()
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    // Trigger AI Briefing when score updates
    LaunchedEffect(securityState?.overallScore) {
        val score = securityState?.overallScore ?: 0
        if (score > 0) {
            val riskCount = securityState?.findings?.count { !it.isSafe } ?: 0
            mainViewModel.generateDailyBriefing(score, riskCount)
        }
    }
    
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { HomeHeader(userData, onSettingsClick, onNotificationsClick, onThemeToggle, currentTheme) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 0.dp, bottom = 32.dp)
        ) {
            item {
                SecurityHeroSection(
                    score = securityState?.overallScore ?: 0,
                    onScanClick = onScanClick,
                    isLight = isLight
                )
            }

            // AI Briefing Section (ALWAYS VISIBLE)
            item {
                if (aiBriefing != null) {
                    AIBriefingCard(briefing = aiBriefing!!, onClick = { /* Navigation handled globally now */ })
                } else {
                    AIBriefingCard(briefing = "Run a Smart Scan to activate your personalized AI security briefing.", onClick = { /* Navigation handled globally now */ })
                }
            }
            
            item {
                QuickActionsSection(onUrlScan, onQrScan, onAppAudit, isLight)
            }
            
            item {
                Text(
                    text = "Protection Modules",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(16.dp))
                ProtectionModulesGrid(
                    onDeviceSecurity = onDeviceSecurity,
                    onNetworkGuard = onNetworkGuard,
                    onPermissionManager = onPermissionManager,
                    onPrivacyDashboard = onPrivacyDashboard,
                    onSpyAppScanner = onSpyAppScanner,
                    onFileScanner = onFileScanner,
                    securityState = securityState,
                    isLight = isLight
                )
            }
            
            item {
                SecurityTipSection()
            }
        }
    }
}

@Composable
fun HomeHeader(
    userData: UserData?,
    onSettingsClick: () -> Unit, 
    onNotificationsClick: () -> Unit,
    onThemeToggle: () -> Unit = {},
    currentTheme: String = "SYSTEM"
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp) // Reverted to a balanced large height
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Brand Logo & Text
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.appicon),
                    contentDescription = "RakshaTrace Logo",
                    modifier = Modifier.size(48.dp), // Increased size
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
                Spacer(modifier = Modifier.width(4.dp)) // Decreased spacing
                Text(
                    text = buildAnnotatedString {
                        withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.onBackground)) {
                            append("Raksha")
                        }
                        withStyle(style = SpanStyle(color = ElectricCyan)) {
                            append("Trace")
                        }
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = (-0.5).sp
                )
            }
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onThemeToggle) {
                    Icon(
                        imageVector = when (currentTheme) {
                            "LIGHT" -> Icons.Default.LightMode
                            "DARK" -> Icons.Default.DarkMode
                            else -> Icons.Default.BrightnessAuto
                        }, 
                        contentDescription = "Toggle Theme",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = onNotificationsClick) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(onClick = onSettingsClick) {
                    if (userData?.photoUrl?.isNotEmpty() == true) {
                        AsyncImage(
                            model = userData.photoUrl,
                            contentDescription = "Profile",
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
                        )
                    } else {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }
        }
    }
}

@Composable
fun AIBriefingCard(briefing: String, onClick: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val isLoading = briefing.contains("Analyzing")

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, Brush.linearGradient(listOf(ElectricCyan.copy(alpha = 0.3f), Color.Transparent))) else null
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = ElectricCyan, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "RAKSHA AI ASSISTANT",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                if (isLoading) {
                    Spacer(modifier = Modifier.weight(1f))
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = ElectricCyan, strokeWidth = 2.dp)
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            val cleanBriefing = briefing.replace(Regex("[\\p{So}\\p{Cn}]"), "").trim()
            Text(
                text = cleanBriefing,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                fontWeight = if (isLoading) FontWeight.Normal else FontWeight.Medium
            )
        }
    }
}

@Composable
fun SecurityHeroSection(score: Int, onScanClick: () -> Unit, isLight: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
        border = if (!isLight) {
            CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), Color.Transparent)))
        } else null
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SecurityScoreMeter(score = score)
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(
                onClick = onScanClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(modifier = Modifier.width(12.dp))
                Text("RUN SMART SCAN", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
fun QuickActionsSection(onUrlScan: () -> Unit, onQrScan: () -> Unit, onAppAudit: () -> Unit, isLight: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickActionCard("Scan Link", Icons.Default.Link, MaterialTheme.colorScheme.primary, onUrlScan, Modifier.weight(1f), isLight)
        QuickActionCard("Scan QR", Icons.Default.QrCodeScanner, MaterialTheme.colorScheme.secondary, onQrScan, Modifier.weight(1f), isLight)
        QuickActionCard("App Audit", Icons.Default.Apps, MaterialTheme.colorScheme.tertiary, onAppAudit, Modifier.weight(1f), isLight)
    }
}

@Composable
fun QuickActionCard(label: String, icon: ImageVector, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier, isLight: Boolean) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth() // Center content relative to card width
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun ProtectionModulesGrid(
    onDeviceSecurity: () -> Unit,
    onNetworkGuard: () -> Unit,
    onPermissionManager: () -> Unit,
    onPrivacyDashboard: () -> Unit,
    onSpyAppScanner: () -> Unit,
    onFileScanner: () -> Unit,
    securityState: com.rakshatrace.secure.domain.model.DetailedSecurityResult?,
    isLight: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val deviceScore = securityState?.categoryScores?.get(com.rakshatrace.secure.domain.model.SecurityCategory.DEVICE) ?: -1
        val networkScore = securityState?.categoryScores?.get(com.rakshatrace.secure.domain.model.SecurityCategory.NETWORK) ?: -1
        val appsScore = securityState?.categoryScores?.get(com.rakshatrace.secure.domain.model.SecurityCategory.APPS) ?: -1
        
        ModuleItem(
            title = "Spy App Scanner", 
            subtitle = "Find hidden tracking apps", 
            icon = Icons.Default.VisibilityOff, 
            status = if (securityState == null) "READY" else if ((securityState!!.spyAppCount) > 0) "ALERT" else "SECURE", 
            statusColor = if (securityState == null) MaterialTheme.colorScheme.outline else if (securityState!!.spyAppCount > 0) RiskRed else EmeraldSafe, 
            glowColor = if (securityState == null) MaterialTheme.colorScheme.outline else if (securityState!!.spyAppCount > 0) RiskRed else EmeraldSafe,
            onClick = onSpyAppScanner,
            isLight = isLight
        )

        ModuleItem(
            title = "Deep File Scanner", 
            subtitle = "Audit storage for malware", 
            icon = Icons.Default.FolderZip, 
            status = if (securityState == null) "READY" else if (securityState!!.junkSizeMb > 100) "AUDIT" else "CLEAN", 
            statusColor = if (securityState == null) MaterialTheme.colorScheme.outline else if (securityState!!.junkSizeMb > 100) AmberWarning else EmeraldSafe, 
            glowColor = if (securityState == null) MaterialTheme.colorScheme.outline else if (securityState!!.junkSizeMb > 100) AmberWarning else EmeraldSafe,
            onClick = onFileScanner,
            isLight = isLight
        )

        ModuleItem(
            title = "Device Shield", 
            subtitle = if (deviceScore == -1) "Not Scanned" else "Security Score: $deviceScore", 
            icon = Icons.Default.Dns, 
            status = getStatus(deviceScore), 
            statusColor = getScoreColor(deviceScore), 
            glowColor = getScoreColor(deviceScore),
            onClick = onDeviceSecurity,
            isLight = isLight
        )

        ModuleItem(
            title = "Network Vault", 
            subtitle = if (networkScore == -1) "Monitoring..." else "Security Score: $networkScore", 
            icon = Icons.Default.Lan, 
            status = getStatus(networkScore), 
            statusColor = getScoreColor(networkScore), 
            glowColor = getScoreColor(networkScore),
            onClick = onNetworkGuard,
            isLight = isLight
        )

        ModuleItem(
            title = "Permission Manager", 
            subtitle = "Audit app access & rights", 
            icon = Icons.Default.AdminPanelSettings, 
            status = if (appsScore == -1) "SCAN" else "AUDITED", 
            statusColor = ElectricCyan, 
            glowColor = ElectricCyan,
            onClick = onPermissionManager,
            isLight = isLight
        )

        ModuleItem(
            title = "Privacy Dashboard", 
            subtitle = "See who accessed your data", 
            icon = Icons.Default.Insights, 
            status = "LIVE", 
            statusColor = EmeraldSafe, 
            glowColor = EmeraldSafe,
            onClick = onPrivacyDashboard,
            isLight = isLight
        )
    }
}

@Composable
fun ModuleItem(
    title: String, 
    subtitle: String, 
    icon: ImageVector, 
    status: String, 
    statusColor: Color, 
    glowColor: Color,
    onClick: () -> Unit,
    isLight: Boolean
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
        border = if (!isLight) {
            androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), Color.Transparent)
                )
            )
        } else null
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(glowColor.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = glowColor, modifier = Modifier.size(24.dp))
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title, 
                        style = MaterialTheme.typography.titleSmall, 
                        fontWeight = FontWeight.ExtraBold, 
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle, 
                        style = MaterialTheme.typography.labelSmall, 
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = statusColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.1f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun SecurityTipSection() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lightbulb, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text("Security Insight", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Avoid using public USB chargers in airports or cafes as they can be used for juice jacking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

private fun getStatus(score: Int) = when {
    score == -1 -> "READY"
    score >= 80 -> "SECURE"
    score >= 50 -> "REVIEW"
    else -> "RISK"
}

@Composable
private fun getScoreColor(score: Int) = when {
    score == -1 -> MaterialTheme.colorScheme.outline
    score >= 80 -> EmeraldSafe
    score >= 50 -> AmberWarning
    else -> RiskRed
}
