@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.domain.model.AppAuditDetails
import com.rakshatrace.secure.domain.model.Severity
import com.rakshatrace.secure.features.scanner.viewmodel.AppAuditViewModel
import com.rakshatrace.secure.features.scanner.viewmodel.AppAuditUiState
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AppDetailsScreen(
    packageName: String,
    onBack: () -> Unit,
    viewModel: AppAuditViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    
    val app = (uiState as? AppAuditUiState.Success)
        ?.apps?.find { it.packageName == packageName }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("App Privacy Audit", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (app == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    AppInfoHero(app)
                }

                item {
                    RiskSummaryCard(app)
                }

                item {
                    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                    Button(
                        onClick = { RakshaIntents.openSpecificAppScanner(context, app.packageName) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RiskRed.copy(alpha = if (isLight) 0.12f else 0.1f),
                            contentColor = RiskRed
                        )
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = RiskRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("MANAGE PERMISSIONS", fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    Text(
                        "GRANTED SENSITIVE ACCESS", 
                        style = MaterialTheme.typography.labelMedium, 
                        fontWeight = FontWeight.Bold, 
                        color = ElectricCyan,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                val granted = app.permissions.filter { it.isGranted && it.riskLevel == Severity.HIGH }
                if (granted.isEmpty()) {
                    item { 
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
                        ) {
                            Text(
                                "No sensitive permissions currently granted.", 
                                color = MaterialTheme.colorScheme.outline, 
                                fontSize = 13.sp,
                                modifier = Modifier.padding(16.dp)
                            ) 
                        }
                    }
                } else {
                    items(granted) { perm ->
                        PermissionRow(perm.category, perm.name, true)
                    }
                }

                item {
                    Text(
                        "OTHER REQUESTED PERMISSIONS", 
                        style = MaterialTheme.typography.labelMedium, 
                        fontWeight = FontWeight.Bold, 
                        color = MaterialTheme.colorScheme.outline,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }

                val requested = app.permissions.filter { !it.isGranted && it.riskLevel == Severity.HIGH }
                if (requested.isEmpty()) {
                    item { 
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
                        ) {
                            Text(
                                "No other high-risk permissions requested.", 
                                color = MaterialTheme.colorScheme.outline, 
                                fontSize = 13.sp,
                                modifier = Modifier.padding(16.dp)
                            ) 
                        }
                    }
                } else {
                    items(requested) { perm ->
                        PermissionRow(perm.category, perm.name, false)
                    }
                }
                
                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }
    }
}

@Composable
fun AppInfoHero(app: AppAuditDetails) {
    val installDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(app.firstInstallTime))
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)) else null
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(ElectricCyan.copy(alpha = 0.1f), RoundedCornerShape(20.dp)), 
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(40.dp))
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = app.name, 
                style = MaterialTheme.typography.headlineSmall, 
                fontWeight = FontWeight.Bold, 
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = app.packageName, 
                style = MaterialTheme.typography.labelSmall, 
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "Installed: $installDate", 
                    fontSize = 11.sp, 
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun RiskSummaryCard(app: AppAuditDetails) {
    val color = when(app.riskLevel) {
        Severity.CRITICAL, Severity.HIGH -> RiskRed
        Severity.MEDIUM -> AmberWarning
        else -> EmeraldSafe
    }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = if (isLight) 0.08f else 0.05f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
        border = if (!isLight) {
            CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(color.copy(alpha = 0.3f)))
        } else null
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    "RISK RATING: ${app.riskLevel.name}", 
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold, 
                    color = color,
                    letterSpacing = 1.sp
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = app.riskReason, 
                style = MaterialTheme.typography.bodyMedium, 
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "This rating is calculated based on the combination of granted sensitive permissions and app behavior patterns.", 
                fontSize = 11.sp, 
                color = MaterialTheme.colorScheme.outline,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun PermissionRow(category: String, name: String, isGranted: Boolean) {
    val statusColor = if (isGranted) RiskRed else MaterialTheme.colorScheme.outline
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)) else null
    ) {
        Row(
            modifier = Modifier.padding(16.dp), 
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = category, 
                    fontWeight = FontWeight.Bold, 
                    color = if (isGranted) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant, 
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = name.split(".").last(), 
                    style = MaterialTheme.typography.bodySmall, 
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                color = statusColor.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isGranted) "GRANTED" else "NOT GRANTED", 
                    fontWeight = FontWeight.ExtraBold, 
                    fontSize = 9.sp, 
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
