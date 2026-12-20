@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.protect

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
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
import com.rakshatrace.secure.security.SecurityEngine
import com.rakshatrace.secure.domain.model.AppAuditDetails
import com.rakshatrace.secure.domain.model.Severity
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents
import com.rakshatrace.secure.ui.components.FancyRadarLoader
import kotlinx.coroutines.launch

@Composable
fun AppWatchScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val engine = remember { SecurityEngine(context) }
    var allHighRiskApps by remember { mutableStateOf<List<AppAuditDetails>>(emptyList()) }
    var filteredApps by remember { mutableStateOf<List<AppAuditDetails>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf("ALL") }

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        isLoading = true
        kotlinx.coroutines.delay(1500)
        allHighRiskApps = engine.getDetailedAppList()
            .filter { it.riskLevel == Severity.CRITICAL || it.riskLevel == Severity.HIGH }
        filteredApps = allHighRiskApps
        isLoading = false
    }

    // Auto-refresh when returning from Settings or uninstalling apps
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    allHighRiskApps = engine.getDetailedAppList()
                        .filter { it.riskLevel == Severity.CRITICAL || it.riskLevel == Severity.HIGH }
                    filteredApps = when(selectedFilter) {
                        "CRITICAL" -> allHighRiskApps.filter { it.riskLevel == Severity.CRITICAL }
                        "HIGH" -> allHighRiskApps.filter { it.riskLevel == Severity.HIGH }
                        else -> allHighRiskApps
                    }
                    isLoading = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(selectedFilter) {
        filteredApps = when(selectedFilter) {
            "CRITICAL" -> allHighRiskApps.filter { it.riskLevel == Severity.CRITICAL }
            "HIGH" -> allHighRiskApps.filter { it.riskLevel == Severity.HIGH }
            else -> allHighRiskApps
        }
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("App Watch", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (isLoading) {
            FancyRadarLoader(
                title = "APP WATCHER",
                subtitleList = listOf("Monitoring runtime threats...", "Analyzing app signatures...", "Checking for side-loads...")
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
            ) {
                item {
                    AppWatchSummary(allHighRiskApps.size)
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ALL", "CRITICAL", "HIGH").forEach { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (filter == "CRITICAL") RiskRed else ElectricCyan,
                                    selectedLabelColor = Color.Black
                                )
                            )
                        }
                    }
                }

                if (filteredApps.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            Text("No apps matching this filter.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(filteredApps) { app ->
                        HighRiskAppItem(app) {
                            RakshaIntents.openSpecificAppScanner(context, app.packageName)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppWatchSummary(count: Int) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (count > 0) RiskRed.copy(alpha = 0.1f) else EmeraldSafe.copy(alpha = 0.1f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp)
    ) {
        Row(modifier = Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (count > 0) Icons.Default.Warning else Icons.Default.Info,
                contentDescription = null,
                tint = if (count > 0) RiskRed else EmeraldSafe,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = if (count > 0) "Risk Detected" else "System Clear",
                    fontWeight = FontWeight.Bold,
                    color = if (count > 0) RiskRed else EmeraldSafe
                )
                Text(
                    text = if (count > 0) "$count apps require your attention." else "All apps are within safety limits.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HighRiskAppItem(app: AppAuditDetails, onFix: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(app.name.firstOrNull()?.toString() ?: "?", color = ElectricCyan, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(app.packageName, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                }
                Text(
                    text = app.riskLevel.name,
                    color = if (app.riskLevel == Severity.CRITICAL) RiskRed else AmberWarning,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(app.riskReason, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onFix,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = RiskRed.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Build, contentDescription = null, tint = RiskRed, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("FIX PERMISSIONS", color = RiskRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
