@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.tools

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rakshatrace.secure.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AppVaultScreen(onBack: () -> Unit, viewModel: AppLockViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAuthenticated by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isSecurityEnabled by remember { mutableStateOf(true) }

    val executor = remember { ContextCompat.getMainExecutor(context) }
    
    LaunchedEffect(Unit) {
        val biometricManager = BiometricManager.from(context)
        val canAuth = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        isSecurityEnabled = canAuth == BiometricManager.BIOMETRIC_SUCCESS
    }
    val biometricPrompt = remember {
        BiometricPrompt(context as FragmentActivity, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                isAuthenticated = true
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                authError = errString.toString()
            }
        })
    }

    val promptInfo = remember {
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("Vault Authentication")
            .setSubtitle("Authenticate to access your secure vault")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isSecurityEnabled) {
        if (!isAuthenticated && isSecurityEnabled) {
            biometricPrompt.authenticate(promptInfo)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("App Locker", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (!isSecurityEnabled) {
            SecuritySetupRequiredView(padding)
        } else if (!isAuthenticated) {
            AuthRequiredView(padding, authError) {
                biometricPrompt.authenticate(promptInfo)
            }
        } else {
            AppVaultContentView(padding, viewModel)
        }
    }
}

@Composable
fun SecuritySetupRequiredView(padding: PaddingValues) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.ReportProblem, contentDescription = null, modifier = Modifier.size(80.dp), tint = RiskRed)
        Spacer(modifier = Modifier.height(24.dp))
        Text("No Device Lock Found", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text(
            text = "App Locker requires a PIN, Pattern, or Password to be set on your device to protect your applications.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        Button(
            onClick = {
                val intent = android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)
                context.startActivity(intent)
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan)
        ) {
            Text("SET UP SECURITY", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AuthRequiredView(padding: PaddingValues, error: String?, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(80.dp), tint = ElectricCyan)
        Spacer(modifier = Modifier.height(24.dp))
        Text("Authentication Required", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text(
            text = error ?: "Please authenticate using your device security (Fingerprint, PIN, or Pattern) to open the secure vault.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan)
        ) {
            Text("AUTHENTICATE", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AppVaultContentView(padding: PaddingValues, viewModel: AppLockViewModel) {
    val appList by viewModel.appList.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isUsageGranted by viewModel.isUsageAccessGranted.collectAsState()
    val isOverlayGranted by viewModel.isOverlayPermissionGranted.collectAsState()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Drag-to-scroll states
    var hoveredLetter by remember { mutableStateOf<Char?>(null) }
    var sidebarHeight by remember { mutableStateOf(0f) }

    // Calculate alphabetical indices
    val alphabet = ('A'..'Z').toList()
    val alphabetIndices = remember(appList, isUsageGranted, isOverlayGranted) {
        val appListStartIndex = if (!isUsageGranted || !isOverlayGranted) 4 else 3
        alphabet.mapNotNull { char ->
            val index = appList.indexOfFirst { it.name.startsWith(char, ignoreCase = true) }
            if (index != -1) char to (index + appListStartIndex) else null
        }.toMap()
    }

    fun handleSelection(y: Float) {
        if (sidebarHeight <= 0) return
        val rawIndex = (y / sidebarHeight * alphabet.size).toInt()
        val index = rawIndex.coerceIn(0, alphabet.size - 1)
        val char = alphabet[index]
        if (hoveredLetter != char) {
            hoveredLetter = char
            alphabetIndices[char]?.let { targetIndex ->
                scope.launch {
                    listState.scrollToItem(targetIndex)
                }
            }
        }
    }

    Box(modifier = Modifier.padding(padding).fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
        ) {
            if (!isUsageGranted || !isOverlayGranted) {
                item {
                    PermissionRequiredCard(
                        isUsageGranted = isUsageGranted,
                        isOverlayGranted = isOverlayGranted,
                        onRequestUsage = { viewModel.requestUsageAccess(context) },
                        onRequestOverlay = { viewModel.requestOverlayPermission(context) }
                    )
                }
            }

            item {
                TextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search apps...", color = MaterialTheme.colorScheme.outline) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.outline)
                            }
                        }
                    },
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
                val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
                    border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, EmeraldSafe.copy(alpha = 0.2f)) else null
                ) {
                    Row(modifier = Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldSafe, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text("Vault Unlocked", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("Device security protection is active.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Text("INSTALLED APPLICATIONS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan, letterSpacing = 1.sp)
            }

            itemsIndexed(appList, key = { _, app -> app.packageName }) { _, app ->
                AppLockItem(
                    app = app,
                    modifier = Modifier.animateItem(),
                    onToggle = { viewModel.toggleAppLock(app.packageName) }
                )
            }
        }

        // Alphabet Index Sidebar
        if (searchQuery.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f), CircleShape)
                    .padding(vertical = 12.dp, horizontal = 4.dp)
                    .onGloballyPositioned { sidebarHeight = it.size.height.toFloat() }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = { offset ->
                                handleSelection(offset.y)
                                tryAwaitRelease()
                                hoveredLetter = null
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset -> handleSelection(offset.y) },
                            onDrag = { change, _ -> handleSelection(change.position.y) },
                            onDragEnd = { hoveredLetter = null },
                            onDragCancel = { hoveredLetter = null }
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                alphabet.forEach { char ->
                    val isAvailable = alphabetIndices.containsKey(char)
                    val isHovered = hoveredLetter == char
                    val scale by animateFloatAsState(if (isHovered) 1.8f else 1f, label = "scale")
                    
                    Text(
                        text = char.toString(),
                        fontSize = 10.sp,
                        fontWeight = if (isAvailable || isHovered) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            isHovered -> ElectricCyan
                            isAvailable -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        },
                        modifier = Modifier
                            .padding(vertical = 1.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionRequiredCard(
    isUsageGranted: Boolean,
    isOverlayGranted: Boolean,
    onRequestUsage: () -> Unit,
    onRequestOverlay: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = RiskRed.copy(alpha = 0.1f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, RiskRed.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = RiskRed)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Action Required", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "App Locker needs additional permissions to monitor and protect your applications.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            
            if (!isUsageGranted) {
                PermissionActionRow("Usage Access", onRequestUsage)
            }
            if (!isOverlayGranted) {
                if (!isUsageGranted) Spacer(modifier = Modifier.height(12.dp))
                PermissionActionRow("Overlay Permission", onRequestOverlay)
            }
        }
    }
}

@Composable
fun PermissionActionRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = RiskRed),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            modifier = Modifier.height(32.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("GRANT", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
fun AppLockItem(app: AppInfo, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    val appIcon = remember(app.packageName) {
        app.icon.toBitmap().asImageBitmap()
    }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                bitmap = appIcon,
                contentDescription = null,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    fontSize = 14.sp
                )
                Text(
                    text = if (app.isLocked) "Protected with App Lock" else "Tap switch to protect",
                    fontSize = 11.sp,
                    color = if (app.isLocked) EmeraldSafe else MaterialTheme.colorScheme.outline,
                    fontWeight = if (app.isLocked) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            }
            Switch(
                checked = app.isLocked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ElectricCyan,
                    checkedTrackColor = ElectricCyan.copy(alpha = 0.3f),
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}
