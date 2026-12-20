@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.scanner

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.domain.model.*
import com.rakshatrace.secure.features.scanner.viewmodel.*
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.ui.components.FancyRadarLoader

@Composable
fun AppAuditScreen(
    onBack: () -> Unit,
    onAppClick: (String) -> Unit,
    viewModel: AppAuditViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showSystem by remember { mutableStateOf(false) }
    var showUser by remember { mutableStateOf(true) }
    var sortBy by remember { mutableStateOf(AppSort.RISK) }

    LaunchedEffect(searchQuery, showSystem, showUser, sortBy) {
        if (uiState is AppAuditUiState.Success) {
            viewModel.applyFilters(searchQuery, showSystem, showUser, sortBy)
        }
    }

    // Auto-refresh permission & usage state when returning to screen
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refreshUsageStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("App Permission Check", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Spacer(modifier = Modifier.height(16.dp))

                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search by name or package...", color = MaterialTheme.colorScheme.outline) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                
                Row(
                    modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var selectedType by remember { mutableStateOf("ALL") }
                    
                    val filters = listOf("ALL", "USER", "SYSTEM", "SENSITIVE", "HIGH RISK")
                    
                    ScrollableTabRow(
                        selectedTabIndex = filters.indexOf(selectedType),
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                        edgePadding = 0.dp,
                        divider = {},
                        indicator = {}
                    ) {
                        filters.forEach { filter ->
                            FilterChip(
                                selected = selectedType == filter,
                                onClick = { 
                                    selectedType = filter
                                    when(filter) {
                                        "ALL" -> { showUser = true; showSystem = true }
                                        "USER" -> { showUser = true; showSystem = false }
                                        "SYSTEM" -> { showUser = false; showSystem = true }
                                        "SENSITIVE" -> { showUser = true; showSystem = true }
                                        "HIGH RISK" -> { showUser = true; showSystem = true }
                                    }
                                    viewModel.applyAdvancedFilters(searchQuery, showSystem, showUser, filter, sortBy)
                                },
                                label = { Text(filter, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.padding(horizontal = 4.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (filter == "HIGH RISK") RiskRed else MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = if (filter == "HIGH RISK") Color.White else MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.outline
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedType == filter,
                                    borderColor = Color.Transparent,
                                    selectedBorderColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }

            when (val state = uiState) {
                is AppAuditUiState.Loading -> {
                    FancyRadarLoader(
                        title = "RAKSHA AUDITOR",
                        subtitleList = listOf("Scanning signatures...", "Auditing sandboxes...", "Verifying certificates...", "Mapping exposures...")
                    )
                }
                is AppAuditUiState.Success -> {
                    if (state.apps.isEmpty()) {
                        EmptyAppsView()
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                Text(
                                    text = "Analyzing ${state.apps.size} applications for privacy risks.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            items(state.apps) { app ->
                                AppAuditListItem(app, viewModel) { onAppClick(app.packageName) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppAuditListItem(app: AppAuditDetails, viewModel: AppAuditViewModel, onClick: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var iconBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    
    LaunchedEffect(app.packageName) {
        iconBitmap = viewModel.getAppIcon(app.packageName)
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp).clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier.size(44.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = app.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(text = app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                
                val grantedCount = app.permissions.count { it.isGranted && it.riskLevel == Severity.HIGH }
                if (grantedCount > 0) {
                    Text(
                        text = "$grantedCount sensitive access granted",
                        color = if (grantedCount > 3) RiskRed else AmberWarning,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun EmptyAppsView() {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.SearchOff, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
        Text("No applications found.", color = MaterialTheme.colorScheme.outline)
    }
}
