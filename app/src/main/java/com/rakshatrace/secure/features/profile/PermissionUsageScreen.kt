@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.profile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.core.content.ContextCompat
import com.rakshatrace.secure.ui.theme.*

@Composable
fun PermissionUsageScreen(onBack: () -> Unit) {
    val myPerms = remember {
        mutableStateListOf(
            MyPermission("Camera", "Used for scanning QR codes and links locally.", Manifest.permission.CAMERA),
            MyPermission("Microphone", "Used for Cam & Mic Guard live detection.", Manifest.permission.RECORD_AUDIO),
            MyPermission("SMS Access", "Required for SMS Fraud Protection to scan for scams.", Manifest.permission.READ_SMS),
            MyPermission("Location", "Needed to analyze Wi-Fi security and network safety.", Manifest.permission.ACCESS_FINE_LOCATION),
            MyPermission("Phone Details", "Used to audit device hardware integrity and ID.", Manifest.permission.READ_PHONE_STATE)
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(MyPermission("Notifications", "Used for real-time security alerts.", Manifest.permission.POST_NOTIFICATIONS))
                add(MyPermission("Nearby Devices", "Required for advanced Wi-Fi scanning on Android 13+.", Manifest.permission.NEARBY_WIFI_DEVICES))
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MyPermission("Usage Access", "Required for App Locker and Privacy Dashboard.", "android.permission.PACKAGE_USAGE_STATS"))
            }
            add(MyPermission("Display Over Apps", "Required to show the App Lock screen.", "android.permission.SYSTEM_ALERT_WINDOW"))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("App Data Transparency", fontWeight = FontWeight.Bold) },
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
            modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
        ) {
            item {
                Text("RakshaTrace Privacy Commitment", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                Text("We only request permissions essential for your protection. All analysis happens on-device.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
            }

            myPerms.forEach { perm ->
                item {
                    PermissionInfoCard(perm)
                }
            }
        }
    }
}

@Composable
fun PermissionInfoCard(perm: MyPermission) {
    val context = LocalContext.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val isGranted = if (perm.name == "Display Over Apps") {
        android.provider.Settings.canDrawOverlays(context)
    } else if (perm.name == "Usage Access") {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        val mode = appOps.checkOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        mode == android.app.AppOpsManager.MODE_ALLOWED
    } else {
        ContextCompat.checkSelfPermission(context, perm.manifestName) == PackageManager.PERMISSION_GRANTED
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).background(if (isGranted) EmeraldSafe.copy(alpha = 0.1f) else AmberWarning.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Default.VerifiedUser else Icons.Default.Security, 
                    contentDescription = null, 
                    tint = if (isGranted) EmeraldSafe else AmberWarning,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(perm.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(perm.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            }
            Text(
                if (isGranted) "GRANTED" else "NOT GRANTED",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isGranted) EmeraldSafe else AmberWarning
            )
        }
    }
}

data class MyPermission(val name: String, val description: String, val manifestName: String)
