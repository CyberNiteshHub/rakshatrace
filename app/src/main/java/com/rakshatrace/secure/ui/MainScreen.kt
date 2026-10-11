package com.rakshatrace.secure.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.navigation.NavController
import com.rakshatrace.secure.features.home.HomeScreen
import com.rakshatrace.secure.features.onboarding.OnboardingScreen
import com.rakshatrace.secure.features.profile.*
import com.rakshatrace.secure.ai.RakshaChatScreen
import com.rakshatrace.secure.features.scan.SmartScanScreen
import com.rakshatrace.secure.features.scanner.*
import com.rakshatrace.secure.features.tools.*
import com.rakshatrace.secure.features.protect.*
import com.rakshatrace.secure.features.tools.NotificationScreen
import com.rakshatrace.secure.ui.navigation.Screen
import com.rakshatrace.secure.ui.theme.*
import kotlinx.coroutines.delay

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import android.Manifest
import android.os.Build

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.rakshatrace.secure.R

@Composable
fun MainScreen(viewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    var isSplashDone by remember { mutableStateOf(false) }

    val permissionsToRequest = mutableListOf(
        Manifest.permission.CAMERA,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.READ_SMS
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            add(Manifest.permission.READ_PHONE_NUMBERS)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    LaunchedEffect(Unit) {
        delay(300) // Super fast splash (300ms) to account for system overhead
        isSplashDone = true
    }

    if (!isSplashDone) {
        SplashScreen()
    } else if (!onboardingCompleted) {
        OnboardingScreen(onFinish = { viewModel.completeOnboarding() })
    } else if (!isLoggedIn) {
        LoginScreen(viewModel = viewModel, onLoginSuccess = { })
    } else {
        val pagerState = rememberPagerState(initialPage = 0) { 6 }
        val selectedTabIndex by viewModel.selectedTabIndex.collectAsState()
        val userData by viewModel.userData.collectAsState()
        val themePreference by viewModel.theme.collectAsState()

        // Sync Bottom Bar with Pager
        val isAtPagerRoot = currentDestination?.hasRoute(Screen.MainPager::class) == true

        // 1. Sync Pager -> ViewModel (Updates only when a page is FULLY settled)
        LaunchedEffect(pagerState.settledPage, isAtPagerRoot) {
            if (isAtPagerRoot && pagerState.settledPage != selectedTabIndex) {
                viewModel.updateTab(pagerState.settledPage)
            }
        }

        // 2. Sync ViewModel -> Pager (Smoothly animate when the tab index changes)
        LaunchedEffect(selectedTabIndex, isAtPagerRoot) {
            if (isAtPagerRoot && pagerState.currentPage != selectedTabIndex) {
                pagerState.animateScrollToPage(selectedTabIndex)
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                // Content Layer
                NavHost(
                    navController = navController,
                    startDestination = Screen.MainPager,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = innerPadding.calculateTopPadding(),
                            bottom = 90.dp
                        )
                ) {
                    composable<Screen.MainPager> { 
                        BackHandler(enabled = pagerState.currentPage != 0) {
                            viewModel.updateTab(0)
                        }

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (page) {
                            0 -> HomeScreen(
                                    userData = userData,
                                    currentTheme = themePreference,
                                    onScanClick = { viewModel.updateTab(1) },
                                    onSettingsClick = { viewModel.updateTab(4) },
                                    onThemeToggle = { viewModel.toggleTheme() },
                                    onUrlScan = { navController.navigate(Screen.UrlScanner) },
                                    onQrScan = { navController.navigate(Screen.QrScanner) },
                                    onAppAudit = { navController.navigate(Screen.AppAudit) },
                                    onDeviceSecurity = { navController.navigate(Screen.DeviceSecurity) },
                                    onNetworkGuard = { navController.navigate(Screen.NetworkGuard) },
                                    onPermissionManager = { navController.navigate(Screen.PermissionManager) },
                                    onPrivacyDashboard = { navController.navigate(Screen.PrivacyDashboard) },
                                    onSpyAppScanner = { navController.navigate(Screen.SpyAppScanner) },
                                    onFileScanner = { navController.navigate(Screen.FileScanner) },
                                    onNotificationsClick = { navController.navigate(Screen.Notifications) }
                                )
                                1 -> SmartScanScreen(
                                    onBack = { viewModel.updateTab(0) },
                                    onNavigateToAppAudit = { navController.navigate(Screen.AppAudit) }
                                )
                                2 -> ProtectionCenterScreen(
                                    onNetworkGuard = { navController.navigate(Screen.NetworkGuard) },
                                    onDeviceSecurity = { navController.navigate(Screen.DeviceSecurity) },
                                    onAppWatch = { navController.navigate(Screen.AppWatch) },
                                    onScamShield = { navController.navigate(Screen.SmsFraudProtection) },
                                    onWifiSecurity = { navController.navigate(Screen.WifiSecurity) },
                                    onWifiIntruder = { navController.navigate(Screen.WifiIntruderScanner) }
                                )
                                3 -> RakshaChatScreen(onBack = { navController.popBackStack() })
                                4 -> ToolsScreen(
                                    onUrlScan = { navController.navigate(Screen.UrlScanner) },
                                    onQrScan = { navController.navigate(Screen.QrScanner) },
                                    onAppAudit = { navController.navigate(Screen.AppAudit) },
                                    onHistory = { navController.navigate(Screen.History) },
                                    onScamCheck = { navController.navigate(Screen.SmsFraudProtection) },
                                    onKnowledgeBase = { navController.navigate(Screen.KnowledgeBase) },
                                    onPasswordTools = { navController.navigate(Screen.PasswordTools) },
                                    onEmergency = { navController.navigate(Screen.Emergency) },
                                    onWifiSecurity = { navController.navigate(Screen.WifiSecurity) },
                                    onPrivacySentinel = { navController.navigate(Screen.PrivacySentinel) },
                                    onAppVault = { navController.navigate(Screen.AppVault) },
                                    onSpeedTest = { navController.navigate(Screen.NetworkSpeedTest) }
                                )
                                5 -> ProfileScreen(
                                    onPermissionsClick = { navController.navigate(Screen.PermissionUsage) },
                                    onAppSettingsClick = { navController.navigate(Screen.AppSettings) },
                                    onHistoryClick = { navController.navigate(Screen.History) },
                                    onPrivacyPolicyClick = { navController.navigate(Screen.PrivacyPolicy) },
                                    onHelpCenterClick = { navController.navigate(Screen.HelpCenter) },
                                    onTermsOfServiceClick = { navController.navigate(Screen.TermsOfService) },
                                    onLicensesClick = { navController.navigate(Screen.Licenses) }
                                )
                            }
                        }
                    }
                    
                    composable<Screen.AppSettings> { AppSettingsScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.AppAudit> { 
                        AppAuditScreen(
                            onBack = { navController.popBackStack() },
                            onAppClick = { pkg -> navController.navigate(Screen.AppDetails(pkg)) }
                        ) 
                    }
                    composable<Screen.PermissionManager> {
                        PermissionManagerScreen(
                            onBack = { navController.popBackStack() },
                            onPermissionClick = { group -> navController.navigate(Screen.PermissionDetail(group)) }
                        )
                    }
                    composable<Screen.PermissionDetail> { backStackEntry ->
                        val route: Screen.PermissionDetail = backStackEntry.toRoute()
                        PermissionDetailScreen(groupName = route.permissionGroup, onBack = { navController.popBackStack() })
                    }
                    composable<Screen.PrivacyDashboard> { PrivacyDashboardScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.AppDetails> { backStackEntry ->
                        val route: Screen.AppDetails = backStackEntry.toRoute()
                        AppDetailsScreen(packageName = route.packageName, onBack = { navController.popBackStack() })
                    }
                    composable<Screen.UrlScanner> { UrlScannerScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.QrScanner> { QrScannerScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.History> { HistoryScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.ScamAnalyzer> { ScamAnalyzerScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.KnowledgeBase> { KnowledgeBaseScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.NetworkGuard> { NetworkGuardScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.DeviceSecurity> { DeviceSecurityScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.PasswordTools> { PasswordToolsScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.Emergency> { EmergencyScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.PermissionUsage> { PermissionUsageScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.Notifications> { NotificationScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.PrivacyPolicy> { PrivacyPolicyScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.Licenses> { LicensesScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.AppWatch> { AppWatchScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.SmsFraudProtection> { SmsFraudProtectionScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.WifiSecurity> { WifiSecurityScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.SpyAppScanner> { SpyAppScannerScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.PrivacySentinel> { PrivacySentinelScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.FileScanner> { FileScannerScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.WifiIntruderScanner> { WifiIntruderScannerScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.AppVault> { AppVaultScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.NetworkSpeedTest> { NetworkSpeedTestScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.RakshaChat> { 
                        RakshaChatScreen(onBack = { navController.popBackStack() }) 
                    }
                    composable<Screen.HelpCenter> { HelpCenterScreen(onBack = { navController.popBackStack() }) }
                    composable<Screen.TermsOfService> { TermsOfServiceScreen(onBack = { navController.popBackStack() }) }
                }

                // Navigation Layer - Solid and Wider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.8f)),
                                startY = 0f
                            )
                        )
                        .navigationBarsPadding()
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .padding(start = 6.dp, end = 6.dp, bottom = 4.dp) // Even Wider and Lower
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(28.dp)
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), Color.Transparent)
                                ),
                                shape = RoundedCornerShape(28.dp)
                            )
                            .clip(RoundedCornerShape(28.dp))
                    ) {
                        val items = listOf(
                BottomNavItem("Home", Screen.Home, Icons.Default.Home, 0),
                BottomNavItem("Scan", Screen.Scan, Icons.Default.Security, 1),
                BottomNavItem("Protect", Screen.Protect, Icons.Default.GppGood, 2),
                BottomNavItem("Ask AI", Screen.RakshaChat, Icons.Default.AutoAwesome, 3),
                BottomNavItem("Tools", Screen.Tools, Icons.Default.GridView, 4),
                BottomNavItem("Profile", Screen.Profile, Icons.Default.AccountCircle, 5)
            )
                        items.forEach { item ->
                            val isSelected by remember(currentDestination, selectedTabIndex, isAtPagerRoot) {
                                derivedStateOf {
                                    if (isAtPagerRoot) selectedTabIndex == item.index
                                    else currentDestination?.hierarchy?.any { it.hasRoute(item.screen::class) || isSubScreenOf(it, item.screen) } == true
                                }
                            }

                            NavigationBarItem(
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                selected = isSelected,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                ),
                                onClick = {
                                    if (isAtPagerRoot) viewModel.updateTab(item.index)
                                    else {
                                        if (isSelected) navController.popBackStack()
                                        else {
                                            viewModel.updateTab(item.index)
                                            navController.navigate(Screen.MainPager) {
                                                popUpTo<Screen.MainPager> { inclusive = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SplashScreen() {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .background(
                        Brush.radialGradient(listOf(ElectricCyan.copy(alpha = 0.2f), Color.Transparent)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = ElectricCyan
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.appicon),
                    contentDescription = "RakshaTrace",
                    modifier = Modifier.size(64.dp), // Increased size
                    colorFilter = if (isLight) ColorFilter.tint(Color(0xFF1E293B)) else null
                )
                Spacer(modifier = Modifier.width(6.dp)) // Decreased spacing
                Text(
                    text = buildAnnotatedString {
                        withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.onBackground)) {
                            append("Raksha")
                        }
                        withStyle(style = SpanStyle(color = ElectricCyan)) {
                            append("Trace")
                        }
                    },
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = (-1).sp
                )
            }
        }
    }
}

data class BottomNavItem(
    val label: String,
    val screen: Any,
    val icon: ImageVector,
    val index: Int
)

fun isSubScreenOf(destination: androidx.navigation.NavDestination, rootScreen: Any): Boolean {
    val hierarchy = listOf(
        // Home Sub-screens
        Screen.Home to listOf(Screen.Notifications::class, Screen.AppAudit::class, Screen.AppDetails::class, Screen.PermissionManager::class, Screen.PermissionDetail::class, Screen.PrivacyDashboard::class, Screen.SpyAppScanner::class),
        
        // Scan Sub-screens
        Screen.Scan to listOf(Screen.SmartScan::class, Screen.FileScanner::class, Screen.UrlScanner::class, Screen.QrScanner::class),
        
        // Protect Sub-screens
        Screen.Protect to listOf(Screen.NetworkGuard::class, Screen.DeviceSecurity::class, Screen.AppWatch::class, Screen.SmsFraudProtection::class, Screen.WifiSecurity::class, Screen.WifiIntruderScanner::class),
        
        // Tools Sub-screens
        Screen.Tools to listOf(Screen.UrlScanner::class, Screen.QrScanner::class, Screen.History::class, Screen.KnowledgeBase::class, Screen.PasswordTools::class, Screen.Emergency::class, Screen.PrivacySentinel::class, Screen.AppVault::class, Screen.NetworkSpeedTest::class, Screen.ScamAnalyzer::class),
        
        // Profile Sub-screens
        Screen.Profile to listOf(Screen.PermissionUsage::class, Screen.AppSettings::class, Screen.PrivacyPolicy::class, Screen.HelpCenter::class, Screen.TermsOfService::class, Screen.Licenses::class)
    )

    val subScreens = hierarchy.find { it.first == rootScreen }?.second ?: return false
    return subScreens.any { destination.hasRoute(it) }
}
