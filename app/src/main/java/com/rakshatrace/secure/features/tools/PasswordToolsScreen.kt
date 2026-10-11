@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.tools

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.math.pow
import kotlin.math.log2

import com.rakshatrace.secure.ui.MainViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PasswordToolsScreen(onBack: () -> Unit, viewModel: MainViewModel = viewModel()) {
    var password by remember { mutableStateOf("") }
    var passLength by remember { mutableFloatStateOf(16f) }
    var includeSymbols by remember { mutableStateOf(true) }
    var includeNumbers by remember { mutableStateOf(true) }
    var generatedPassword by remember { mutableStateOf(generateRandomPassword(16, true, true)) }
    var passwordHistory by remember { mutableStateOf<List<String>>(emptyList()) }
    
    // Shutter States
    var isGeneratorExpanded by remember { mutableStateOf(false) }
    var isScannerExpanded by remember { mutableStateOf(false) }
    
    // Live update when settings change
    LaunchedEffect(passLength, includeSymbols, includeNumbers) {
        generatedPassword = generateRandomPassword(passLength.toInt(), includeSymbols, includeNumbers)
    }

    var isBreachScanning by remember { mutableStateOf(false) }
    var breachResult by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Password Security Hub", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground) },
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
            modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp)
        ) {
            item {
                SectionHeader(
                    title = "Password Power Check", 
                    icon = Icons.Default.VerifiedUser,
                    isExpandable = false // Always open
                )
                Spacer(modifier = Modifier.height(12.dp))
                PasswordCrystalCard {
                    Column(modifier = Modifier.padding(20.dp)) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Analyze custom password...", color = MaterialTheme.colorScheme.outline) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = ElectricCyan
                            ),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        if (password.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(24.dp))
                            AdvancedStrengthIndicator(password)
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Strong Password Creator", 
                    icon = Icons.Default.Key,
                    isExpandable = true,
                    isExpanded = isGeneratorExpanded,
                    onToggle = { isGeneratorExpanded = !isGeneratorExpanded }
                )
                
                AnimatedVisibility(
                    visible = isGeneratorExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        PasswordCrystalCard {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                                        .padding(vertical = 24.dp, horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = generatedPassword, 
                                        style = MaterialTheme.typography.headlineSmall, 
                                        color = ElectricCyan, 
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 2.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(28.dp))
                                
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("LENGTH: ${passLength.toInt()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                Slider(
                                    value = passLength,
                                    onValueChange = { passLength = it },
                                    valueRange = 8f..32f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = ElectricCyan, 
                                        activeTrackColor = ElectricCyan,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                                    )
                                )
                                
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Checkbox(checked = includeSymbols, onCheckedChange = { includeSymbols = it }, colors = CheckboxDefaults.colors(checkedColor = ElectricCyan))
                                    Text("Symbols", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Spacer(modifier = Modifier.width(20.dp))
                                    Checkbox(checked = includeNumbers, onCheckedChange = { includeNumbers = it }, colors = CheckboxDefaults.colors(checkedColor = ElectricCyan))
                                    Text("Numbers", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }

                                Spacer(modifier = Modifier.height(28.dp))
                                
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Button(
                                        onClick = { 
                                            generatedPassword = generateRandomPassword(passLength.toInt(), includeSymbols, includeNumbers)
                                            passwordHistory = (listOf(generatedPassword) + passwordHistory).take(3)
                                        },
                                        modifier = Modifier.weight(1f).height(54.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan.copy(alpha = 0.15f), contentColor = ElectricCyan),
                                        shape = RoundedCornerShape(16.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.4f))
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("REGENERATE", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { clipboardManager.setText(AnnotatedString(generatedPassword)) },
                                        modifier = Modifier.weight(1f).height(54.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("COPY", color = Color.Black, fontWeight = FontWeight.Black)
                                    }
                                }

                                if (passwordHistory.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Text("RECENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    passwordHistory.forEach { hist ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f), RoundedCornerShape(8.dp))
                                                .clickable { clipboardManager.setText(AnnotatedString(hist)) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(hist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Data Leak Scanner", 
                    icon = Icons.Default.Radar,
                    isExpandable = true,
                    isExpanded = isScannerExpanded,
                    onToggle = { isScannerExpanded = !isScannerExpanded }
                )
                
                AnimatedVisibility(
                    visible = isScannerExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        PasswordCrystalCard(glowColor = if(breachResult?.contains("SAFE") == false && breachResult != null) RiskRed else ElectricCyan) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (breachResult == null) Icons.Default.ShieldMoon else Icons.Default.OpenInBrowser,
                                        contentDescription = null, 
                                        tint = if (breachResult == null) ElectricCyan.copy(alpha = 0.6f) else EmeraldSafe,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Deep Identity Audit", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                                        Text(
                                            text = if (isBreachScanning) "Preparing external scan..." else breachResult ?: "Check global compromise databases for your email.",
                                            fontSize = 12.sp, 
                                            color = MaterialTheme.colorScheme.outline,
                                            lineHeight = 16.sp
                                        )
                                    }
                                    
                                    if (!isBreachScanning) {
                                Button(
                                    onClick = { 
                                        isBreachScanning = true
                                        scope.launch {
                                            val userEmail = viewModel.userData.value?.email ?: ""
                                            if (userEmail.isNotEmpty()) {
                                                clipboardManager.setText(AnnotatedString(userEmail))
                                            }
                                            kotlinx.coroutines.delay(1500)
                                            com.rakshatrace.secure.utils.RakshaIntents.openUrl(context, "https://haveibeenpwned.com/")
                                            isBreachScanning = false
                                            breachResult = "VERIFYING ON HAVEIBEENPWNED"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan.copy(alpha = 0.1f)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.3f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("OPEN", color = ElectricCyan, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                }
                            } else {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = ElectricCyan, strokeWidth = 2.5.dp)
                                    }
                                }
                                
                                if (breachResult != null && !isBreachScanning) {
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = EmeraldSafe.copy(alpha = 0.1f)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "Email copied to clipboard. Please paste and verify on the official website.",
                                            fontSize = 11.sp,
                                            color = EmeraldSafe,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PasswordCrystalCard(glowColor: Color = ElectricCyan, content: @Composable () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val onSurface = MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = onSurface.copy(alpha = 0.02f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    onSurface.copy(alpha = if (isLight) 0.1f else 0.85f),
                    onSurface.copy(alpha = 0.1f),
                    glowColor.copy(alpha = 0.4f)
                )
            )
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                // Base texture
                drawRoundRect(
                    brush = Brush.linearGradient(
                        0f to onSurface.copy(alpha = 0.08f),
                        0.5f to Color.Transparent,
                        1f to onSurface.copy(alpha = 0.02f),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx())
                )
                
                // Top Glossy Highlight
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(onSurface.copy(alpha = 0.12f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.35f
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx())
                )
            }
            content()
        }
    }
}

@Composable
fun SectionHeader(
    title: String, 
    icon: ImageVector, 
    isExpandable: Boolean = false, 
    isExpanded: Boolean = false, 
    onToggle: () -> Unit = {}
) {
    Surface(
        onClick = if (isExpandable) onToggle else ({}),
        color = Color.Transparent,
        enabled = isExpandable
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title.uppercase(), 
                style = MaterialTheme.typography.labelMedium, 
                fontWeight = FontWeight.Bold, 
                color = MaterialTheme.colorScheme.outline, 
                letterSpacing = 2.sp,
                modifier = Modifier.weight(1f)
            )
            if (isExpandable) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun AdvancedStrengthIndicator(password: String) {
    val strength = checkStrength(password)
    val color = when (strength) {
        "Weak" -> RiskRed
        "Fair" -> AmberWarning
        "Strong" -> EmeraldSafe
        else -> Color(0xFF00E5FF)
    }
    
    val entropy = calculateEntropy(password)
    val crackTime = calculateTimeToCrack(entropy)
    
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Strength: ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            Text(text = strength.uppercase(), fontWeight = FontWeight.ExtraBold, color = color)
            Spacer(modifier = Modifier.weight(1f))
            Text("Crack Time: $crackTime", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row {
            Spacer(modifier = Modifier.weight(1f))
            Text("Entropy: ${entropy} bits", color = MaterialTheme.colorScheme.outline, fontSize = 10.sp)
        }
        Spacer(modifier = Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { when(strength) { "Weak" -> 0.25f; "Fair" -> 0.5f; "Strong" -> 0.75f; else -> 1f } },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = when(strength) {
                "Weak" -> "❌ Vulnerable to brute-force attacks."
                "Fair" -> "⚠️ Better, but try adding special characters."
                "Strong" -> "✅ High security level reached."
                else -> "💎 Quantum-resistant entropy level."
            },
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun checkStrength(p: String): String {
    if (p.length < 4) return "Weak"
    
    var score = 0
    
    // 1. Basic length checks
    if (p.length >= 8) score++
    if (p.length >= 12) score++
    if (p.length >= 16) score++
    
    // 2. Diversity checks
    if (p.any { it.isUpperCase() }) score++
    if (p.any { it.isDigit() }) score++
    if (p.any { !it.isLetterOrDigit() }) score++
    
    // 3. Penalty for common patterns (Pattern Detection)
    val commonSequences = listOf("123", "abc", "qwer", "asdf", "password", "admin", "login")
    if (commonSequences.any { p.lowercase().contains(it) }) score -= 2
    
    // Penalty for long repetitions
    val hasRepetitive = p.zipWithNext().count { it.first == it.second } > 2
    if (hasRepetitive) score -= 1
    
    return when {
        score <= 2 -> "Weak"
        score <= 4 -> "Fair"
        score <= 5 -> "Strong"
        else -> "Excellent"
    }
}

fun calculateEntropy(p: String): Int {
    if (p.isEmpty()) return 0
    var charsetSize = 0
    if (p.any { it.isLowerCase() }) charsetSize += 26
    if (p.any { it.isUpperCase() }) charsetSize += 26
    if (p.any { it.isDigit() }) charsetSize += 10
    if (p.any { !it.isLetterOrDigit() }) charsetSize += 32
    
    if (charsetSize == 0) return 0
    return (p.length * (log2(charsetSize.toDouble()))).toInt()
}

fun calculateTimeToCrack(entropy: Int): String {
    if (entropy <= 0) return "Instant"
    
    // Assume 10 billion guesses per second (Moderate modern attacker)
    val guessesPerSecond = 10_000_000_000.0
    val combinations = 2.0.pow(entropy.toDouble())
    val seconds = combinations / guessesPerSecond
    
    return when {
        seconds < 1.0 -> "Instant"
        seconds < 60.0 -> "${seconds.toInt()} seconds"
        seconds < 3600.0 -> "${(seconds / 60).toInt()} minutes"
        seconds < 86400.0 -> "${(seconds / 3600).toInt()} hours"
        seconds < 31536000.0 -> "${(seconds / 86400).toInt()} days"
        seconds < 3153600000.0 -> "${(seconds / 31536000).toInt()} years"
        seconds < 3153600000000.0 -> "${(seconds / 31536000000).toInt()} centuries"
        else -> "Aeons"
    }
}

fun generateRandomPassword(length: Int, symbols: Boolean, numbers: Boolean): String {
    // Avoid ambiguous characters for better readability (Play Store standard)
    val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ" // Removed I, O
    val lower = "abcdefghijkmnopqrstuvwxyz" // Removed l
    val digits = "23456789" // Removed 0, 1
    val syms = "!@#$%^&*()_+-=[]{}|;:,.<>?"
    
    var pool = upper + lower
    if (numbers) pool += digits
    if (symbols) pool += syms
    
    return (1..length).map { pool[Random.nextInt(pool.length)] }.joinToString("")
}
