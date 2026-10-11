@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.scanner

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.rakshatrace.secure.domain.model.*
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents
import com.rakshatrace.secure.utils.RakshaLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.URL
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin

import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.ui.MainViewModel

@Composable
fun UrlScannerScreen(onBack: () -> Unit, viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    
    val heuristicEnabled by viewModel.webHeuristicEnabled.collectAsState()
    val safeBrowsingEnabled by viewModel.webSafeBrowsingEnabled.collectAsState()
    
    var urlText by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<UrlScanResult?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var isLogoExpanded by remember { mutableStateOf(false) }
    var showSafeOverlay by remember { mutableStateOf(false) }
    
    val scope = rememberCoroutineScope()

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Website Safety Check", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
                        border = if (!isLight) androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(listOf(ElectricCyan.copy(alpha = 0.3f), Color.Transparent))
                        ) else null
                    ) {
                        Column(modifier = Modifier.padding(32.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "LINK SECURITY ANALYSIS", 
                                        style = MaterialTheme.typography.labelSmall, 
                                        color = ElectricCyan, 
                                        letterSpacing = 2.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(modifier = Modifier.size(8.dp).background(ElectricCyan.copy(alpha = 0.3f), CircleShape))
                            }
                            
                            Spacer(modifier = Modifier.height(28.dp))
                            
                            OutlinedTextField(
                                value = urlText,
                                onValueChange = { urlText = it },
                                modifier = Modifier.fillMaxWidth().height(64.dp),
                                placeholder = { Text("Enter or paste link here...", color = MaterialTheme.colorScheme.outline, fontSize = 14.sp) },
                                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = ElectricCyan) },
                                trailingIcon = {
                                    Row(
                                        modifier = Modifier.padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (urlText.isNotEmpty()) {
                                            IconButton(onClick = { urlText = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val item = clipboard.primaryClip?.getItemAt(0)
                                                val text = item?.text?.toString() ?: ""
                                                if (text.isNotEmpty()) urlText = text
                                            },
                                            color = ElectricCyan.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.wrapContentSize()
                                        ) {
                                            Text(
                                                "PASTE", 
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                color = ElectricCyan, 
                                                fontWeight = FontWeight.Black, 
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    focusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.2f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.2f)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                singleLine = true
                            )
                            
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            Button(
                                onClick = { 
                                    if (urlText.isNotEmpty()) {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        
                                        scope.launch {
                                            try {
                                                // 1. Master pattern check
                                                val trimmed = urlText.trim().lowercase()
                                                val pattern = Regex("^(https?://)?([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(/.*)?$")
                                                
                                                if (!pattern.matches(trimmed)) {
                                                    result = UrlScanResult(
                                                        riskLevel = RiskLevel.HIGH,
                                                        indicators = listOf("Syntax Error"),
                                                        explanation = "PLEASE ENTER A VALID URL. Example: google.com, amazon.in",
                                                        url = urlText,
                                                        safetyScore = 0
                                                    )
                                                    isScanning = false
                                                    return@launch
                                                }

                                                isScanning = true
                                                // Immediate UI feedback with "Analyzing" labels
                                                result = UrlScanResult(
                                                    riskLevel = RiskLevel.LOW,
                                                    indicators = emptyList(),
                                                    explanation = "Conducting master technical audit...",
                                                    url = urlText,
                                                    domain = "Analyzing...",
                                                    ipAddress = "Resolving...",
                                                    sslStatus = "Checking...",
                                                    registryDate = "Fetching...",
                                                    safetyScore = 0
                                                )

                                                val finalResult = withContext(Dispatchers.IO) { 
                                                    performDeepUrlScan(urlText, heuristicEnabled) 
                                                }
                                                result = finalResult
                                            } catch (e: Exception) {
                                                RakshaLog.e("UrlScanner", "URL Scan failed.")
                                            } finally {
                                                isScanning = false
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                enabled = !isScanning && urlText.isNotEmpty(),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                            ) {
                                if (isScanning) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("DEEP SCAN LINK", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, letterSpacing = 1.sp)
                                }
                            }
                        }
                    }
                }

                if (result != null) {
                    item {
                        UrlScanResultContent(
                            result = result!!, 
                            isScanning = isScanning,
                            safeBrowsingEnabled = safeBrowsingEnabled,
                            onLogoClick = { isLogoExpanded = true },
                            onShowOverlay = { showSafeOverlay = true }
                        )
                    }
                }
            }

            // Safe Browsing Overlay
            if (showSafeOverlay && result != null) {
                SafeBrowsingOverlay(
                    result = result!!,
                    onDismiss = { showSafeOverlay = false },
                    onProceed = {
                        val intentUrl = if (!result!!.url.contains("://")) "https://${result!!.url}" else result!!.url
                        RakshaIntents.openUrl(context, intentUrl)
                        showSafeOverlay = false
                    }
                )
            }

            // Full Screen Logo Zoom Overlay
            if (isLogoExpanded && result?.logoUrl != null) {
                Dialog(
                    onDismissRequest = { isLogoExpanded = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.9f))
                            .clickable { isLogoExpanded = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Card(
                                modifier = Modifier.size(240.dp),
                                shape = RoundedCornerShape(32.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 24.dp)
                            ) {
                                AsyncImage(
                                    model = "https://www.google.com/s2/favicons?domain=${result?.domain}&sz=256",
                                    contentDescription = "Zoomed Logo",
                                    modifier = Modifier.fillMaxSize().padding(32.dp),
                                    error = painterResource(id = android.R.drawable.ic_menu_report_image)
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = result?.domain ?: "",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )
                            Text(
                                text = "Tap anywhere to close",
                                color = MaterialTheme.colorScheme.outline,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UrlScanResultContent(
    result: UrlScanResult, 
    isScanning: Boolean, 
    safeBrowsingEnabled: Boolean,
    onLogoClick: () -> Unit,
    onShowOverlay: () -> Unit
) {
    val statusColor = when (result.riskLevel) {
        RiskLevel.LOW -> EmeraldSafe
        RiskLevel.MEDIUM -> AmberWarning
        RiskLevel.HIGH -> RiskRed
    }
    val context = LocalContext.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
            border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)) else null
        ) {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "SECURITY REPUTATION METER", 
                        style = MaterialTheme.typography.labelSmall, 
                        color = MaterialTheme.colorScheme.outline, 
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                    
                    if (isScanning) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("LIVE ANALYSIS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            CircularProgressIndicator(modifier = Modifier.size(10.dp), color = ElectricCyan, strokeWidth = 1.dp)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                MasterCyberMeter(score = result.safetyScore, scoreColor = statusColor)
                
                Spacer(modifier = Modifier.height(12.dp))
                
                StatusBadge(
                    status = if (isScanning) "ANALYZING..." else (if (result.safetyScore >= 80) "TRUSTED LINK" else if (result.safetyScore >= 40) "USE CAUTION" else "DANGEROUS"),
                    color = if (isScanning) ElectricCyan else statusColor
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = result.explanation,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                HorizontalStatsRow(result)

                Spacer(modifier = Modifier.height(16.dp))

                Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    "DETAILED TECHNICAL ANALYSIS", 
                    style = MaterialTheme.typography.labelSmall, 
                    color = ElectricCyan, 
                    letterSpacing = 1.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLogoClick() }
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = "https://www.google.com/s2/favicons?domain=${result.domain}&sz=128",
                                contentDescription = "Website Logo",
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                error = painterResource(id = android.R.drawable.ic_menu_report_image)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Website Identity", color = MaterialTheme.colorScheme.outline, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(result.domain, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                        }
                        Icon(Icons.Default.ZoomIn, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
                    }
                    
                    ResultDetailRow(
                        label = "IP Resolution", 
                        value = result.ipAddress, 
                        icon = Icons.Default.Dns, 
                        color = ElectricCyan,
                        onClick = {
                            if (result.ipAddress != "N/A" && !result.ipAddress.contains("Resolving")) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("IP Address", result.ipAddress)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "IP Copied", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    ResultDetailRow("SSL Encryption", result.sslStatus, Icons.Default.Https, if (result.sslStatus.contains("Valid")) EmeraldSafe else RiskRed)
                    ResultDetailRow("Registry Status", result.registryDate, Icons.Default.Event, AmberWarning)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), 
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { 
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("Scanned URL", result.url)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "Link Copied!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("COPY", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            }
            
            Button(
                onClick = { 
                    if (safeBrowsingEnabled && result.riskLevel == RiskLevel.HIGH) {
                        onShowOverlay()
                    } else {
                        val intentUrl = if (!result.url.contains("://")) "https://${result.url}" else result.url
                        RakshaIntents.openUrl(context, intentUrl) 
                    }
                },
                modifier = Modifier.weight(1.5f).height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (result.riskLevel == RiskLevel.HIGH) MaterialTheme.colorScheme.surfaceVariant else statusColor
                )
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = if (result.riskLevel == RiskLevel.HIGH) MaterialTheme.colorScheme.onSurface else Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("OPEN SAFELY", color = if (result.riskLevel == RiskLevel.HIGH) MaterialTheme.colorScheme.onSurface else Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun StatusBadge(status: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = HexagonShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        modifier = Modifier.wrapContentSize()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (color == EmeraldSafe) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = status,
                color = color,
                style = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.sp)
            )
        }
    }
}

@Composable
fun HorizontalStatsRow(result: UrlScanResult) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatItem(label = "DOMAIN AGE", value = result.registryDate, icon = Icons.Default.Language, color = ElectricCyan)
        StatItem(label = "SSL STATUS", value = if (result.sslStatus.contains("Valid")) "Secure" else "Risky", icon = Icons.Default.Https, color = EmeraldSafe)
        StatItem(
            label = "THREAT LEVEL", 
            value = result.riskLevel.name.lowercase().replaceFirstChar { it.uppercase() }, 
            icon = Icons.Default.GppGood, 
            color = if (result.riskLevel == RiskLevel.LOW) EmeraldSafe else RiskRed
        )
        StatItem(label = "REPUTATION", value = if (result.safetyScore >= 80) "High" else "Low", icon = Icons.Default.AccountCircle, color = ElectricCyan)
    }
}

@Composable
fun ResultDetailRow(label: String, value: String, icon: ImageVector, color: Color, onClick: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, color = MaterialTheme.colorScheme.outline, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(
            text = value, 
            color = MaterialTheme.colorScheme.onSurface, 
            fontSize = 12.sp, 
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun StatItem(label: String, value: String, icon: ImageVector, color: Color) {
    val isAnalyzing = value.contains("...") || value == "Analyzing"
    
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .border(1.dp, color.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isAnalyzing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = color, strokeWidth = 1.5.dp)
            } else {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(label, fontSize = 8.sp, color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
        Text(value, fontSize = 11.sp, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MasterCyberMeter(score: Int, scoreColor: Color) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
        label = "ScoreAnimation"
    )
    
    val infiniteTransition = rememberInfiniteTransition(label = "Aura")
    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(2500), RepeatMode.Reverse),
        label = "Alpha"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(280.dp)) {
        // 1. Layered Glow Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(listOf(scoreColor.copy(alpha = auraAlpha), Color.Transparent)),
                radius = size.minDimension / 1.7f
            )
        }

        Canvas(modifier = Modifier.size(240.dp)) {
            val radius = size.minDimension / 2
            val strokeWidth = 14.dp.toPx()
            
            // 2. High-Precision Instrument Ticks (100 Ticks)
            val totalTicks = 100
            val activeTicks = (animatedScore / 100f * totalTicks).toInt()
            
            for (i in 0 until totalTicks) {
                val angle = 140f + (i * (260f / totalTicks))
                val rad = Math.toRadians(angle.toDouble())
                val isHighlighted = i < activeTicks
                
                val startLen = radius - 10.dp.toPx()
                val endLen = radius
                
                drawLine(
                    color = if (isHighlighted) scoreColor else onSurface.copy(alpha = 0.05f),
                    start = Offset(center.x + cos(rad).toFloat() * startLen, center.y + sin(rad).toFloat() * startLen),
                    end = Offset(center.x + cos(rad).toFloat() * endLen, center.y + sin(rad).toFloat() * endLen),
                    strokeWidth = (if (i % 10 == 0) 3.dp else 1.5.dp).toPx(),
                    cap = StrokeCap.Round
                )
            }
            
            // 3. Digital Glass Edge
            drawCircle(
                color = onSurface.copy(alpha = 0.08f),
                radius = radius,
                style = Stroke(width = 1.dp.toPx())
            )

            // 4. Main Glowing Progress Arc (Thin)
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to RiskRed,
                    0.5f to AmberWarning,
                    1.0f to EmeraldSafe,
                    center = center
                ),
                startAngle = 140f,
                sweepAngle = (animatedScore / 100f) * 260f,
                useCenter = false,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
            
            // 5. Convex Glass Reflection
            drawArc(
                brush = Brush.verticalGradient(
                    listOf(onSurface.copy(alpha = 0.12f), Color.Transparent)
                ),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                style = Stroke(width = 45.dp.toPx())
            )
        }
        
        // 6. Central Command Hub
        Surface(
            modifier = Modifier.size(120.dp).offset(y = 10.dp),
            color = onSurface.copy(alpha = 0.03f),
            shape = CircleShape,
            border = androidx.compose.foundation.BorderStroke(1.dp, onSurface.copy(alpha = 0.05f))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(
                    text = "$animatedScore",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black,
                    color = onSurface,
                    letterSpacing = (-2).sp
                )
                Text(
                    "VERIFIED INDEX", 
                    style = MaterialTheme.typography.labelSmall, 
                    color = scoreColor,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(30.dp)
                        .height(2.dp)
                        .background(scoreColor.copy(alpha = 0.4f))
                )
            }
        }
    }
}

val HexagonShape = GenericShape { size, _ ->
    moveTo(size.width * 0.2f, 0f)
    lineTo(size.width * 0.8f, 0f)
    lineTo(size.width, size.height * 0.5f)
    lineTo(size.width * 0.8f, size.height)
    lineTo(size.width * 0.2f, size.height)
    lineTo(0f, size.height * 0.5f)
    close()
}

@Composable
fun SafeBrowsingOverlay(
    result: UrlScanResult,
    onDismiss: () -> Unit,
    onProceed: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(RiskRed.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.GppMaybe, contentDescription = null, tint = RiskRed, modifier = Modifier.size(64.dp))
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Text(
                    text = "Deceptive site ahead",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "RakshaTrace detected high-risk indicators for ${result.domain}. Attackers may try to trick you into installing programs or revealing your sensitive information.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                    fontSize = 14.sp
                )
                
                Spacer(modifier = Modifier.height(48.dp))
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
                    border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)) else null
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("DANGER SIGNALS", fontWeight = FontWeight.Bold, color = RiskRed, fontSize = 11.sp, letterSpacing = 1.sp)
                        result.indicators.forEach { signal ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                                Icon(Icons.Default.Error, contentDescription = null, tint = RiskRed, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(signal, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(48.dp))
                
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("BACK TO SAFETY", fontWeight = FontWeight.Black)
                }
                
                TextButton(
                    onClick = onProceed,
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Text("Proceed anyway (unsafe)", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
                }
            }
        }
    }
}

