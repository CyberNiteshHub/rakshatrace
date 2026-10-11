package com.rakshatrace.secure.ui.navigation

import kotlinx.serialization.Serializable

sealed interface Screen {
    @Serializable
    data object Onboarding : Screen
    
    @Serializable
    data object Home : Screen
    
    @Serializable
    data object Scan : Screen
    
    @Serializable
    data object Protect : Screen
    
    @Serializable
    data object Tools : Screen
    
    @Serializable
    data object Profile : Screen

    @Serializable
    data object MainPager : Screen

    @Serializable
    data object SmartScan : Screen

    @Serializable
    data object AppAudit : Screen

    @Serializable
    data class AppDetails(val packageName: String) : Screen

    @Serializable
    data object UrlScanner : Screen

    @Serializable
    data object QrScanner : Screen

    @Serializable
    data object History : Screen

    @Serializable
    data object ScamAnalyzer : Screen

    @Serializable
    data object KnowledgeBase : Screen

    @Serializable
    data object NetworkGuard : Screen

    @Serializable
    data object DeviceSecurity : Screen

    @Serializable
    data object PasswordTools : Screen

    @Serializable
    data object Emergency : Screen

    @Serializable
    data object PermissionUsage : Screen

    @Serializable
    data object Notifications : Screen

    @Serializable
    data object PrivacyPolicy : Screen

    @Serializable
    data object HelpCenter : Screen

    @Serializable
    data object TermsOfService : Screen

    @Serializable
    data object Licenses : Screen

    @Serializable
    data object AppSettings : Screen

    @Serializable
    data object AppWatch : Screen

    @Serializable
    data object SmsFraudProtection : Screen

    @Serializable
    data object PermissionManager : Screen

    @Serializable
    data class PermissionDetail(val permissionGroup: String) : Screen

    @Serializable
    data object PrivacyDashboard : Screen

    @Serializable
    data object WifiSecurity : Screen

    @Serializable
    data object SpyAppScanner : Screen

    @Serializable
    data object PrivacySentinel : Screen

    @Serializable
    data object FileScanner : Screen

    @Serializable
    data object WifiIntruderScanner : Screen

    @Serializable
    data object AppVault : Screen

    @Serializable
    data object NetworkSpeedTest : Screen

    @Serializable
    data object RakshaChat : Screen
}
