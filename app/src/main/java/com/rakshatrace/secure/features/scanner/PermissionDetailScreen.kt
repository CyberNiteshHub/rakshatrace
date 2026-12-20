@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.scanner

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.domain.model.AppAuditDetails
import com.rakshatrace.secure.features.scanner.viewmodel.*
import com.rakshatrace.secure.ui.components.FancyRadarLoader
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents

@Composable
fun PermissionDetailScreen(
    groupName: String,
    onBack: () -> Unit,
    viewModel: AppAuditViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Ensure all apps (both user & system) are loaded instantly for category audit
    LaunchedEffect(groupName) {
        viewModel.applyAdvancedFilters("", showSystem = true, showUser = true, "ALL", AppSort.NAME)
    }

    // Auto-refresh on return from App Info settings
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refreshUsageStatus()
                viewModel.applyAdvancedFilters("", showSystem = true, showUser = true, "ALL", AppSort.NAME)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(groupName, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
                        Text("Permission Usage Audit", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is AppAuditUiState.Loading -> {
                FancyRadarLoader(
                    title = "PERMISSION AUDIT",
                    subtitleList = listOf("Auditing access logs...", "Identifying allowed apps...", "Checking security sandbox...")
                )
            }
            is AppAuditUiState.Success -> {
                val matchesCategory = { permCategory: String, permName: String ->
                    val upperCategory = permCategory.uppercase()
                    val upperName = permName.uppercase()
                    val upperGroup = groupName.uppercase()

                    upperCategory == upperGroup ||
                    upperName.contains(upperGroup.replace(" ", "_")) ||
                    (upperGroup == "CONTACTS" && upperName.contains("CONTACT")) ||
                    (upperGroup == "CALENDAR" && upperName.contains("CALENDAR")) ||
                    (upperGroup == "CALL LOGS" && upperName.contains("CALL_LOG")) ||
                    (upperGroup == "CAMERA" && upperName.contains("CAMERA")) ||
                    (upperGroup == "FILES" && (upperName.contains("STORAGE") || upperName.contains("MEDIA"))) ||
                    (upperGroup == "LOCATION" && upperName.contains("LOCATION")) ||
                    (upperGroup == "MICROPHONE" && upperName.contains("RECORD_AUDIO")) ||
                    (upperGroup == "SMS" && upperName.contains("SMS")) ||
                    (upperGroup == "PHONE" && upperName.contains("PHONE")) ||
                    (upperGroup == "NOTIFICATIONS" && upperName.contains("NOTIFICATION")) ||
                    (upperGroup == "PHYSICAL ACTIVITY" && (upperName.contains("ACTIVITY") || upperName.contains("STEP")))
                }

                val appsWithPermission = state.apps.filter { app ->
                    app.permissions.any { matchesCategory(it.category, it.name) }
                }

                val allowed = appsWithPermission.filter { app -> 
                    app.permissions.any { matchesCategory(it.category, it.name) && it.isGranted }
                }
                val denied = appsWithPermission.filter { app -> 
                    app.permissions.any { matchesCategory(it.category, it.name) && !it.isGranted }
                }

                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Category Overview", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                    Text("${allowed.size} allowed • ${denied.size} restricted", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                }
                                Surface(
                                    color = ElectricCyan.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = "${appsWithPermission.size} TOTAL APPS",
                                        color = ElectricCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("ALLOWED APPS (${allowed.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldSafe, letterSpacing = 1.sp)
                    }

                    if (allowed.isEmpty()) {
                        item { Text("No apps currently have this permission granted.", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp) }
                    } else {
                        items(allowed) { app ->
                            PermissionAppItem(app = app, isGranted = true, onManage = {
                                RakshaIntents.openSpecificAppScanner(context, app.packageName)
                            })
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("RESTRICTED / NOT GRANTED (${denied.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline, letterSpacing = 1.sp)
                    }

                    if (denied.isEmpty()) {
                        item { Text("All apps that requested this permission have it granted.", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp) }
                    } else {
                        items(denied) { app ->
                            PermissionAppItem(app = app, isGranted = false, onManage = {
                                RakshaIntents.openSpecificAppScanner(context, app.packageName)
                            })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionAppItem(app: AppAuditDetails, isGranted: Boolean, onManage: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                } else {
                    Icon(Icons.Default.Apps, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.name,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isSystemApp) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "SYSTEM",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (app.isSystemApp) "System Application" else "User Installed Application",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isGranted) {
                    Text("GRANTED", fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = EmeraldSafe)
                } else {
                    Text("DENIED", fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = RiskRed)
                }
                
                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onManage,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Manage Permission / App Info",
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
