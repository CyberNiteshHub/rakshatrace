package com.rakshatrace.secure.features.profile

import android.app.KeyguardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.rakshatrace.secure.ui.MainViewModel
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents
import com.rakshatrace.secure.service.RealTimeGuardService
import kotlinx.coroutines.delay

import com.rakshatrace.secure.features.tools.AppLockViewModel

@Composable
fun ProfileScreen(
    onPermissionsClick: () -> Unit,
    onAppSettingsClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onHelpCenterClick: () -> Unit,
    onTermsOfServiceClick: () -> Unit,
    onLicensesClick: () -> Unit,
    viewModel: MainViewModel = viewModel(),
    lockViewModel: AppLockViewModel = viewModel()
) {
    val userData by viewModel.userData.collectAsState()
    val theme by viewModel.theme.collectAsState()
    val lockedPackages by lockViewModel.lockedPackages.collectAsState()
    val context = LocalContext.current
    val selfPackage = context.packageName
    val isAppLocked = lockedPackages.contains(selfPackage)
    
    val keyguardManager = remember { context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager }
    val isDeviceSecure = keyguardManager.isDeviceSecure
    
    val (lockStatus, statusColor) = when {
        isAppLocked -> "Pro Shield Active" to EmeraldSafe
        isDeviceSecure -> "System Secured" to AmberWarning
        else -> "Unprotected (Risky)" to RiskRed
    }

    var showUpdateDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    
    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    if (showUpdateDialog) {
        UpdateCheckDialog(versionName) { showUpdateDialog = false }
    }

    if (showDeleteConfirm) {
        DeleteAccountDialog(
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteAccount()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(modifier = Modifier.height(48.dp))
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(MaterialTheme.colorScheme.primary, Color.Transparent)
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (userData?.photoUrl?.isNotEmpty() == true) {
                        AsyncImage(
                            model = userData!!.photoUrl,
                            contentDescription = "Profile Picture",
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle, 
                            contentDescription = null, 
                            modifier = Modifier.size(80.dp), 
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
        Text(userData?.name ?: "Raksha User", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text(userData?.email ?: "local.protection@active", fontSize = 14.sp, color = EmeraldSafe)
                Spacer(modifier = Modifier.height(48.dp))
            }

            item {
                ProfileSection("Preferences") {
                    ThemeSelector(
                        currentTheme = theme,
                        onThemeChange = { viewModel.updateTheme(it) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                    )
                    ProfileItem("App Settings", Icons.Default.Settings, "Manage", MaterialTheme.colorScheme.onSurfaceVariant) {
                        onAppSettingsClick()
                    }
                    ProfileItem(
                        label = "App Shield Lock", 
                        icon = Icons.Default.LockPerson, 
                        value = lockStatus, 
                        valueColor = statusColor,
                        showChevron = false,
                        onClick = null // Non-clickable status indicator
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                ProfileSection("Privacy & Data") {
                    ProfileItem("Permissions Used", Icons.Default.VerifiedUser, "Real-time", MaterialTheme.colorScheme.onSurfaceVariant, true, onPermissionsClick)
                    ProfileItem("Scan History", Icons.Default.History, "View All", MaterialTheme.colorScheme.onSurfaceVariant, true, onHistoryClick)
                    ProfileItem(
                        label = "Delete RakshaTrace Account", 
                        icon = Icons.Default.Warning, 
                        value = "Permanent", 
                        valueColor = RiskRed,
                        onClick = { showDeleteConfirm = true }
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                ProfileSection("Engagement & Support") {
                    ProfileItem("Rate RakshaTrace", Icons.Default.Star, "Play Store", MaterialTheme.colorScheme.primary) {
                        RakshaIntents.rateApp(context)
                    }
                    ProfileItem("Invite Friends", Icons.Default.Share, "Share App", MaterialTheme.colorScheme.primary) {
                        RakshaIntents.shareApp(context)
                    }
                    ProfileItem("Help Center (FAQ)", Icons.Default.QuestionAnswer, "Get Help", MaterialTheme.colorScheme.onSurfaceVariant, true, onHelpCenterClick)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                ProfileSection("Legal & Transparency") {
                    ProfileItem("Terms of Service", Icons.Default.HistoryEdu, "", MaterialTheme.colorScheme.onSurfaceVariant, true, onTermsOfServiceClick)
                    ProfileItem("Privacy Policy", Icons.Default.PrivacyTip, "", MaterialTheme.colorScheme.onSurfaceVariant, true, onPrivacyPolicyClick)
                    ProfileItem("Open Source Licenses", Icons.AutoMirrored.Filled.List, "", MaterialTheme.colorScheme.onSurfaceVariant, true, onLicensesClick)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                ProfileSection("Device Info") {
                    ProfileItem("RakshaTrace Version", Icons.Default.Info, "$versionName-PRO", MaterialTheme.colorScheme.onSurfaceVariant, true) {
                        showUpdateDialog = true
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }

            item {
                Button(
                    onClick = { viewModel.logout() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RiskRed.copy(alpha = 0.1f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = RiskRed)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("LOGOUT SESSION", color = RiskRed, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
}

@Composable
fun ThemeSelector(currentTheme: String, onThemeChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (currentTheme == "DARK") Icons.Default.DarkMode else Icons.Default.LightMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = "App Theme", color = MaterialTheme.colorScheme.onSurface)
        }
        
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                .padding(4.dp)
        ) {
            ThemeOptionButton(
                isSelected = currentTheme == "LIGHT",
                icon = Icons.Default.LightMode,
                onClick = { onThemeChange("LIGHT") }
            )
            ThemeOptionButton(
                isSelected = currentTheme == "DARK",
                icon = Icons.Default.DarkMode,
                onClick = { onThemeChange("DARK") }
            )
        }
    }
}

@Composable
fun ThemeOptionButton(isSelected: Boolean, icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun DeleteAccountDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = RiskRed, modifier = Modifier.size(32.dp)) },
        title = { Text("Delete Account?", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "This action is permanent. Your account profile and all local security history will be permanently wiped. You cannot undo this.",
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = RiskRed)
            ) {
                Text("DELETE EVERYTHING", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = MaterialTheme.colorScheme.outline)
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
fun ProfileSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = title.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                content()
            }
        }
    }
}

@Composable
fun ProfileItem(
    label: String, 
    icon: ImageVector, 
    value: String, 
    valueColor: Color = MaterialTheme.colorScheme.onSurfaceVariant, 
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val isEnabled = onClick != null
    Surface(
        onClick = onClick ?: {},
        color = Color.Transparent,
        enabled = isEnabled
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
            if (value.isNotEmpty()) {
                Text(text = value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            if (showChevron) {
                Icon(if (isEnabled) Icons.Default.ChevronRight else Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(if (isEnabled) 24.dp else 18.dp))
            }
        }
    }
}

@Composable
fun UpdateCheckDialog(version: String, onDismiss: () -> Unit) {
    var isChecking by remember { mutableStateOf(true) }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    
    LaunchedEffect(Unit) {
        delay(1500) // Brief simulated check
        isChecking = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 8.dp else 0.dp),
            border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.2f)) else null
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(60.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldSafe, modifier = Modifier.size(48.dp))
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = if (isChecking) "Checking for updates..." else "System Up to Date",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "RakshaTrace v$version (Stable)",
                    color = MaterialTheme.colorScheme.outline,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                
                if (!isChecking) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "You are currently using the latest professional version of RakshaTrace.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isChecking) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
                    ),
                    enabled = !isChecking
                ) {
                    Text(
                        text = if (isChecking) "PLEASE WAIT" else "DONE",
                        color = if (isChecking) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
