@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.features.scanner.viewmodel.*
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.domain.model.AppAuditDetails
import com.rakshatrace.secure.ui.components.FancyRadarLoader

@Composable
fun PermissionDetailScreen(
    groupName: String,
    onBack: () -> Unit,
    viewModel: AppAuditViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(groupName, fontWeight = FontWeight.Bold) },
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
                    subtitleList = listOf("Analyzing access logs...", "Identifying allowed apps...", "Checking security sandbox...")
                )
            }
            is AppAuditUiState.Success -> {
                val appsWithPermission = state.apps.filter { app ->
                    app.permissions.any { it.category == groupName }
                }

                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
                ) {
                    val allowed = appsWithPermission.filter { app -> 
                        app.permissions.any { it.category == groupName && it.isGranted }
                    }
                    val denied = appsWithPermission.filter { app -> 
                        app.permissions.any { it.category == groupName && !it.isGranted }
                    }

                    item {
                        Text("ALLOWED APPS (${allowed.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldSafe, letterSpacing = 1.sp)
                    }

                    if (allowed.isEmpty()) {
                        item { Text("No apps currently have this permission.", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp) }
                    } else {
                        items(allowed) { app ->
                            PermissionAppItem(app, true)
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("NOT ALLOWED (${denied.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline, letterSpacing = 1.sp)
                    }

                    if (denied.isEmpty()) {
                        item { Text("All apps that requested this permission have it granted.", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp) }
                    } else {
                        items(denied) { app ->
                            PermissionAppItem(app, false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionAppItem(app: AppAuditDetails, isGranted: Boolean) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Apps, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = app.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Text(text = app.packageName, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
            }
            if (isGranted) {
                Text("GRANTED", fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = EmeraldSafe)
            } else {
                Text("DENIED", fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = RiskRed)
            }
        }
    }
}
