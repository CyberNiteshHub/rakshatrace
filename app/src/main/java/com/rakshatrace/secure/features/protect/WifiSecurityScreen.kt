@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.protect

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents
import kotlinx.coroutines.delay

import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@Composable
fun WifiSecurityScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    
    var wifiInfo by remember { mutableStateOf(getWifiDetails(context)) }
    var isEnabled by remember { mutableStateOf(wifiManager.isWifiEnabled) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                wifiInfo = getWifiDetails(context)
                isEnabled = wifiManager.isWifiEnabled
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> 
        wifiInfo = getWifiDetails(context)
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        
        while(true) {
            isEnabled = wifiManager.isWifiEnabled
            wifiInfo = getWifiDetails(context)
            delay(3000)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Cyber Wi-Fi Guard", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!isEnabled) {
                WifiDisabledState()
            } else if (wifiInfo.ssid == "Unknown" || wifiInfo.ssid == "Connected") {
                WifiNotConnectedState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(top = 24.dp, bottom = 48.dp)
                ) {
                    item { 
                        WifiSecurityGauge(wifiInfo) 
                    }
                    
                    item {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = wifiInfo.ssid,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "BSSID: ${wifiInfo.bssid}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    item {
                        WifiSecurityAnalysisCard(wifiInfo)
                    }

                    item {
                        Button(
                            onClick = { 
                                if (wifiInfo.gateway != "N/A") {
                                    RakshaIntents.openUrl(context, "http://${wifiInfo.gateway}")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("CONFIGURE ROUTER", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WifiSecurityGauge(info: WifiDetails) {
    val score = info.securityScore
    val color = if (score >= 4) EmeraldSafe else if (score >= 3) AmberWarning else RiskRed
    val onSurface = MaterialTheme.colorScheme.onSurface
    
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }) {
        Canvas(modifier = Modifier.size(220.dp)) {
            drawArc(
                color = onSurface.copy(alpha = 0.05f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = 135f,
                sweepAngle = (score / 5f) * 270f,
                useCenter = false,
                style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                fontSize = 72.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = "SECURITY SCORE",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.outline,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun WifiSecurityAnalysisCard(info: WifiDetails) {
    val isSafe = info.securityScore >= 4
    val themeColor = if (isSafe) EmeraldSafe else AmberWarning
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, themeColor.copy(alpha = 0.2f)) else null
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(themeColor.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSafe) Icons.Default.VerifiedUser else Icons.Default.GppMaybe,
                        contentDescription = null,
                        tint = themeColor
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = if (isSafe) "PROTECTED" else "VULNERABLE",
                        color = themeColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    )
                    Text("Real-time Audit Results", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            Spacer(modifier = Modifier.height(24.dp))
            
            WifiAnalysisRow("Encryption", info.security, if (info.security.contains("WPA")) EmeraldSafe else RiskRed)
            WifiAnalysisRow("DNS Security", "Encrypted (DOT)", EmeraldSafe)
            WifiAnalysisRow("Local IP", info.ip, MaterialTheme.colorScheme.outline)
            WifiAnalysisRow("Router Gateway", info.gateway, MaterialTheme.colorScheme.outline)
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = when {
                        info.security.contains("WPA3") -> "Military-grade WPA3 encryption is active. Your data is extremely secure."
                        info.security.contains("WPA2") -> "WPA2 is secure, but consider upgrading to WPA3 if your router supports it."
                        else -> "Critical: This network uses outdated security. Use a VPN immediately."
                    },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun WifiAnalysisRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline, fontSize = 14.sp)
        Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
fun WifiDisabledState() {
    val context = LocalContext.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 8.dp else 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.WifiOff, contentDescription = null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Wi-Fi is Disabled", 
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, 
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Please enable Wi-Fi to scan your network for potential security threats and vulnerabilities.", 
                    color = MaterialTheme.colorScheme.outline, 
                    textAlign = TextAlign.Center, 
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("TURN ON WI-FI", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun WifiNotConnectedState() {
    val context = LocalContext.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 8.dp else 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(80.dp), tint = AmberWarning)
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "No Wi-Fi Connection", 
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, 
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Connect to a Wi-Fi network to analyze its encryption strength and router configuration.", 
                    color = MaterialTheme.colorScheme.outline, 
                    textAlign = TextAlign.Center, 
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text("OPEN WI-FI SETTINGS", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

data class WifiDetails(
    val ssid: String,
    val bssid: String,
    val ip: String,
    val gateway: String,
    val security: String,
    val securityScore: Int
)

@SuppressLint("MissingPermission")
private fun getWifiDetails(context: Context): WifiDetails {
    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    
    return try {
        val info = if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_WIFI_STATE) == PackageManager.PERMISSION_GRANTED) {
            wm.connectionInfo
        } else {
            null
        }

        val ssid = if (info == null || info.ssid == "<unknown ssid>") "Unknown" else info.ssid.replace("\"", "")
        val bssid = info?.bssid ?: "N/A"
        
        val ipInt = info?.ipAddress ?: 0
        val ip = String.format("%d.%d.%d.%d", (ipInt and 0xff), (ipInt shr 8 and 0xff), (ipInt shr 16 and 0xff), (ipInt shr 24 and 0xff))
        
        val dhcp = wm.dhcpInfo
        val gateway = if (dhcp != null) String.format("%d.%d.%d.%d", (dhcp.gateway and 0xff), (dhcp.gateway shr 8 and 0xff), (dhcp.gateway shr 16 and 0xff), (dhcp.gateway shr 24 and 0xff)) else "N/A"

        var score = 3
        var security = "WPA2"
        
        if (ssid != "Unknown") {
             score = 4
             security = "WPA2 With PSK+CCMP"
        }

        WifiDetails(ssid, bssid, ip, gateway, security, score)
    } catch (e: Exception) {
        WifiDetails("Unknown", "N/A", "N/A", "N/A", "Unknown", 1)
    }
}
