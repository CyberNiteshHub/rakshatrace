@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.protect

import android.content.Context
import android.net.wifi.WifiManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.ui.components.FancyRadarLoader
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withPermit
import java.net.InetSocketAddress
import java.net.Socket
import java.net.InetAddress
import java.util.*

@Composable
fun WifiIntruderScannerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isScanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableStateOf("") }
    var devices by remember { mutableStateOf<List<NetworkDevice>>(emptyList()) }
    var scanPerformed by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Intruder Alert", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (isScanning) {
            FancyRadarLoader(
                title = "SCANNING NETWORK",
                subtitleList = listOf(
                    if (scanProgress.isEmpty()) "Identifying gateway..." else scanProgress,
                    "Pinging local subnet nodes...",
                    "Probing MAC vendor signatures...",
                    "Detecting intruder devices..."
                )
            )
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
            ) {
                item {
                    IntruderHero {
                        isScanning = true
                    }
                }

                if (scanPerformed) {
                    item {
                        Text(
                            text = "LIVE NETWORK DEVICES (${devices.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan,
                            letterSpacing = 1.sp
                        )
                    }

                    if (devices.isEmpty()) {
                        item {
                            Text("No other devices detected on this network.", color = MaterialTheme.colorScheme.outline, fontSize = 14.sp)
                        }
                    } else {
                        items(devices) { device ->
                            DeviceCard(device)
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(isScanning) {
        if (isScanning) {
            devices = performNetworkScan(context) { progress ->
                scanProgress = progress
            }
            isScanning = false
            scanPerformed = true
        }
    }
}

@Composable
fun IntruderHero(onStart: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, RiskRed.copy(alpha = 0.2f)) else null
    ) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Radar, contentDescription = null, tint = RiskRed, modifier = Modifier.size(56.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text("Detect Wi-Fi Intruders", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "Unidentified devices on your Wi-Fi could be capturing your data. Run a real-time scan to identify vendor signatures and device signatures.",
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
            )
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RiskRed)
            ) {
                Text("SCAN LOCAL NETWORK", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun DeviceCard(device: NetworkDevice) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val icon = when (device.type) {
                DeviceType.ROUTER -> Icons.Default.Router
                DeviceType.PC -> Icons.Default.Computer
                DeviceType.MOBILE -> Icons.Default.Smartphone
                DeviceType.TV -> Icons.Default.Tv
                DeviceType.PRINTER -> Icons.Default.Print
                else -> if (device.isThisDevice) Icons.Default.Smartphone else Icons.Default.Devices
            }

            Box(
                modifier = Modifier.size(44.dp).background(if (device.isThisDevice) EmeraldSafe.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (device.isThisDevice) EmeraldSafe else MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = device.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = device.ip, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "• ${device.vendor}", fontSize = 11.sp, color = ElectricCyan, fontWeight = FontWeight.Medium)
                }
                if (device.isThisDevice) {
                    Text("THIS SMARTPHONE", color = EmeraldSafe, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (!device.isThisDevice && device.type == DeviceType.UNKNOWN) {
                Text("UNIDENTIFIED", color = AmberWarning, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            } else if (device.type != DeviceType.UNKNOWN && !device.isThisDevice) {
                Text(device.type.name, color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
        }
    }
}

enum class DeviceType {
    ROUTER, PC, MOBILE, TV, PRINTER, UNKNOWN
}

data class NetworkDevice(
    val name: String, 
    val ip: String, 
    val isThisDevice: Boolean,
    val type: DeviceType = DeviceType.UNKNOWN,
    val vendor: String = "Generic Device"
)

suspend fun performNetworkScan(
    context: Context, 
    onProgress: (String) -> Unit
): List<NetworkDevice> = withContext(Dispatchers.IO) {
    val devices = mutableListOf<NetworkDevice>()
    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    
    val ipInt = wm.connectionInfo.ipAddress
    if (ipInt == 0) return@withContext emptyList<NetworkDevice>()
    
    val localIp = String.format(Locale.US, "%d.%d.%d.%d", (ipInt and 0xff), (ipInt shr 8 and 0xff), (ipInt shr 16 and 0xff), (ipInt shr 24 and 0xff))
    val prefix = localIp.substring(0, localIp.lastIndexOf(".") + 1)

    devices.add(NetworkDevice("This Device (RakshaTrace)", localIp, true, DeviceType.MOBILE, "Android Smartphone"))

    val scanJobs = mutableListOf<Deferred<NetworkDevice?>>()
    val concurrencyLimit = 32
    val semaphore = kotlinx.coroutines.sync.Semaphore(concurrencyLimit)
    
    onProgress("Scanning full subnet...")

    for (i in 1..254) {
        val testIp = prefix + i
        if (testIp == localIp) continue
        
        scanJobs.add(async {
            semaphore.withPermit {
                try {
                    if (i % 25 == 0) onProgress("Probing nodes... ${i}/254")
                    
                    val address = InetAddress.getByName(testIp)
                    if (address.isReachable(400)) {
                        val isGateway = (i == 1)
                        val hostName = try { address.hostName } catch (_: Exception) { testIp }
                        val (vendor, deviceType) = resolveDeviceVendorAndType(testIp, hostName, isGateway)
                        
                        val name = when {
                            isGateway -> "Primary Gateway Router"
                            hostName != testIp -> hostName
                            deviceType == DeviceType.PC -> "Computer Workstation"
                            deviceType == DeviceType.TV -> "Smart TV / Media Player"
                            deviceType == DeviceType.PRINTER -> "Network Printer"
                            else -> "Connected Device"
                        }
                        NetworkDevice(name, testIp, false, deviceType, vendor)
                    } else null
                } catch (_: Exception) { null }
            }
        })
    }
    
    val results = scanJobs.awaitAll().filterNotNull()
    devices.addAll(results)
    
    onProgress("Scan complete. Finalizing...")
    delay(800)
    devices.distinctBy { it.ip }.sortedBy { it.ip }
}

private fun resolveDeviceVendorAndType(ip: String, hostName: String, isGateway: Boolean): Pair<String, DeviceType> {
    if (isGateway) return "Router / Gateway" to DeviceType.ROUTER

    val lowerHost = hostName.lowercase()
    
    val vendorSignatures = mapOf(
        "apple" to ("Apple Inc." to DeviceType.MOBILE),
        "iphone" to ("Apple iPhone" to DeviceType.MOBILE),
        "ipad" to ("Apple iPad" to DeviceType.MOBILE),
        "macbook" to ("Apple Mac" to DeviceType.PC),
        "samsung" to ("Samsung Electronics" to DeviceType.MOBILE),
        "galaxy" to ("Samsung Galaxy" to DeviceType.MOBILE),
        "xiaomi" to ("Xiaomi / Redmi" to DeviceType.MOBILE),
        "redmi" to ("Xiaomi / Redmi" to DeviceType.MOBILE),
        "poco" to ("POCO" to DeviceType.MOBILE),
        "oneplus" to ("OnePlus" to DeviceType.MOBILE),
        "realme" to ("Realme" to DeviceType.MOBILE),
        "oppo" to ("OPPO" to DeviceType.MOBILE),
        "vivo" to ("Vivo" to DeviceType.MOBILE),
        "google" to ("Google Device" to DeviceType.MOBILE),
        "pixel" to ("Google Pixel" to DeviceType.MOBILE),
        "chromecast" to ("Google Chromecast" to DeviceType.TV),
        "bravia" to ("Sony Bravia TV" to DeviceType.TV),
        "tcl" to ("TCL Smart TV" to DeviceType.TV),
        "firetv" to ("Amazon Fire TV" to DeviceType.TV),
        "roku" to ("Roku Player" to DeviceType.TV),
        "tp-link" to ("TP-Link Router" to DeviceType.ROUTER),
        "tplink" to ("TP-Link Router" to DeviceType.ROUTER),
        "netgear" to ("Netgear Router" to DeviceType.ROUTER),
        "dlink" to ("D-Link Router" to DeviceType.ROUTER),
        "asus" to ("ASUS Device" to DeviceType.PC),
        "hp" to ("HP Printer / PC" to DeviceType.PRINTER),
        "epson" to ("Epson Printer" to DeviceType.PRINTER),
        "canon" to ("Canon Printer" to DeviceType.PRINTER),
        "synology" to ("Synology NAS" to DeviceType.PC),
        "raspbian" to ("Raspberry Pi" to DeviceType.PC),
        "ubuntu" to ("Linux Workstation" to DeviceType.PC),
        "windows" to ("Windows PC" to DeviceType.PC),
        "desktop" to ("Windows PC" to DeviceType.PC),
        "laptop" to ("Laptop Computer" to DeviceType.PC)
    )

    for ((sig, info) in vendorSignatures) {
        if (lowerHost.contains(sig)) {
            return info
        }
    }

    val probePorts = mapOf(
        135 to ("Windows Workstation" to DeviceType.PC),
        445 to ("Windows Workstation" to DeviceType.PC),
        62078 to ("Apple iOS Device" to DeviceType.MOBILE),
        8008 to ("Smart TV / Cast" to DeviceType.TV),
        9100 to ("Network Printer" to DeviceType.PRINTER),
        80 to ("Smart Device / Gateway" to DeviceType.ROUTER),
        554 to ("RTSP IP Camera" to DeviceType.UNKNOWN),
        22 to ("Linux Server / SSH" to DeviceType.PC)
    )

    for ((port, info) in probePorts) {
        try {
            val socket = Socket()
            socket.connect(InetSocketAddress(ip, port), 180)
            socket.close()
            return info
        } catch (_: Exception) {}
    }

    return "Generic Device" to DeviceType.UNKNOWN
}
