@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.scanner

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.ui.components.FancyRadarLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

import android.widget.Toast

@Composable
fun SpyAppScannerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isScanning by remember { mutableStateOf(true) }
    var spyApps by remember { mutableStateOf<List<SpyAppInfo>>(emptyList()) }

    val refreshScanner = {
        isScanning = true
        // Launch a coroutine to scan
    }
    
    val scope = rememberCoroutineScope()

    LaunchedEffect(isScanning) {
        if (isScanning) {
            spyApps = scanForSpyApps(context)
            isScanning = false
        }
    }

    // Auto-refresh when returning to screen (e.g. after uninstalling a spy app)
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isScanning = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Spy App Scanner", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                actions = {
                    IconButton(onClick = { isScanning = true }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (isScanning) {
            FancyRadarLoader(
                title = "SCANNING FOR SPYWARE",
                subtitleList = listOf("Scanning hidden manifests...", "Checking entry points...", "Detecting icon-less services...")
            )
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
            ) {
                item {
                    SpyAppScannerHero(spyApps.size)
                }

                if (spyApps.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(top = 64.dp), contentAlignment = Alignment.Center) {
                            Text("No hidden spy apps found.", color = EmeraldSafe, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    item {
                        Text("DETECTED SPY APPS", style = MaterialTheme.typography.labelMedium, color = RiskRed, letterSpacing = 1.sp)
                    }
                    items(spyApps) { app ->
                        SpyAppCard(app) {
                            // On interaction, rescanning might be needed if uninstalled
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpyAppScannerHero(count: Int) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = if (count > 0) RiskRed.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = if (count > 0) Icons.Default.VisibilityOff else Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = if (count > 0) RiskRed else EmeraldSafe,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (count > 0) "$count SPY APPS DETECTED" else "SYSTEM CLEAN",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (count > 0) RiskRed else EmeraldSafe
            )
            Text(
                text = "Spy apps run without an icon and are often used for spying or data theft.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun SpyAppCard(app: SpyAppInfo, onAction: () -> Unit) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.QuestionMark, contentDescription = null, tint = RiskRed)
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = app.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = app.packageName, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                Spacer(modifier = Modifier.height(16.dp))
                
                DetailRow("Version", app.version)
                DetailRow("Installed", app.installDate)
                DetailRow("Risk Reason", app.reason, RiskRed)
                
                Spacer(modifier = Modifier.height(20.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { 
                            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", app.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text("APP INFO", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    }

                    Button(
                        onClick = { 
                            Toast.makeText(context, "Opening System Uninstaller...", Toast.LENGTH_SHORT).show()
                            val uri = Uri.fromParts("package", app.packageName, null)
                            val intent = Intent(Intent.ACTION_DELETE, uri).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = RiskRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("UNINSTALL", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = "$label: ", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
        Text(text = value, fontSize = 12.sp, color = color, fontWeight = FontWeight.Medium)
    }
}

data class SpyAppInfo(
    val name: String, 
    val packageName: String, 
    val reason: String, 
    val icon: Bitmap?, 
    val version: String, 
    val installDate: String
)

suspend fun scanForSpyApps(context: Context): List<SpyAppInfo> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
    val spyList = mutableListOf<SpyAppInfo>()
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    for (app in installedApps) {
        // Skip system apps
        if ((app.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue

        val launchIntent = pm.getLaunchIntentForPackage(app.packageName)
        if (launchIntent == null) {
            val packageInfo = pm.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            val permissions = packageInfo.requestedPermissions
            
            val dangerousPerms = listOf(
                "android.permission.READ_SMS",
                "android.permission.RECORD_AUDIO",
                "android.permission.CAMERA",
                "android.permission.ACCESS_FINE_LOCATION"
            )

            val hasDangerous = permissions?.any { it in dangerousPerms } ?: false
            if (hasDangerous) {
                val icon = try { pm.getApplicationIcon(app).toBitmap() } catch (e: Exception) { null }
                val installDate = sdf.format(Date(pm.getPackageInfo(app.packageName, 0).firstInstallTime))
                
                spyList.add(SpyAppInfo(
                    name = pm.getApplicationLabel(app).toString(),
                    packageName = app.packageName,
                    reason = "App is hidden from launcher but has sensitive permissions.",
                    icon = icon,
                    version = pm.getPackageInfo(app.packageName, 0).versionName ?: "Unknown",
                    installDate = installDate
                ))
            }
        }
    }
    spyList
}
