package com.rakshatrace.secure.features.scan

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.domain.model.*
import com.rakshatrace.secure.features.scan.viewmodel.ScanViewModel
import com.rakshatrace.secure.features.scan.viewmodel.ScanUiState
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents
import com.rakshatrace.secure.utils.RakshaLog
import com.rakshatrace.secure.ui.components.FancyRadarLoader
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartScanScreen(
    onBack: () -> Unit,
    onNavigateToAppAudit: () -> Unit = {},
    viewModel: ScanViewModel = viewModel()
) {
    val scanState by viewModel.scanState.collectAsState()

    LaunchedEffect(Unit) {
        if (scanState is ScanUiState.Idle) {
            viewModel.startScan()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Security Analysis", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (val state = scanState) {
                is ScanUiState.Idle, is ScanUiState.Scanning -> {
                    val phase = (state as? ScanUiState.Scanning)?.phase ?: "Starting Engine..."
                    ScanningView(phase)
                }
                is ScanUiState.Completed -> {
                    ScanResultsView(state.result, onNavigateToAppAudit)
                }
            }
        }
    }
}

@Composable
fun ScanningView(phase: String) {
    FancyRadarLoader(
        title = "SCANNING SYSTEM",
        subtitleList = listOf(phase, "Analyzing security posture...", "Checking sandbox integrity...")
    )
}

@Composable
fun ScanResultsView(result: DetailedSecurityResult, onNavigateToAppAudit: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            ResultHeader(result.overallScore)
        }
        
        item {
            Text("Security Insights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        }

        items(result.findings) { finding ->
            FindingItem(finding, onNavigateToAppAudit)
        }
    }
}

@Composable
fun ResultHeader(score: Int) {
    val scoreColor = getScoreColor(score)
    val statusText = getStatusText(score)
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
        border = if (!isLight) {
            androidx.compose.foundation.BorderStroke(1.dp, scoreColor.copy(alpha = 0.15f))
        } else null
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "SECURITY POSTURE", 
                    fontSize = 11.sp, 
                    fontWeight = FontWeight.Bold, 
                    color = MaterialTheme.colorScheme.outline, 
                    letterSpacing = 2.sp
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                
                HolographicScoreRing(score = score, scoreColor = scoreColor)
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // Styled Status Badge
                Surface(
                    color = scoreColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, scoreColor.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(8.dp).background(scoreColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = statusText.uppercase(),
                            style = TextStyle(
                                color = scoreColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                letterSpacing = 1.sp
                            )
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "Based on ${if (score >= 80) "healthy" else "concerning"} hardware and app integrity signals.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun HolographicScoreRing(score: Int, scoreColor: Color) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
        label = "ScoreAnim"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "HologramPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Pulse"
    )

    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(240.dp)) {
        // 1. Ambient Glow Removed for Ultra-Clean look

        Canvas(modifier = Modifier.size(200.dp)) {
            val radius = size.minDimension / 2
            val strokeWidth = 10.dp.toPx()
            
            // 2. Outer Technical Border
            drawCircle(
                color = scoreColor.copy(alpha = 0.05f),
                radius = radius,
                style = Stroke(width = 0.5.dp.toPx())
            )

            // 3. Segmented Binary Bars
            val segmentCount = 60
            val sweepPerSegment = 360f / segmentCount
            val activeSegments = (animatedScore / 100f * segmentCount).toInt()

            for (i in 0 until segmentCount) {
                val startAngle = -90f + (i * sweepPerSegment)
                val isActive = i < activeSegments
                val barColor = if (isActive) scoreColor else onSurface.copy(alpha = 0.05f)
                
                drawArc(
                    color = barColor,
                    startAngle = startAngle + 1.5f,
                    sweepAngle = sweepPerSegment - 3f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                
                if (isActive && i == activeSegments - 1) {
                    drawArc(
                        color = barColor.copy(alpha = pulseAlpha),
                        startAngle = startAngle + 1.5f,
                        sweepAngle = sweepPerSegment - 3f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth * 1.5f, cap = StrokeCap.Butt)
                    )
                }
            }

            // 4. Inner Circuit Detail
            drawCircle(
                color = onSurface.copy(alpha = 0.03f),
                radius = radius - 30.dp.toPx(),
                style = Stroke(width = 0.5.dp.toPx())
            )
        }

        // 5. Central Score Core
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(onSurface.copy(alpha = 0.02f), CircleShape)
                .border(1.dp, onSurface.copy(alpha = 0.05f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$animatedScore",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black,
                    color = onSurface,
                    letterSpacing = (-2).sp
                )
                Text(
                    text = "SAFE CORE",
                    style = MaterialTheme.typography.labelSmall,
                    color = scoreColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}

@Composable
fun FindingItem(finding: SecurityFinding, onNavigateToAppAudit: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    
    Card(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp),
        border = if (!isLight) {
            androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
        } else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = getFindingIcon(finding.severity),
                    contentDescription = null,
                    tint = getSeverityColor(finding.severity),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = finding.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = finding.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
            }
            
            if (expanded) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                Spacer(modifier = Modifier.height(16.dp))
                
                Text("Why it matters:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                Text(text = finding.whyItMatters, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text("Recommendation:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = EmeraldSafe)
                Text(text = finding.recommendation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (!finding.isSafe) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { 
                            RakshaLog.d("SecurityFix", "Applying fix for: ${finding.id}")
                            when(finding.id) {
                                "dev_options", "usb_debugging", "mock_location" -> RakshaIntents.openDevOptions(context)
                                "screen_lock" -> RakshaIntents.openSecuritySettings(context)
                                "unknown_sources" -> RakshaIntents.openAppSettings(context)
                                "app_risk" -> onNavigateToAppAudit()
                                "privacy_camera", "privacy_location" -> RakshaIntents.openPrivacySettings(context)
                                "vpn_status" -> RakshaIntents.openVpnSettings(context)
                                "accessibility_risk" -> context.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                                "find_my_device" -> RakshaIntents.openSecuritySettings(context)
                                else -> {
                                    RakshaLog.i("SecurityFix", "Generic fix triggered.")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = getSeverityColor(finding.severity),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("FIX THIS ISSUE", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

private fun getScoreColor(score: Int) = when {
    score >= 80 -> EmeraldSafe
    score >= 50 -> AmberWarning
    else -> RiskRed
}

private fun getStatusText(score: Int) = when {
    score >= 90 -> "Optimal"
    score >= 80 -> "Secure"
    score >= 60 -> "Review Needed"
    else -> "Critical Action"
}

private fun getSeverityColor(severity: Severity) = when (severity) {
    Severity.CRITICAL -> RiskRed
    Severity.HIGH -> RiskRed
    Severity.MEDIUM -> AmberWarning
    Severity.LOW -> ElectricCyan
    Severity.INFO -> EmeraldSafe
}

private fun getFindingIcon(severity: Severity) = when (severity) {
    Severity.CRITICAL -> Icons.Default.GppBad
    Severity.HIGH -> Icons.Default.Error
    Severity.MEDIUM -> Icons.Default.Warning
    Severity.LOW -> Icons.Default.Info
    Severity.INFO -> Icons.Default.CheckCircle
}
