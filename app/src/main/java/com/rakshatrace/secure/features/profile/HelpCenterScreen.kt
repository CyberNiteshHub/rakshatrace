@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.profile

import androidx.compose.animation.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents

@Composable
fun HelpCenterScreen(onBack: () -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    val faqs = remember { getFaqList() }
    val filteredFaqs = remember(searchQuery) {
        if (searchQuery.isEmpty()) faqs
        else faqs.filter { it.question.contains(searchQuery, ignoreCase = true) || it.answer.contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Help & Support", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground) },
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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp)
        ) {
            item {
                Text(
                    text = "How can we help you?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(16.dp))
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search topics or questions...", color = MaterialTheme.colorScheme.outline) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedIndicatorColor = ElectricCyan,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "STILL NEED HELP?",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                
                val context = LocalContext.current
                val devEmail = "niteshkumar3133845@gmail.com"
                
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SupportActionCard(
                            title = "Report Bug",
                            icon = Icons.Default.BugReport,
                            modifier = Modifier.weight(1f),
                            onClick = { RakshaIntents.sendEmail(context, devEmail, "RakshaTrace - BUG REPORT") }
                        )
                        SupportActionCard(
                            title = "Suggest",
                            icon = Icons.Default.Lightbulb,
                            modifier = Modifier.weight(1f),
                            onClick = { RakshaIntents.sendEmail(context, devEmail, "RakshaTrace - FEATURE SUGGESTION") }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SupportActionCard(
                            title = "Contact",
                            icon = Icons.Default.SupportAgent,
                            modifier = Modifier.weight(1f),
                            onClick = { RakshaIntents.sendEmail(context, devEmail, "RakshaTrace - GENERAL INQUIRY") }
                        )
                        SupportActionCard(
                            title = "LinkedIn",
                            icon = Icons.Default.AccountBox,
                            modifier = Modifier.weight(1f),
                            onClick = { RakshaIntents.openUrl(context, "https://www.linkedin.com/in/nitesh-verma-4ba443363") }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "FREQUENTLY ASKED QUESTIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (filteredFaqs.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        Text("No matching questions found.", color = MaterialTheme.colorScheme.outline)
                    }
                }
            } else {
                items(filteredFaqs) { faq ->
                    FaqItem(faq)
                }
            }
        }
    }
}

@Composable
fun SupportActionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        onClick = onClick,
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)) else null
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun FaqItem(faq: FaqData) {
    var isExpanded by remember { mutableStateOf(false) }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, if (isExpanded) ElectricCyan.copy(alpha = 0.3f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f)) else null
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(32.dp).background(ElectricCyan.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(faq.icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = faq.question,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isExpanded) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline
                )
            }
            
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = faq.answer,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

data class FaqData(val question: String, val answer: String, val icon: ImageVector)

fun getFaqList() = listOf(
    FaqData(
        "Is my data stored in the cloud?",
        "No. RakshaTrace is designed with privacy at its core. All security scans, SMS analysis, and file audits happen locally on your device's CPU. We do not upload your personal information to our servers.",
        Icons.Default.CloudOff
    ),
    FaqData(
        "How does the App Locker work?",
        "The App Locker uses an 'Always-on' background service that monitors the active app on your screen. If you open a protected app, our secure overlay appears, requiring your Fingerprint or PIN to proceed.",
        Icons.Default.Fingerprint
    ),
    FaqData(
        "What is 'Smart Phishing Shield'?",
        "It is our heuristic engine that analyzes URLs for suspicious patterns like 'Homograph' attacks (e.g., using a zero instead of 'o') and deceptive subdomains commonly used by scammers.",
        Icons.Default.Phishing
    ),
    FaqData(
        "Can I recover a forgotten password?",
        "RakshaTrace does not store your device PIN or biometric data. We use the official Android Security APIs. If you forget your device lock, you must follow your phone manufacturer's recovery process.",
        Icons.Default.LockReset
    ),
    FaqData(
        "Will this app drain my battery?",
        "We've optimized RakshaTrace to be ultra-efficient. The background services are 'Sticky' but low-power, polling only when necessary. Our performance tests show minimal impact on daily battery life.",
        Icons.Default.BatteryChargingFull
    ),
    FaqData(
        "How do I report a bug or suggest a feature?",
        "We value your feedback! You can contact our developer support team directly at niteshkumar3133845@gmail.com. We typically respond within 24 hours.",
        Icons.Default.BugReport
    )
)
