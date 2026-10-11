@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.tools

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoWcdma
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rakshatrace.secure.domain.model.*
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents
import io.ktor.client.*
import io.ktor.client.engine.android.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.*
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.math.log10
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NetworkSpeedTestScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var isTesting by remember { mutableStateOf(false) }
    var currentSpeedMbps by remember { mutableStateOf(0.0) }
    var downloadSpeed by remember { mutableStateOf(0.0) }
    var uploadSpeed by remember { mutableStateOf(0.0) }
    var pingMs by remember { mutableStateOf(0) }
    var lastTestDate by remember { mutableStateOf("Never") }
    var selectedSimId by remember { mutableIntStateOf(-1) }
    var hasCompletedAtLeastOnce by remember { mutableStateOf(false) }
    
    var downProgress by remember { mutableFloatStateOf(0f) }
    var upProgress by remember { mutableFloatStateOf(0f) }
    var testPhase by remember { mutableStateOf("IDLE") } // IDLE, DOWN, UP
    
    var networkInfo by remember { mutableStateOf(getDetailedNetworkInfo(context)) }
    var advancedInfo by remember { mutableStateOf(getAdvancedInfo()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        networkInfo = getDetailedNetworkInfo(context)
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.READ_PHONE_STATE
            )
        )
    }

    val client = remember { 
        HttpClient(Android) {
            engine {
                connectTimeout = 15_000
                socketTimeout = 15_000
            }
        }
    }

    LaunchedEffect(networkInfo.activeDataSubscriptionId) {
        if (selectedSimId == -1) selectedSimId = networkInfo.activeDataSubscriptionId
    }

    LaunchedEffect(Unit) {
        while(true) {
            if (!isTesting) {
                networkInfo = getDetailedNetworkInfo(context)
            }
            delay(3000)
        }
    }

    fun vibrateEffect() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(50)
        }
    }

    fun startRealTest() {
        scope.launch {
            try {
                isTesting = true
                hasCompletedAtLeastOnce = false
                downloadSpeed = 0.0
                uploadSpeed = 0.0
                downProgress = 0f
                upProgress = 0f
                currentSpeedMbps = 0.0
                
                // Smoothing filter state
                var smoothedSpeed = 0.0
                val alpha = 0.15 // Smoothing factor (lower = smoother)
                
                // Phase 1: Ping (Socket-based for real latency)
                val pings = mutableListOf<Long>()
                repeat(4) {
                    val pingStartTime = System.currentTimeMillis()
                    try {
                        val socket = Socket()
                        socket.connect(InetSocketAddress("8.8.8.8", 53), 1000)
                        socket.close()
                        pings.add(System.currentTimeMillis() - pingStartTime)
                    } catch (e: Exception) {
                        // Fallback to HTTP if socket fails
                        try { client.get("https://www.google.com/generate_204") } catch(e2: Exception) {}
                        pings.add(System.currentTimeMillis() - pingStartTime)
                    }
                    delay(150)
                }
                pingMs = pings.average().toInt().coerceIn(5, 500)
                
                // Phase 2: Real Download (Exactly 15 Seconds)
                testPhase = "DOWN"
                val downStartTime = System.currentTimeMillis()
                val initialRxBytes = TrafficStats.getTotalRxBytes()
                var lastRxBytes = initialRxBytes
                val downSamples = mutableListOf<Double>()
                
                val downloadJob = launch(Dispatchers.IO) {
                    while(isActive) {
                        try { 
                            client.get("https://speed.cloudflare.com/__down?bytes=100000000") 
                        } catch(e: Exception) {}
                    }
                }

                while (System.currentTimeMillis() - downStartTime < 15000) {
                    delay(100) 
                    val elapsed = System.currentTimeMillis() - downStartTime
                    downProgress = (elapsed / 15000f).coerceIn(0f, 1f)
                    
                    val currentRxBytes = TrafficStats.getTotalRxBytes()
                    val deltaBytes = (currentRxBytes - lastRxBytes).coerceAtLeast(0)
                    val instantSpeed = (deltaBytes * 8.0) / (0.1 * 1_000_000.0)
                    
                    // Apply Exponential Moving Average for ultra-smooth needle
                    smoothedSpeed = (alpha * instantSpeed) + ((1.0 - alpha) * smoothedSpeed)
                    currentSpeedMbps = smoothedSpeed
                    
                    if (elapsed > 1500) {
                        if (instantSpeed > 0.01) downSamples.add(instantSpeed)
                    }
                    lastRxBytes = currentRxBytes
                }
                downloadJob.cancel()
                val finalDownBytes = TrafficStats.getTotalRxBytes() - initialRxBytes
                downloadSpeed = if (downSamples.isNotEmpty()) downSamples.average() else 0.0
                
                // Reset smoothing for next phase
                smoothedSpeed = 0.0
                currentSpeedMbps = 0.0
                delay(1000)
                
                // Phase 3: Real Upload (Exactly 15 Seconds)
                testPhase = "UP"
                val upStartTime = System.currentTimeMillis()
                val initialTxBytes = TrafficStats.getTotalTxBytes()
                var lastTxBytes = initialTxBytes
                val upSamples = mutableListOf<Double>()
                
                val uploadJob = launch(Dispatchers.IO) {
                    while(isActive) {
                        try {
                            client.post("https://httpbin.org/post") {
                                setBody(ByteArray(10_000_000))
                            }
                        } catch (e: Exception) {}
                    }
                }

                while (System.currentTimeMillis() - upStartTime < 15000) {
                    delay(100) 
                    val elapsed = System.currentTimeMillis() - upStartTime
                    upProgress = (elapsed / 15000f).coerceIn(0f, 1f)

                    val currentTxBytes = TrafficStats.getTotalTxBytes()
                    val deltaBytes = (currentTxBytes - lastTxBytes).coerceAtLeast(0)
                    val instantSpeed = (deltaBytes * 8.0) / (0.1 * 1_000_000.0)
                    
                    // Smoothing
                    smoothedSpeed = (alpha * instantSpeed) + ((1.0 - alpha) * smoothedSpeed)
                    currentSpeedMbps = smoothedSpeed
                    
                    if (elapsed > 1500) {
                        if (instantSpeed > 0.01) upSamples.add(instantSpeed)
                    }
                    lastTxBytes = currentTxBytes
                }
                uploadJob.cancel()
                val finalUpBytes = TrafficStats.getTotalTxBytes() - initialTxBytes
                uploadSpeed = if (upSamples.isNotEmpty()) upSamples.average() else 0.0
                
                currentSpeedMbps = 0.0
                testPhase = "IDLE"
                lastTestDate = SimpleDateFormat("dd MMM yyyy, h:mm:ss a", Locale.getDefault()).format(Date())
                advancedInfo = getAdvancedInfo(downloadSpeed, uploadSpeed, finalDownBytes, finalUpBytes, pings)
                hasCompletedAtLeastOnce = true
                vibrateEffect()
            } catch (e: Exception) {
                Toast.makeText(context, "Test interrupted", Toast.LENGTH_SHORT).show()
            } finally {
                isTesting = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Mobile network", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground) },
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
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp)
        ) {
            item {
                val activeSimName = networkInfo.simInfos.find { it.subscriptionId == selectedSimId }?.displayName?.toString() ?: "Unknown"
                Text(
                    text = if (networkInfo.type == "Wi-Fi") "Wi-Fi Connected" else activeSimName,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (networkInfo.type == "Wi-Fi") ElectricCyan else MaterialTheme.colorScheme.outline,
                    letterSpacing = 2.sp
                )
            }

            item {
                ScientificSpeedometer(speed = if (isTesting) currentSpeedMbps else downloadSpeed)
            }

            item {
                // 15 SECOND PROGRESS LINES
                if (isTesting) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                        if (testPhase == "DOWN") {
                            Text("ANALYZING DOWNLOAD...", fontSize = 10.sp, color = ElectricCyan, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { downProgress },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                color = ElectricCyan,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                            )
                        } else if (testPhase == "UP") {
                            Text("ANALYZING UPLOAD...", fontSize = 10.sp, color = AmberWarning, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { upProgress },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                color = AmberWarning,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                            )
                        }
                    }
                }
            }

            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                    Surface(
                        onClick = { if (!isTesting) startRealTest() },
                        enabled = !isTesting,
                        color = if (isTesting) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(30.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(64.dp)
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), 
                                        Color.Transparent
                                    )
                                ),
                                shape = RoundedCornerShape(30.dp)
                            )
                            .clip(RoundedCornerShape(30.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isTesting) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = ElectricCyan, strokeWidth = 2.5.dp)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("PROBING NETWORK...", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("RUN SPEED TEST", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 1.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (networkInfo.type != "Wi-Fi" && networkInfo.simInfos.size > 1) {
                item {
                    SimSelector(
                        sims = networkInfo.simInfos,
                        activeDataId = networkInfo.activeDataSubscriptionId,
                        selectedId = selectedSimId,
                        onSelect = { id ->
                            if (id != networkInfo.activeDataSubscriptionId) {
                                try {
                                    val intent = Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                    Toast.makeText(context, "Please switch 'Mobile Data' to this SIM", Toast.LENGTH_LONG).show()
                                } catch (e: Exception) {
                                    context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                            selectedSimId = id
                        }
                    )
                }
            }

            if (hasCompletedAtLeastOnce) {
                item {
                    ResultGrid(downloadSpeed, uploadSpeed, pingMs)
                }
                item {
                    Text(
                        text = "Recorded: $lastTestDate",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
                item {
                    NetworkDetailsSection(networkInfo)
                }
                item {
                    AdvancedDetailsSection(advancedInfo)
                }
            }
        }
    }
}

@Composable
fun ScientificSpeedometer(speed: Double) {
    val animatedSpeed by animateFloatAsState(
        targetValue = speed.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "Speed"
    )
    val textMeasurer = rememberTextMeasurer()
    val onSurface = MaterialTheme.colorScheme.onSurface
    // Labels following Google-style exactly as requested (up to 100+)
    val scaleLabels = listOf("0", "1", "5", "10", "20", "50", "100")

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(260.dp)) {
        Canvas(modifier = Modifier.size(240.dp)) {
            val radius = size.minDimension / 2
            val currentAnimatedSpeed = animatedSpeed.toDouble()
            
            // Google-Style Mapping for 100+ scale
            fun getGoogleStyleNormalized(value: Double): Float {
                val v = value.coerceIn(0.0, 100.0)
                return when {
                    v <= 0 -> 0f
                    v <= 1 -> (v / 1.0 * 0.15).toFloat()
                    v <= 5 -> (0.15 + (v - 1) / 4.0 * 0.15).toFloat()
                    v <= 10 -> (0.30 + (v - 5) / 5.0 * 0.15).toFloat()
                    v <= 20 -> (0.45 + (v - 10) / 10.0 * 0.15).toFloat()
                    v <= 50 -> (0.60 + (v - 20) / 30.0 * 0.20).toFloat()
                    else -> (0.80 + (v - 50) / 50.0 * 0.20).toFloat()
                }
            }

            // 1. Scale Ticks
            for (i in 0..100) {
                val tickValue = i.toDouble() // 0 to 100
                val normalizedValue = getGoogleStyleNormalized(tickValue)
                val angle = 150f + (normalizedValue * 240f)
                val rad = Math.toRadians(angle.toDouble())
                
                val isMajor = tickValue == 0.0 || tickValue == 1.0 || tickValue == 5.0 || 
                             tickValue == 10.0 || tickValue == 20.0 || tickValue == 50.0 || tickValue == 100.0
                
                val tickLen = (if(isMajor) 14.dp else 6.dp).toPx()
                
                val start = Offset(
                    center.x + cos(rad).toFloat() * (radius - 2.dp.toPx()),
                    center.y + sin(rad).toFloat() * (radius - 2.dp.toPx())
                )
                val end = Offset(
                    center.x + cos(rad).toFloat() * (radius - 2.dp.toPx() - tickLen),
                    center.y + sin(rad).toFloat() * (radius - 2.dp.toPx() - tickLen)
                )
                
                drawLine(
                    color = onSurface.copy(alpha = if(isMajor) 0.8f else 0.2f),
                    start = start,
                    end = end,
                    strokeWidth = (if(isMajor) 2.5.dp else 1.dp).toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Draw Labels
            scaleLabels.forEach { label ->
                val targetValue = label.toDouble()
                val normalizedValue = getGoogleStyleNormalized(targetValue)
                val angle = 150f + (normalizedValue * 240f)
                val rad = Math.toRadians(angle.toDouble())
                
                val labelPos = radius - 35.dp.toPx()
                val lx = center.x + cos(rad).toFloat() * labelPos
                val ly = center.y + sin(rad).toFloat() * labelPos
                
                drawText(
                    textMeasurer = textMeasurer,
                    text = if(label == "100") "100+" else label,
                    topLeft = Offset(lx - 12.dp.toPx(), ly - 8.dp.toPx()),
                    style = TextStyle(color = onSurface.copy(alpha = 0.9f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
            }

            // 2. Progress Arc
            val progressNormalized = getGoogleStyleNormalized(currentAnimatedSpeed)
            
            drawArc(
                color = Color(0xFF00B0FF).copy(alpha = 0.1f),
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
            
            drawArc(
                color = Color(0xFF00B0FF),
                startAngle = 150f,
                sweepAngle = (progressNormalized * 240f).coerceIn(0f, 240f),
                useCenter = false,
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )
            
            // 3. Central Needle
            val needleAngle = 150f + (progressNormalized * 240f).coerceIn(0f, 240f)
            val needleRad = Math.toRadians(needleAngle.toDouble())
            val needleLen = radius - 15.dp.toPx()
            
            drawLine(
                color = onSurface,
                start = center,
                end = Offset(center.x + cos(needleRad).toFloat() * needleLen, center.y + sin(needleRad).toFloat() * needleLen),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            
            drawCircle(color = onSurface, radius = 6.dp.toPx())
            drawCircle(color = Color(0xFF00B0FF), radius = 3.dp.toPx())

            // 4. Convex Glass Reflection
            drawArc(
                brush = Brush.verticalGradient(listOf(onSurface.copy(alpha = 0.1f), Color.Transparent)),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                style = Stroke(width = 30.dp.toPx())
            )
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.offset(y = 50.dp)) {
            Text(
                text = String.format(Locale.getDefault(), "%.2f", animatedSpeed),
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                color = onSurface
            )
            Text(
                text = "Mbps",
                fontSize = 15.sp,
                color = onSurface.copy(alpha = 0.8f),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ResultGrid(down: Double, up: Double, ping: Int) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp), 
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ResultItem("${String.format(Locale.getDefault(), "%.2f", down)} Mbps", Icons.Default.FileDownload)
        Box(modifier = Modifier.width(1.dp).height(40.dp).background(onSurface.copy(alpha = 0.15f)))
        ResultItem(if (up > 0) "${String.format(Locale.getDefault(), "%.2f", up)} Mbps" else "--", Icons.Default.FileUpload)
        Box(modifier = Modifier.width(1.dp).height(40.dp).background(onSurface.copy(alpha = 0.15f)))
        ResultItem(if (ping > 0) "$ping ms" else "--", Icons.Default.WifiTethering)
    }
}

@Composable
fun ResultItem(value: String, icon: ImageVector) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontWeight = FontWeight.Bold, color = onSurface, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Icon(icon, contentDescription = null, tint = onSurface.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
    }
}

@Composable
fun SimSelector(sims: List<SubscriptionInfo>, activeDataId: Int, selectedId: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp) 
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .padding(4.dp)
    ) {
        sims.forEach { sim ->
            val isSelected = selectedId == sim.subscriptionId
            val isActiveData = activeDataId == sim.subscriptionId
            
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(sim.subscriptionId) },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isActiveData) {
                        Box(modifier = Modifier.size(6.dp).background(EmeraldSafe, CircleShape))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = sim.displayName.toString(),
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun NetworkDetailsSection(info: DetailedNetworkInfo) {
    Card( 
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            NetworkInfoRow("Network type:", info.type)
            NetworkInfoRow("Network operator:", info.operator)
            NetworkInfoRow("Signal strength:", info.signal)
            NetworkInfoRow("Bandwidth:", info.bandwidth + " Kbps")
            NetworkInfoRow("Network capacity:", info.capacity)
            NetworkInfoRow("MCC:", info.mcc)
            NetworkInfoRow("MNC:", info.mnc)
        }
    }
}

@Composable
fun NetworkInfoRow(label: String, value: String) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = onSurface.copy(alpha = 0.7f))
        Text(text = value, fontSize = 13.sp, color = onSurface, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AdvancedDetailsSection(info: AdvancedInfo) {
    var expanded by remember { mutableStateOf(false) }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        onClick = { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Analytics, contentDescription = null, tint = Color(0xFF00B0FF), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("ADVANCED METRICS", modifier = Modifier.weight(1f), fontWeight = FontWeight.Black, color = Color(0xFF00B0FF), letterSpacing = 1.sp, fontSize = 12.sp)
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
            } 
            
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdvancedRow("Download test total time", info.downTime)
                    AdvancedRow("Download test total traffic", info.downTraffic)
                    AdvancedRow("Upload test total time", info.upTime)
                    AdvancedRow("Upload test total traffic", info.upTraffic)
                    AdvancedRow("Transmitted (Device Total)", info.transmitted)
                    AdvancedRow("Received (Device Total)", info.received)
                    AdvancedRow("Min delay", info.minDelay)
                    AdvancedRow("Avg delay", info.avgDelay)
                    AdvancedRow("Max delay", info.maxDelay)
                }
            }
        }
    }
}

@Composable
fun AdvancedRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
        Text(value, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
    }
}

data class DetailedNetworkInfo(
    val type: String,
    val operator: String,
    val signal: String,
    val bandwidth: String,
    val capacity: String,
    val mcc: String,
    val mnc: String,
    val simInfos: List<SubscriptionInfo>,
    val activeDataSubscriptionId: Int
)

data class AdvancedInfo(
    val downTime: String,
    val downTraffic: String,
    val upTime: String,
    val upTraffic: String,
    val transmitted: String,
    val received: String,
    val minDelay: String,
    val avgDelay: String,
    val maxDelay: String
)

@SuppressLint("MissingPermission")
fun getDetailedNetworkInfo(context: Context): DetailedNetworkInfo {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    
    val activeNetwork = cm.activeNetwork
    val caps = cm.getNetworkCapabilities(activeNetwork)
    
    val bandwidth = caps?.linkDownstreamBandwidthKbps?.toString() ?: "0"
    val operator = tm.networkOperatorName ?: "Unknown"
    val operatorCode = tm.networkOperator ?: "000"
    val mcc = if (operatorCode.length >= 3) operatorCode.substring(0, 3) else "N/A"
    val mnc = if (operatorCode.length >= 3) operatorCode.substring(3) else "N/A"
    
    var type = "Unknown"
    var signal = "N/A"
    var capacity = "N/A"

    if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
        type = "Wi-Fi"
        val wifiInfo = wm.connectionInfo
        signal = "${wifiInfo.rssi} dBm"
        capacity = "${wifiInfo.linkSpeed} Mbps"
    } else if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) {
        type = "LTE / 5G"
        capacity = "${caps.linkDownstreamBandwidthKbps / 1000} Mbps"
        
        // Asli signal strength nikalne ki koshish (requires Location permission usually)
        try {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                val cellInfos = tm.allCellInfo
                if (!cellInfos.isNullOrEmpty()) {
                    for (info in cellInfos) {
                        if (info.isRegistered) {
                            when (info) {
                                is CellInfoLte -> signal = "${info.cellSignalStrength.dbm} dBm"
                                is CellInfoWcdma -> signal = "${info.cellSignalStrength.dbm} dBm"
                                is CellInfoGsm -> signal = "${info.cellSignalStrength.dbm} dBm"
                                // Add more as needed
                            }
                            break
                        }
                    }
                }
            }
        } catch (e: Exception) { signal = "Permission needed" }
    }

    val simInfos = try {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            sm.activeSubscriptionInfoList ?: emptyList()
        } else emptyList()
    } catch (e: Exception) { emptyList() }

    val activeDataSubId = SubscriptionManager.getDefaultDataSubscriptionId()

    return DetailedNetworkInfo(
        type = type,
        operator = operator,
        signal = signal, 
        bandwidth = bandwidth,
        capacity = capacity,
        mcc = mcc,
        mnc = mnc,
        simInfos = simInfos,
        activeDataSubscriptionId = activeDataSubId
    )
}

