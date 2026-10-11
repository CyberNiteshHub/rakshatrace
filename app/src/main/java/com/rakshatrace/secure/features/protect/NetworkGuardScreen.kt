@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.protect

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*
import android.net.LinkProperties
import android.net.Network
import android.net.wifi.WifiManager
import java.net.InetAddress
import java.net.NetworkInterface
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.Manifest
import android.content.pm.PackageManager
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun NetworkGuardScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var networkInfo by remember { mutableStateOf(getNetworkDetails(context)) }
    
    var hasPhonePermission by remember { mutableStateOf(
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
    ) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPhonePermission = isGranted
        networkInfo = getNetworkDetails(context)
    }

    // Refresh network info when screen is resumed or periodically
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                networkInfo = getNetworkDetails(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPhonePermission) {
            permissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
        }
        while(true) {
            networkInfo = getNetworkDetails(context)
            kotlinx.coroutines.delay(5000)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Network Guard", fontWeight = FontWeight.Bold) },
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
                NetworkStatusHero(networkInfo)
            }

            item {
                Button(
                    onClick = { 
                        val intent = Intent(android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS)
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(Icons.Default.SettingsCell, contentDescription = null, tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("MOBILE DATA SETTINGS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            
            item {
                Text("Sim & Operator Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            }

            item {
                val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
                    border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)) else null
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.SimCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("Active SIM Cards: ${networkInfo.simCount}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        networkInfo.simDetails.forEachIndexed { index, details ->
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Text("${index + 1}.", fontWeight = FontWeight.Bold, color = ElectricCyan, fontSize = 13.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item {
                Text("Connection Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            }

            item {
                DetailCard("Connection Type", networkInfo.type, Icons.Default.Router, MaterialTheme.colorScheme.primary)
            }
            
            item {
                DetailCard("Operator", networkInfo.operator, Icons.Default.Business, MaterialTheme.colorScheme.secondary)
            }

            item {
                DetailCard("Local IP Address", networkInfo.localIp, Icons.Default.Computer, MaterialTheme.colorScheme.secondary)
            }

            item {
                DetailCard("DNS Servers", networkInfo.dnsServers.joinToString("\n"), Icons.Default.Dns, MaterialTheme.colorScheme.tertiary)
            }

            item {
                DetailCard("Signal Strength", networkInfo.signalStrength, Icons.Default.SignalCellularAlt, if (networkInfo.signalStrength.contains("Excellent")) EmeraldSafe else AmberWarning)
            }

            item {
                SecurityGuidanceCard()
            }
        }
    }
}

@Composable
fun NetworkStatusHero(info: NetworkDetails) {
    val context = LocalContext.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(32.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (info.isConnected) Icons.Default.VerifiedUser else Icons.Default.WifiOff,
                contentDescription = null,
                tint = if (info.isConnected) EmeraldSafe else RiskRed,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = if (info.isConnected) "NETWORK SECURE" else "DISCONNECTED",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (info.isConnected) EmeraldSafe else RiskRed,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (info.isConnected) "Your ${info.type} connection is being monitored." else "Mobile data and Wi-Fi appear to be inactive.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center
            )
            
            if (!info.isConnected) {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { context.startActivity(Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("FIX CONNECTION", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DetailCard(label: String, value: String, icon: ImageVector, color: Color) {
    val isMultiLine = value.contains("\n") || value.length > 25
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.1f)) else null
    ) {
        if (!isMultiLine) {
            Row(
                modifier = Modifier.padding(16.dp), 
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(36.dp).background(color.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(text = label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline, fontSize = 14.sp)
                Text(text = value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            }
        } else {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(36.dp).background(color.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(text = label, color = MaterialTheme.colorScheme.outline, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = value, 
                        fontWeight = FontWeight.Medium, 
                        color = ElectricCyan, 
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SecurityGuidanceCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Pro Tip: Private DNS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Enable Private DNS (DNS-over-TLS) in your Android settings to encrypt your DNS queries and prevent tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

data class NetworkDetails(
    val isConnected: Boolean,
    val type: String,
    val isVpn: Boolean,
    val isMetered: Boolean,
    val localIp: String,
    val dnsServers: List<String>,
    val gateway: String,
    val signalStrength: String,
    val simCount: Int,
    val simDetails: List<String>,
    val operator: String
)

@SuppressLint("MissingPermission")
fun getNetworkDetails(context: Context): NetworkDetails {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    
    return try {
        val activeNetwork = cm.activeNetwork
        val caps = if (activeNetwork != null) cm.getNetworkCapabilities(activeNetwork) else null
        val lp = if (activeNetwork != null) cm.getLinkProperties(activeNetwork) else null
        
        // Comprehensive check for ANY active connection
        val allNetworks = cm.allNetworks
        val isAnyConnected = allNetworks.any { network ->
            val nc = cm.getNetworkCapabilities(network)
            nc != null && (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || 
                          nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) || 
                          nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
        }

        val isVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ?: false
        val isMetered = caps?.let { !it.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) } ?: false
        
        var type = "Offline"
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) type = "Wi-Fi"
        else if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) type = "Mobile Data"
        else if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true) type = "Ethernet"
        else if (isAnyConnected) type = "Connected"

        val localIp = lp?.linkAddresses?.firstOrNull { it.address is java.net.Inet4Address }?.address?.hostAddress ?: "N/A"
        val dnsServers = lp?.dnsServers?.map { it.hostAddress ?: "Unknown" } ?: listOf("N/A")
        val gateway = lp?.routes?.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress ?: "N/A"
        
        var signal = "N/A"
        // Try to get Wifi signal first
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiInfo = if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_WIFI_STATE) == PackageManager.PERMISSION_GRANTED) {
            wm.connectionInfo
        } else {
            null
        }

        if (wifiInfo != null && wifiInfo.networkId != -1) {
            val rssi = wifiInfo.rssi
            val level = WifiManager.calculateSignalLevel(rssi, 5)
            signal = "Wi-Fi: " + when(level) {
                4 -> "Excellent ($rssi dBm)"
                3 -> "Good ($rssi dBm)"
                2 -> "Fair ($rssi dBm)"
                1 -> "Poor ($rssi dBm)"
                else -> "Very Poor ($rssi dBm)"
            }
        } else {
            // Check if mobile data is actually enabled even if not primary
            if (tm.simState == TelephonyManager.SIM_STATE_READY) {
                signal = "SIM Active (Operator: ${tm.networkOperatorName})"
            }
        }

        // SIM Info
        var simCount: Int = 0
        val simDetails = mutableListOf<String>()
        try {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
                val activeSubs = sm.activeSubscriptionInfoList
                simCount = activeSubs?.size ?: 0
                activeSubs?.forEach { sub ->
                    simDetails.add("${sub.displayName} (${sub.carrierName})")
                }
            } else {
                simCount = tm.phoneCount
                simDetails.add("Permission required for SIM info")
            }
        } catch (_: Exception) {
            simCount = try { tm.phoneCount } catch(e: Exception) { 0 }
        }

        val operator = try { 
            val name = tm.networkOperatorName 
            if (name.isNullOrEmpty()) "Searching..." else name
        } catch (e: Exception) { "Unknown" }

        NetworkDetails(
            isConnected = isAnyConnected, 
            type = type, 
            isVpn = isVpn, 
            isMetered = isMetered, 
            localIp = localIp, 
            dnsServers = dnsServers, 
            gateway = gateway, 
            signalStrength = signal, 
            simCount = simCount, 
            simDetails = simDetails, 
            operator = operator
        )
    } catch (e: Exception) {
        NetworkDetails(false, "Offline", false, false, "N/A", listOf("N/A"), "N/A", "N/A", 0, listOf("Access limited"), "Searching...")
    }
}
