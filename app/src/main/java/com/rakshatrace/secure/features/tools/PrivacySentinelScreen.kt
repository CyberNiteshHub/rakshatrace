@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.tools

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.text.format.DateUtils
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.rakshatrace.secure.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PrivacySentinelScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var accessLogs by remember { mutableStateOf<List<PrivacyAccessLog>>(emptyList()) }
    var isChecking by remember { mutableStateOf(true) }
    var isUsageGranted by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        isUsageGranted = mode == AppOpsManager.MODE_ALLOWED
        
        if (isUsageGranted) {
            accessLogs = getPrivacyAccessLogs(context)
        }
        isChecking = false
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Privacy Sentinel", fontWeight = FontWeight.Bold) },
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
            item {
                SentinelHero()
            }

            if (!isUsageGranted) {
                item {
                    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AmberWarning.copy(alpha = 0.1f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AmberWarning.copy(alpha = 0.3f))
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = AmberWarning)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Real-time Tracking Disabled", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                            }
                            Text(
                                "Grant 'Usage Access' to allow Privacy Sentinel to track when apps use your sensors.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                            Button(
                                onClick = {
                                    val intent = Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan)
                            ) {
                                Text("ENABLE NOW", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item {
                Text("RECENT SENSOR ACCESS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan, letterSpacing = 1.sp)
            }

            if (accessLogs.isEmpty() && !isChecking) {
                item {
                    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
                    ) {
                        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldSafe)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("No suspicious sensor activity detected in last 24h.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                items(accessLogs) { log ->
                    AccessLogCard(log)
                }
            }
        }
    }
}

@Composable
fun SentinelHero() {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, Brush.verticalGradient(listOf(ElectricCyan.copy(alpha = 0.2f), Color.Transparent))) else null
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Outer Pulse
                val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                val scale by infiniteTransition.animateFloat(
                    initialValue = 1f, targetValue = 1.2f,
                    animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "scale"
                )
                Box(
                    modifier = Modifier.size(80.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                        .background(ElectricCyan.copy(alpha = 0.1f), CircleShape)
                )
                Icon(Icons.Default.Security, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(48.dp))
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text("Privacy Sentinel Pro", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "Actively monitoring real-time Camera and Microphone access by installed applications.",
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun AccessLogCard(log: PrivacyAccessLog) {
    val isVeryRecent = log.timestampMillis > (System.currentTimeMillis() - 600000) // Last 10 mins
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, if (isVeryRecent) RiskRed.copy(alpha = 0.2f) else Color.Transparent) else null
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (log.type == "CAMERA") RiskRed.copy(alpha = 0.1f) else ElectricCyan.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                if (log.icon != null) {
                    Image(bitmap = log.icon.asImageBitmap(), contentDescription = null, modifier = Modifier.size(32.dp))
                } else {
                    Icon(
                        imageVector = if (log.type == "CAMERA") Icons.Default.CameraAlt else Icons.Default.Mic,
                        contentDescription = null,
                        tint = if (log.type == "CAMERA") RiskRed else ElectricCyan
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = log.appName, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                    if (isVeryRecent) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.size(6.dp).background(RiskRed, CircleShape))
                        Text(" LIVE", color = RiskRed, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
                Text(text = log.packageName, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                Text(
                    text = "Accessed ${log.timeAgo}",
                    fontSize = 11.sp,
                    color = if (isVeryRecent) RiskRed else AmberWarning,
                    fontWeight = FontWeight.Medium
                )
            }
            Icon(
                imageVector = if (log.type == "CAMERA") Icons.Default.Videocam else Icons.Default.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

data class PrivacyAccessLog(
    val appName: String, 
    val packageName: String, 
    val type: String, 
    val timeAgo: String,
    val timestampMillis: Long,
    val icon: Bitmap?
)

suspend fun getPrivacyAccessLogs(context: Context): List<PrivacyAccessLog> = withContext(Dispatchers.IO) {
    val logs = mutableListOf<PrivacyAccessLog>()
    val pm = context.packageManager
    
    // Fallback logic using UsageStats + Permissions for reliability across all devices
    val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
    val endTime = System.currentTimeMillis()
    val startTime = endTime - (24 * 60 * 60 * 1000L) // Last 24 hours
    
    val usageStats = usageStatsManager.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_BEST, startTime, endTime) ?: emptyList()
    
    usageStats.forEach { stat ->
        val pkgName = stat.packageName
        try {
            val pkgInfo = pm.getPackageInfo(pkgName, PackageManager.GET_PERMISSIONS)
            val appInfo = pkgInfo.applicationInfo
            
            if (appInfo != null && (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0) {
                val hasCamera = pkgInfo.requestedPermissions?.contains(android.Manifest.permission.CAMERA) == true
                val hasMic = pkgInfo.requestedPermissions?.contains(android.Manifest.permission.RECORD_AUDIO) == true
                
                if (hasCamera || hasMic) {
                    val lastAccess = stat.lastTimeUsed
                    if (lastAccess > 0) {
                        val timeAgo = DateUtils.getRelativeTimeSpanString(
                            lastAccess, 
                            System.currentTimeMillis(), 
                            DateUtils.MINUTE_IN_MILLIS
                        ).toString()

                        val icon = try { pm.getApplicationIcon(appInfo).toBitmap() } catch (_: Exception) { null }

                        if (hasCamera) {
                            logs.add(PrivacyAccessLog(
                                appName = pm.getApplicationLabel(appInfo).toString(),
                                packageName = pkgName,
                                type = "CAMERA",
                                timeAgo = timeAgo,
                                timestampMillis = lastAccess,
                                icon = icon
                            ))
                        }
                        if (hasMic) {
                            logs.add(PrivacyAccessLog(
                                appName = pm.getApplicationLabel(appInfo).toString(),
                                packageName = pkgName,
                                type = "MIC",
                                timeAgo = timeAgo,
                                timestampMillis = lastAccess,
                                icon = icon
                            ))
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // App uninstalled or not found
        }
    }
    
    logs.distinctBy { it.packageName + it.type }.sortedByDescending { it.timestampMillis }.take(40)
}