fun getAdvancedInfo(
    downMbps: Double = 0.0, 
    upMbps: Double = 0.0, 
    downBytes: Long = 0, 
    upBytes: Long = 0,
    pings: List<Long> = emptyList()
): AdvancedInfo {
    val locale = Locale.getDefault()
    return AdvancedInfo(
        downTime = if (downMbps > 0) "15.00 s" else "--",
        downTraffic = if (downBytes > 0) String.format(locale, "%.2f MB", downBytes / 1024.0 / 1024.0) else "--",
        upTime = if (upMbps > 0) "15.00 s" else "--",
        upTraffic = if (upBytes > 0) String.format(locale, "%.2f MB", upBytes / 1024.0 / 1024.0) else "--",
        transmitted = String.format(locale, "%.2f MB", TrafficStats.getTotalTxBytes() / 1024.0 / 1024.0),
        received = String.format(locale, "%.2f MB", TrafficStats.getTotalRxBytes() / 1024.0 / 1024.0),
        minDelay = if (pings.isNotEmpty()) "${pings.minOrNull()} ms" else "--",
        avgDelay = if (pings.isNotEmpty()) "${pings.average().toInt()} ms" else "--",
        maxDelay = if (pings.isNotEmpty()) "${pings.maxOrNull()} ms" else "--"
    )
}
