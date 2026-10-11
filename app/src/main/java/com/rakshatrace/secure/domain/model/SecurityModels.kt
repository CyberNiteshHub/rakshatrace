package com.rakshatrace.secure.domain.model

import android.graphics.Bitmap
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    val email: String,
    val full_name: String? = null,
    val photo_url: String? = null,
    val last_login: String? = null // ISO String for Supabase
)

enum class Severity {
    CRITICAL, HIGH, MEDIUM, LOW, INFO
}

enum class SecurityCategory {
    DEVICE, APPS, PRIVACY, NETWORK, WEB
}

data class SecurityFinding(
    val id: String,
    val title: String,
    val description: String,
    val whyItMatters: String,
    val recommendation: String,
    val severity: Severity,
    val category: SecurityCategory,
    val isSafe: Boolean,
    val impactScore: Int
)

data class DetailedSecurityResult(
    val overallScore: Int,
    val categoryScores: Map<SecurityCategory, Int>,
    val findings: List<SecurityFinding>,
    val spyAppCount: Int = 0,
    val junkSizeMb: Long = 0,
    val timestamp: Long = System.currentTimeMillis()
)

data class AppPermission(
    val name: String,
    val category: String,
    val isRequested: Boolean,
    val isGranted: Boolean,
    val description: String,
    val riskLevel: Severity
)

data class AppAuditDetails(
    val name: String,
    val packageName: String,
    val icon: Bitmap?,
    val versionName: String,
    val versionCode: Long,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val permissions: List<AppPermission>,
    val specialAccess: List<SpecialAccessStatus>,
    val riskLevel: Severity,
    val riskReason: String
)

data class SpecialAccessStatus(
    val name: String,
    val isEnabled: Boolean,
    val isDetectable: Boolean
)

data class UrlScanResult(
    val riskLevel: RiskLevel,
    val indicators: List<String>,
    val explanation: String,
    val url: String,
    val domain: String = "",
    val ipAddress: String = "",
    val location: String = "",
    val registrar: String = "",
    val registryDate: String = "",
    val sslStatus: String = "",
    val safetyScore: Int = 0,
    val logoUrl: String? = null
)

enum class RiskLevel { LOW, MEDIUM, HIGH }
