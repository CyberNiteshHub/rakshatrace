@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*
import kotlinx.coroutines.launch
import com.rakshatrace.secure.ui.components.FancyRadarLoader

@Composable
fun ScamAnalyzerScreen(onBack: () -> Unit) {
    var messageText by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<ScamResult?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Fraud Message Analyzer", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (isScanning) {
            FancyRadarLoader(
                title = "SCAM SCANNING",
                subtitleList = listOf("Analyzing linguistics...", "Checking phishing patterns...", "Heuristic audit active...")
            )
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .padding(24.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Analyze Message", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                            placeholder = { Text("Paste suspicious content here...", color = MaterialTheme.colorScheme.outline) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { 
                                isScanning = true
                                scope.launch {
                                    kotlinx.coroutines.delay(1500)
                                    result = analyzeMessageOffline(messageText)
                                    isScanning = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            enabled = messageText.length > 10
                        ) {
                            Text("DETECT SCAM PATTERNS", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                result?.let {
                    ScamResultCard(it)
                }
            }
        }
    }
}

@Composable
fun ScamResultCard(result: ScamResult) {
    val statusColor = when (result.riskLevel) {
        ScamRisk.LOW -> EmeraldSafe
        ScamRisk.MEDIUM -> AmberWarning
        ScamRisk.HIGH -> RiskRed
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (result.riskLevel == ScamRisk.LOW) Icons.Default.VerifiedUser else Icons.Default.GppMaybe,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(text = "Risk: ${result.riskLevel.name}", fontWeight = FontWeight.ExtraBold, color = statusColor, fontSize = 20.sp)
                    Text(text = "Heuristic Linguistic Analysis", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            result.flags.forEach { flag ->
                Row(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("⚠️", fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = flag, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(statusColor.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Text(text = result.advice, fontSize = 14.sp, color = statusColor, fontWeight = FontWeight.Medium)
            }
        }
    }
}

fun analyzeMessageOffline(text: String): ScamResult {
    val lower = text.lowercase()
    val flags = mutableListOf<String>()
    var risk = 0

    val otpWords = listOf("otp", "one time password", "verification code")
    if (otpWords.any { lower.contains(it) }) {
        flags.add("OTP language detected. Never share OTPs.")
        risk += 40
    }

    if (lower.contains("immediately") || lower.contains("urgent") || lower.contains("suspended")) {
        flags.add("Artificial urgency detected.")
        risk += 20
    }

    val riskLevel = when {
        risk >= 60 -> ScamRisk.HIGH
        risk >= 20 -> ScamRisk.MEDIUM
        else -> ScamRisk.LOW
    }

    return ScamResult(
        riskLevel = riskLevel,
        flags = flags.ifEmpty { listOf("No obvious patterns detected.") },
        advice = when (riskLevel) {
            ScamRisk.HIGH -> "High probability of a scam. Do not act on this message."
            ScamRisk.MEDIUM -> "Caution advised. Verify the sender."
            ScamRisk.LOW -> "Appears safe, but stay alert."
        }
    )
}

data class ScamResult(val riskLevel: ScamRisk, val flags: List<String>, val advice: String)
enum class ScamRisk { LOW, MEDIUM, HIGH }