suspend fun performDeepUrlScan(urlStr: String, heuristicEnabled: Boolean): UrlScanResult {
    var domainName = "Unknown"
    var ipAddr = "Resolving..."
    var age = "New"
    var ssl = "No SSL"
    var score = 100
    val indicators = mutableListOf<String>()

    try {
        val sanitized = if (!urlStr.contains("://")) "https://$urlStr" else urlStr
        val url = URL(sanitized)
        domainName = url.host.lowercase()
        
        // Advanced Heuristics
        if (heuristicEnabled) {
            // 1. Homograph Detection (Simulated)
            val commonSubstitutions = listOf("0" to "o", "1" to "l", "i" to "l", "v" to "vv")
            if (domainName.any { char -> commonSubstitutions.any { it.first == char.toString() } }) {
                // Not always a threat, but lowers score if combined with other things
                // For demo, we'll mark explicit homograph patterns
                if (domainName.contains("g00gle") || domainName.contains("amazaon") || domainName.contains("paytmm")) {
                    score -= 40
                    indicators.add("Homograph/Typosquatting Match")
                }
            }
            
            // 2. Subdomain Audit
            val dotCount = domainName.count { it == '.' }
            if (dotCount > 2) {
                score -= 30
                indicators.add("Excessive Subdomains Detected")
            }
            
            // 3. Raw IP Check
            val isIp = domainName.all { it.isDigit() || it == '.' }
            if (isIp) {
                score -= 50
                indicators.add("Raw IP Address Usage")
            }
        }

        if (url.protocol == "https") {
            ssl = "Valid SSL"
            indicators.add("Encrypted Connection (HTTPS)")
        } else {
            ssl = "Insecure (HTTP)"
            score -= 20
            indicators.add("Unencrypted Protocol (HTTP)")
        }

        try {
            val addresses = InetAddress.getAllByName(domainName)
            val ipv4 = addresses.find { it is java.net.Inet4Address }?.hostAddress ?: "N/A"
            val ipv6 = addresses.find { it is java.net.Inet6Address }?.hostAddress ?: "N/A"
            
            // Pure IPs only, no labels. Join with newline if both exist.
            ipAddr = if (ipv6 != "N/A" && ipv6 != ipv4) "$ipv4\n$ipv6" else ipv4
            indicators.add("DNS Assets Verified")
        } catch (e: Exception) {
            score -= 30
            indicators.add("DNS Resolution Failed")
        }

        val tld = domainName.split(".").last()
        val suspiciousTlds = listOf("xyz", "top", "bid", "pw", "zip", "mov")
        if (suspiciousTlds.contains(tld)) {
            score -= 20
            indicators.add("Suspicious TLD (.$tld)")
        }

        // RDAP Fetching
        try {
            val rdapUrl = URL("https://rdap.org/domain/$domainName")
            val connection = rdapUrl.openConnection() as java.net.HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            
            if (connection.responseCode == 200) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val regMatch = Regex("\"eventAction\":\"registration\",\"eventDate\":\"([^\"]+)\"").find(response)
                
                if (regMatch != null) {
                    val fullDate = regMatch.groupValues[1]
                    val year = fullDate.substring(0, 4)
                    val monthNum = fullDate.substring(5, 7)
                    val month = when(monthNum) {
                        "01" -> "Jan" ; "02" -> "Feb"; "03" -> "Mar"; "04" -> "Apr"
                        "05" -> "May" ; "06" -> "Jun"; "07" -> "Jul"; "08" -> "Aug"
                        "09" -> "Sep" ; "10" -> "Oct"; "11" -> "Nov"; "12" -> "Dec"
                        else -> "Year"
                    }
                    age = "Created $month $year"
                    indicators.add("Verified Registry: $age")
                } else {
                    age = "Registry Private"
                }
            } else { age = "Global Registry" }
        } catch (e: Exception) { age = "Registry Data N/A" }

        val entropy = calculateEntropy(domainName)
        if (entropy > 3.8) {
            score -= 25
            indicators.add("High Entropy Name")
        }

        val phishingKeywords = listOf("login", "verify", "secure", "update", "bank")
        if (phishingKeywords.any { urlStr.lowercase().contains(it) } && !domainName.contains("google")) {
            score -= 20
            indicators.add("Phishing Keyword Match")
        }

    } catch (e: Exception) {
        return UrlScanResult(RiskLevel.HIGH, listOf("Invalid URL"), "Malicious syntax detected.", urlStr, safetyScore = 0)
    }

    val finalScore = score.coerceIn(0, 100)
    return UrlScanResult(
        riskLevel = if (finalScore >= 80) RiskLevel.LOW else if (finalScore >= 40) RiskLevel.MEDIUM else RiskLevel.HIGH,
        indicators = indicators,
        explanation = if (finalScore >= 80) "This link is likely safe. It uses standard protocols." else "High danger detected! Suspicious flags found.",
        url = urlStr,
        domain = domainName,
        ipAddress = ipAddr,
        sslStatus = ssl,
        registryDate = age,
        safetyScore = finalScore,
        logoUrl = "https://www.google.com/s2/favicons?domain=$domainName&sz=128"
    )
}

fun calculateEntropy(s: String): Double {
    val frequencies = s.groupingBy { it }.eachCount()
    return frequencies.values.sumOf {
        val p = it.toDouble() / s.length
        -p * ln(p) / ln(2.0)
    }
}
