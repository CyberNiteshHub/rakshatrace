@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.scanner

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.features.scanner.viewmodel.*
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.ui.components.FancyRadarLoader
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.luminance

@Composable
fun PrivacyDashboardScreen(
    onBack: () -> Unit,
    viewModel: AppAuditViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val timeFilter by viewModel.selectedTimeFilter.collectAsState()
    val isUsageGranted by viewModel.isUsageAccessGranted.collectAsState()

    // Re-check permission when screen resumes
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
                title = { }, 
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = uiState) {
                is AppAuditUiState.Loading -> {
                    FancyRadarLoader(
                        title = "PRIVACY AUDIT",
                        subtitleList = listOf("Mapping permissions...", "Checking background access...", "Analyzing data flow...")
                    )
                }
                is AppAuditUiState.Success -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (!isUsageGranted) {
                            UsagePermissionCard(
                                onGrant = { viewModel.requestUsageAccess(context) }
                            )
                        }
                        
                        PrivacyDashboardContent(state.apps, timeFilter, isUsageGranted) { 
                            viewModel.setTimeFilter(it) 
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UsagePermissionCard(onGrant: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AmberWarning.copy(alpha = 0.1f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, AmberWarning.copy(alpha = 0.3f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Real-time Audit Disabled", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                Text("Grant 'Usage Access' to see which apps actually accessed your data.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            TextButton(onClick = onGrant) {
                Text("ENABLE", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun PrivacyDashboardContent(
    apps: List<com.rakshatrace.secure.domain.model.AppAuditDetails>, 
    currentFilter: String,
    isUsageActive: Boolean,
    onFilterChange: (String) -> Unit
) {
    // 1. Calculate REAL stats for all categories
    val categories = listOf(
        PermissionStat("Location", Icons.Default.LocationOn, 0, ElectricCyan, "LOCATION"),
        PermissionStat("Camera", Icons.Default.Videocam, 0, RiskRed, "CAMERA"),
        PermissionStat("Microphone", Icons.Default.Mic, 0, AmberWarning, "MICROPHONE"),
        PermissionStat("Files", Icons.Default.Folder, 0, Color(0xFFBB86FC), "FILES"),
        PermissionStat("Music and Audio", Icons.Default.MusicNote, 0, Color(0xFF03DAC5), "MUSIC AND AUDIO"),
        PermissionStat("Nearby devices", Icons.Default.DevicesOther, 0, Color(0xFFF48FB1), "NEARBY DEVICES"),
        PermissionStat("Phone", Icons.Default.Phone, 0, Color(0xFF90CAF9), "PHONE"),
        PermissionStat("Photos and Videos", Icons.Default.PhotoLibrary, 0, Color(0xFFCE93D8), "PHOTOS AND VIDEOS"),
        PermissionStat("SMS", Icons.Default.Sms, 0, Color(0xFFFFF59D), "SMS"),
        PermissionStat("Calendar", Icons.Default.CalendarToday, 0, Color(0xFFA5D6A7), "CALENDAR"),
        PermissionStat("Call logs", Icons.Default.History, 0, Color(0xFFFFCC80), "CALL LOGS"),
        PermissionStat("Contacts", Icons.Default.Contacts, 0, EmeraldSafe, "CONTACTS")
    )

    // Fill counts based on real granted permissions
    val fullStats = categories.map { cat ->
        val count = apps.count { app -> 
            app.permissions.any { perm ->
                perm.isGranted && (
                    perm.category.equals(cat.tag, ignoreCase = true) ||
                    perm.category.equals(cat.label, ignoreCase = true) ||
                    perm.name.uppercase().contains(cat.tag.replace(" ", "_")) ||
                    (cat.tag == "FILES" && (perm.category == "PHOTOS AND VIDEOS" || perm.category == "MUSIC AND AUDIO" || perm.name.uppercase().contains("STORAGE")))
                )
            } 
        }
        cat.copy(count = count)
    }.filter { it.count > 0 }.sortedByDescending { it.count }

    // 2. Logic for Top 3 + Other
    val outlineColor = MaterialTheme.colorScheme.outline
    val displayStats = remember(fullStats, outlineColor) {
        if (fullStats.size <= 4) fullStats
        else {
            val top3 = fullStats.take(3)
            val othersCount = fullStats.drop(3).sumOf { it.count }
            top3 + PermissionStat("Other", Icons.Default.MoreHoriz, othersCount, outlineColor, "OTHER")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 40.dp)
    ) {
        item {
            Text(
                text = "Privacy dashboard",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        item {
            Text(
                text = if (isUsageActive) "Active permission usage" else "App permissions",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricCyan,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                TimeFilterChip("24 HOURS", currentFilter == "24 HOURS") { onFilterChange("24 HOURS") }
                Spacer(modifier = Modifier.width(12.dp))
                TimeFilterChip("7 DAYS", currentFilter == "7 DAYS") { onFilterChange("7 DAYS") }
            }
        }

        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                QuantumPrivacyRing2(displayStats, currentFilter)
            }
            Spacer(modifier = Modifier.height(48.dp))
        }

        items(fullStats) { stat ->
            PermissionUsageItem(stat, isUsageActive)
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun QuantumPrivacyRing2(stats: List<PermissionStat>, filterText: String) {
    val totalUsage = stats.sumOf { it.count }.coerceAtLeast(1)
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val onSurface = MaterialTheme.colorScheme.onSurface
    
    val infiniteTransition = rememberInfiniteTransition(label = "Pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse),
        label = "Pulse"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
        // Outer Glow based on top category
        if (stats.isNotEmpty() && !isLight) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(stats[0].color.copy(alpha = 0.1f * pulseAlpha), Color.Transparent)),
                    radius = size.minDimension / 1.4f
                )
            }
        }

        Canvas(modifier = Modifier.size(220.dp)) {
            val strokeWidth = 10.dp.toPx()
            val radius = size.minDimension / 2
            val innerCircleColor = onSurface.copy(alpha = 0.05f)
            
            var startAngle = -90f
            stats.forEach { stat ->
                val sweepAngle = (stat.count.toFloat() / totalUsage) * 360f
                
                // Main Segments
                drawArc(
                    color = stat.color,
                    startAngle = startAngle + 2f,
                    sweepAngle = sweepAngle - 4f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                
                // Add a "Digital Joint" at start of each segment
                val radStart = Math.toRadians(startAngle.toDouble())
                drawCircle(
                    color = stat.color,
                    radius = 2.dp.toPx(),
                    center = Offset(center.x + cos(radStart).toFloat() * radius, center.y + sin(radStart).toFloat() * radius)
                )

                startAngle += sweepAngle
            }
            
            // Subtle inner tech circle
            drawCircle(
                color = innerCircleColor,
                radius = radius - 20.dp.toPx(),
                style = Stroke(width = 0.5.dp.toPx())
            )
        }

        // Labels with connecting lines
        stats.forEachIndexed { index, stat ->
            val totalBefore = stats.take(index).sumOf { it.count }
            val angle = -90f + ((totalBefore + stat.count / 2f) / totalUsage) * 360f
            
            if (stat.count > 0 && (index < 3 || stat.label == "Other")) {
                LabelWithLine(stat.label, angle, stat.color)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (filterText == "24 HOURS") "Past\n24 hours" else "Past\n7 days",
                textAlign = TextAlign.Center,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun BoxScope.LabelWithLine(text: String, angleDeg: Float, color: Color) {
    val rad = Math.toRadians(angleDeg.toDouble())
    val dist = 140.dp
    
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .offset(
                x = (dist.value * cos(rad)).dp,
                y = (dist.value * sin(rad)).dp
            )
    ) {
        Column(horizontalAlignment = if (cos(rad) > 0) Alignment.Start else Alignment.End) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Box(modifier = Modifier.width(20.dp).height(1.dp).background(color.copy(alpha = 0.5f)))
        }
    }
}

@Composable
fun TimeFilterChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (isSelected) ElectricCyan.copy(alpha = 0.1f) else Color.Transparent,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) ElectricCyan.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
        modifier = Modifier.wrapContentSize()
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) ElectricCyan else MaterialTheme.colorScheme.outline,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun PermissionUsageItem(stat: PermissionStat, isUsageActive: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(stat.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(20.dp))
        Column {
            Text(text = stat.label, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Normal)
            Text(
                text = if (isUsageActive) "Active in ${stat.count} apps" else "Granted to ${stat.count} apps",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

data class PermissionStat(
    val label: String, 
    val icon: ImageVector, 
    val count: Int, 
    val color: Color,
    val tag: String
)
