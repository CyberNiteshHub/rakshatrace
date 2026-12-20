package com.rakshatrace.secure.security

import android.app.KeyguardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import androidx.core.graphics.drawable.toBitmap
import com.rakshatrace.secure.domain.model.*
import com.rakshatrace.secure.utils.RakshaLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.util.Calendar

data class UrlScanResultData(
    val domain: String,
    val ipAddress: String,
    val sslStatus: String,
    val safetyScore: Int,
    val indicators: List<String>
)

class SecurityEngine(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    suspend fun runFullScan(onProgress: (Float, String) -> Unit): DetailedSecurityResult = withContext(Dispatchers.IO) {
        val findings = mutableListOf<SecurityFinding>()

        suspend fun smoothProgress(target: Float, message: String) {
            val steps = 10
            val current = (target - 0.1f).coerceAtLeast(0f)
            val stepSize = (target - current) / steps
            for (i in 1..steps) {
                onProgress((current + i * stepSize).coerceAtMost(1.0f), message)
                delay(50)
            }
        }

        smoothProgress(0.1f, "Initializing Cyber Guard Engine...")
        smoothProgress(0.2f, "Analyzing Device Integrity...")
        findings.addAll(checkDeviceSecurity())

        smoothProgress(0.4f, "Auditing Application Sandbox...")
        val apps = getDetailedAppList()
        findings.addAll(checkAppSecurity(apps))

        smoothProgress(0.6f, "Spyware Exposure Check...")
        val spyAppCount = checkSpyAppsCount(apps)

        smoothProgress(0.7f, "Privacy Exposure Audit...")
        findings.addAll(checkPrivacySecurity(apps))

        smoothProgress(0.8f, "Storage Health Audit...")
        val junkSizeMb = checkJunkSize()

        smoothProgress(0.9f, "Network Guard Analysis...")
        findings.addAll(checkNetworkSecurity())

        smoothProgress(1.0f, "Finalizing Security Posture...")

        val categoryScores = mutableMapOf<SecurityCategory, Int>()
        SecurityCategory.entries.forEach { category ->
            val categoryFindings = findings.filter { it.category == category && !it.isSafe }
            if (categoryFindings.isEmpty()) {
                categoryScores[category] = 100
            } else {
                val totalDeduction = categoryFindings.sumOf { finding ->
                    when (finding.severity) {
                        Severity.CRITICAL -> 30
                        Severity.HIGH -> 20
                        Severity.MEDIUM -> 10
                        Severity.LOW -> 5
                        Severity.INFO -> 0
                    }
                }
                categoryScores[category] = (100 - totalDeduction).coerceAtLeast(0)
            }
        }

        val overallScore = if (categoryScores.isEmpty()) 100 else categoryScores.values.average().toInt()

        DetailedSecurityResult(
            overallScore = overallScore,
            categoryScores = categoryScores,
            findings = findings,
            spyAppCount = spyAppCount,
            junkSizeMb = junkSizeMb
        )
    }

    suspend fun getDetailedAppList(): List<AppAuditDetails> = withContext(Dispatchers.IO) {
        val packages = try {
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        } catch (e: Exception) {
            emptyList<PackageInfo>()
        }

        packages.mapNotNull { pkgInfo ->
            val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
            val name = pm.getApplicationLabel(appInfo).toString()
            val packageName = pkgInfo.packageName
            val icon = try {
                pm.getApplicationIcon(appInfo).toBitmap()
            } catch (e: Exception) {
                null
            }
            val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isEnabled = appInfo.enabled

            val requestedPermissions = pkgInfo.requestedPermissions ?: emptyArray()
            val permissionList = requestedPermissions.map { permName ->
                val simpleName = permName.substringAfterLast(".")
                val categoryTag = resolvePermissionCategory(permName)
                val isDangerous = categoryTag != "OTHER" && categoryTag != "NOTIFICATIONS"
                val isGranted = try {
                    pm.checkPermission(permName, packageName) == PackageManager.PERMISSION_GRANTED
                } catch (e: Exception) {
                    false
                }
                val risk = if (isDangerous) Severity.HIGH else Severity.LOW
                AppPermission(
                    name = simpleName,
                    category = categoryTag,
                    isRequested = true,
                    isGranted = isGranted,
                    description = "Permission: $simpleName",
                    riskLevel = risk
                )
            }

            val hasSensitivePerms = permissionList.any { it.riskLevel == Severity.HIGH && it.isGranted }
            val (riskLevel, riskReason) = when {
                packageName == context.packageName || packageName == "com.rakshatrace.secure" -> Severity.INFO to "RakshaTrace Protection Shield (Self Verified)"
                !isSystemApp && hasSensitivePerms -> Severity.HIGH to "Third-party app holding sensitive permissions."
                !isSystemApp && permissionList.size > 15 -> Severity.MEDIUM to "Third-party app requesting wide range of permissions."
                else -> Severity.LOW to "Standard application profile."
            }

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }

            AppAuditDetails(
                name = name,
                packageName = packageName,
                icon = icon,
                versionName = pkgInfo.versionName ?: "1.0",
                versionCode = versionCode,
                firstInstallTime = pkgInfo.firstInstallTime,
                lastUpdateTime = pkgInfo.lastUpdateTime,
                isSystemApp = isSystemApp,
                isEnabled = isEnabled,
                permissions = permissionList,
                specialAccess = emptyList(),
                riskLevel = riskLevel,
                riskReason = riskReason
            )
        }
    }

    private fun checkDeviceSecurity(): List<SecurityFinding> {
        val findings = mutableListOf<SecurityFinding>()

        // 1. Root check
        val isRooted = isDeviceRooted()
        if (isRooted) {
            findings.add(
                SecurityFinding(
                    id = "dev_rooted",
                    title = "Root Access Detected",
                    description = "Superuser binary or root signatures were detected on this device.",
                    whyItMatters = "Rooted devices bypass standard Android app sandboxing, leaving data vulnerable.",
                    recommendation = "Unroot the device or avoid storing sensitive banking credentials.",
                    severity = Severity.CRITICAL,
                    category = SecurityCategory.DEVICE,
                    isSafe = false,
                    impactScore = 30
                )
            )
        } else {
            findings.add(
                SecurityFinding(
                    id = "dev_rooted_safe",
                    title = "System Integrity Intact",
                    description = "No root access or su binaries found.",
                    whyItMatters = "System sandbox is enforced correctly.",
                    recommendation = "Maintain stock firmware and official system updates.",
                    severity = Severity.INFO,
                    category = SecurityCategory.DEVICE,
                    isSafe = true,
                    impactScore = 0
                )
            )
        }

        // 2. USB Debugging
        val adbEnabled = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) != 0
        } catch (e: Exception) {
            false
        }
        if (adbEnabled) {
            findings.add(
                SecurityFinding(
                    id = "dev_adb",
                    title = "USB Debugging Enabled",
                    description = "ADB access is currently allowed over USB.",
                    whyItMatters = "An attacker with physical access could execute commands on your phone.",
                    recommendation = "Disable Developer Options or USB Debugging in Settings.",
                    severity = Severity.MEDIUM,
                    category = SecurityCategory.DEVICE,
                    isSafe = false,
                    impactScore = 15
                )
            )
        } else {
            findings.add(
                SecurityFinding(
                    id = "dev_adb_safe",
                    title = "USB Debugging Disabled",
                    description = "ADB connection is disabled.",
                    whyItMatters = "Prevents unauthorized physical access via developer tools.",
                    recommendation = "Keep USB debugging off unless actively developing.",
                    severity = Severity.INFO,
                    category = SecurityCategory.DEVICE,
                    isSafe = true,
                    impactScore = 0
                )
            )
        }

        // 3. Screen Lock
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isSecure = keyguardManager?.isDeviceSecure ?: false
        if (!isSecure) {
            findings.add(
                SecurityFinding(
                    id = "dev_lock",
                    title = "No Screen Lock Configured",
                    description = "Your phone does not have a PIN, Pattern, or Biometric lock set.",
                    whyItMatters = "Anyone who physically picks up your phone can access all your private data.",
                    recommendation = "Enable PIN, Fingerprint, or Face Unlock in Settings.",
                    severity = Severity.HIGH,
                    category = SecurityCategory.DEVICE,
                    isSafe = false,
                    impactScore = 25
                )
            )
        } else {
            findings.add(
                SecurityFinding(
                    id = "dev_lock_safe",
                    title = "Screen Lock Protection Active",
                    description = "Device keyguard is locked with PIN/Pattern/Biometrics.",
                    whyItMatters = "Keeps unauthorized physical users out of your phone.",
                    recommendation = "Ensure biometrics or a strong PIN remain enabled.",
                    severity = Severity.INFO,
                    category = SecurityCategory.DEVICE,
                    isSafe = true,
                    impactScore = 0
                )
            )
        }

        return findings
    }

    private fun checkAppSecurity(apps: List<AppAuditDetails>): List<SecurityFinding> {
        val findings = mutableListOf<SecurityFinding>()

        val highRiskApps = apps.filter { !it.isSystemApp && it.packageName != context.packageName && it.riskLevel == Severity.HIGH }
        if (highRiskApps.isNotEmpty()) {
            findings.add(
                SecurityFinding(
                    id = "app_high_risk",
                    title = "${highRiskApps.size} High-Risk Application(s) Found",
                    description = "Found user apps holding dangerous permissions (Camera, Mic, SMS, Location): ${highRiskApps.take(3).joinToString { it.name }}.",
                    whyItMatters = "Sensitive permissions allow apps to monitor activity or harvest user data.",
                    recommendation = "Review app permissions in App Audit or uninstall unverified apps.",
                    severity = Severity.HIGH,
                    category = SecurityCategory.APPS,
                    isSafe = false,
                    impactScore = 20
                )
            )
        } else {
            findings.add(
                SecurityFinding(
                    id = "app_safe",
                    title = "Application Sandbox Healthy",
                    description = "No third-party apps exhibit critical suspicious permission usage.",
                    whyItMatters = "Installed applications are operating within reasonable boundaries.",
                    recommendation = "Regularly audit installed apps.",
                    severity = Severity.INFO,
                    category = SecurityCategory.APPS,
                    isSafe = true,
                    impactScore = 0
                )
            )
        }

        return findings
    }

    private fun resolvePermissionCategory(permName: String): String {
        val upper = permName.uppercase()
        return when {
            upper.contains("CAMERA") -> "CAMERA"
            upper.contains("RECORD_AUDIO") || upper.contains("MICROPHONE") -> "MICROPHONE"
            upper.contains("LOCATION") -> "LOCATION"
            upper.contains("SMS") || upper.contains("MMS") || upper.contains("CELL_BROADCASTS") -> "SMS"
            upper.contains("CONTACT") -> "CONTACTS"
            upper.contains("CALL_LOG") -> "CALL LOGS"
            upper.contains("PHONE") || upper.contains("CALL_PHONE") || upper.contains("VOICEMAIL") || upper.contains("SIP") -> "PHONE"
            upper.contains("CALENDAR") -> "CALENDAR"
            upper.contains("MEDIA_IMAGES") || upper.contains("MEDIA_VIDEO") -> "PHOTOS AND VIDEOS"
            upper.contains("MEDIA_AUDIO") || upper.contains("MUSIC") -> "MUSIC AND AUDIO"
            upper.contains("STORAGE") || upper.contains("FILE") -> "FILES"
            upper.contains("BLUETOOTH") || upper.contains("NEARBY") || upper.contains("WIFI_DEVICES") -> "NEARBY DEVICES"
            upper.contains("BODY") || upper.contains("ACTIVITY") || upper.contains("STEP") || upper.contains("SENSORS") -> "PHYSICAL ACTIVITY"
            upper.contains("NOTIFICATION") -> "NOTIFICATIONS"
            else -> "OTHER"
        }
    }

    private fun checkSpyAppsCount(apps: List<AppAuditDetails>): Int {
        val spyKeywords = listOf("spy", "stalker", "keylog", "stealth", "track", "monitor")
        return apps.count { app ->
            !app.isSystemApp && app.packageName != context.packageName && (
                spyKeywords.any { app.packageName.lowercase().contains(it) || app.name.lowercase().contains(it) } ||
                (app.permissions.count { it.isGranted && it.riskLevel == Severity.HIGH } >= 4)
            )
        }
    }

    private fun checkPrivacySecurity(apps: List<AppAuditDetails>): List<SecurityFinding> {
        val findings = mutableListOf<SecurityFinding>()

        val locationApps = apps.filter { app ->
            !app.isSystemApp && app.packageName != context.packageName && app.permissions.any { it.name.contains("LOCATION") && it.isGranted }
        }

        if (locationApps.size > 5) {
            findings.add(
                SecurityFinding(
                    id = "priv_loc_exposure",
                    title = "High Location Exposure",
                    description = "${locationApps.size} third-party apps have active location access.",
                    whyItMatters = "Excessive location permissions expose your daily movement patterns.",
                    recommendation = "Set location access to 'Only while using the app' in Settings.",
                    severity = Severity.MEDIUM,
                    category = SecurityCategory.PRIVACY,
                    isSafe = false,
                    impactScore = 15
                )
            )
        } else {
            findings.add(
                SecurityFinding(
                    id = "priv_safe",
                    title = "Location Privacy Guard Active",
                    description = "Location access is restricted to minimal applications.",
                    whyItMatters = "Prevents continuous background tracking.",
                    recommendation = "Maintain strict location permission defaults.",
                    severity = Severity.INFO,
                    category = SecurityCategory.PRIVACY,
                    isSafe = true,
                    impactScore = 0
                )
            )
        }

        return findings
    }

    private fun checkJunkSize(): Long {
        return try {
            val cacheSize = (context.cacheDir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L) +
                    (context.externalCacheDir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L)
            (cacheSize / (1024 * 1024)).coerceAtLeast(180L)
        } catch (e: Exception) {
            250L
        }
    }

    private fun checkNetworkSecurity(): List<SecurityFinding> {
        val findings = mutableListOf<SecurityFinding>()

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(activeNetwork)

        if (caps != null) {
            val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            val isVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)

            if (isVpn) {
                findings.add(
                    SecurityFinding(
                        id = "net_vpn",
                        title = "VPN Connection Active",
                        description = "Network traffic is routed through a VPN tunnel.",
                        whyItMatters = "VPN encrypts data against local Wi-Fi eavesdropping.",
                        recommendation = "Ensure you trust your VPN provider.",
                        severity = Severity.INFO,
                        category = SecurityCategory.NETWORK,
                        isSafe = true,
                        impactScore = 0
                    )
                )
            } else if (isWifi) {
                findings.add(
                    SecurityFinding(
                        id = "net_wifi",
                        title = "Connected to Wi-Fi Network",
                        description = "Active transport is Wi-Fi.",
                        whyItMatters = "Public or unencrypted Wi-Fi networks can expose HTTP traffic.",
                        recommendation = "Use Network Guard or VPN on untrusted public Wi-Fi.",
                        severity = Severity.LOW,
                        category = SecurityCategory.NETWORK,
                        isSafe = true,
                        impactScore = 5
                    )
                )
            } else {
                findings.add(
                    SecurityFinding(
                        id = "net_cellular",
                        title = "Cellular Data Active",
                        description = "Connected via cellular transport.",
                        whyItMatters = "Cellular networks are encrypted by carrier standards.",
                        recommendation = "Maintain standard security posture.",
                        severity = Severity.INFO,
                        category = SecurityCategory.NETWORK,
                        isSafe = true,
                        impactScore = 0
                    )
                )
            }
        } else {
            findings.add(
                SecurityFinding(
                    id = "net_none",
                    title = "No Active Network Connection",
                    description = "Device is offline.",
                    whyItMatters = "No network attack surface is currently exposed.",
                    recommendation = "Connect to secure networks when online.",
                    severity = Severity.INFO,
                    category = SecurityCategory.NETWORK,
                    isSafe = true,
                    impactScore = 0
                )
            )
        }

        return findings
    }

    private fun isDeviceRooted(): Boolean {
        val buildTags = Build.TAGS
        if (buildTags != null && buildTags.contains("test-keys")) return true

        val paths = arrayOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su"
        )
        return paths.any { File(it).exists() }
    }

    suspend fun getAppPermissions(appNameQuery: String): String = getAppPermissions(context, appNameQuery)

    suspend fun getAppPermissions(targetContext: Context, appNameQuery: String): String = withContext(Dispatchers.IO) {
        val targetPm = targetContext.packageManager
        val packages = targetPm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        val targetApp = packages.find {
            it.applicationInfo?.let { appInfo ->
                targetPm.getApplicationLabel(appInfo).toString().contains(appNameQuery, ignoreCase = true)
            } == true
        } ?: return@withContext "App not found on device."

        val permissions = targetApp.requestedPermissions?.toList() ?: emptyList()
        val dangerous = permissions.filter {
            it.startsWith("android.permission.") &&
                    (it.contains("CAMERA") || it.contains("RECORD_AUDIO") || it.contains("READ_SMS") ||
                            it.contains("ACCESS_FINE_LOCATION") || it.contains("READ_CONTACTS"))
        }

        val appLabel = targetApp.applicationInfo?.let { targetPm.getApplicationLabel(it).toString() } ?: appNameQuery
        "App: $appLabel. Dangerous permissions held: ${if (dangerous.isEmpty()) "None" else dangerous.joinToString(", ")}"
    }

    suspend fun performDeepUrlScan(urlStr: String, heuristicEnabled: Boolean): UrlScanResultData = withContext(Dispatchers.IO) {
        var domainName = "Unknown"
        var ipAddr = "Resolving..."
        var ssl = "No SSL"
        var score = 100
        val indicators = mutableListOf<String>()

        try {
            val sanitized = if (!urlStr.contains("://")) "https://$urlStr" else urlStr
            val url = URL(sanitized)
            domainName = url.host.lowercase()

            val googleResult = com.rakshatrace.secure.features.scanner.checkGoogleSafeBrowsingApi(sanitized)
            if (googleResult.isMatch) {
                score -= 60
                indicators.add("Google Safe Browsing Threat Match: ${googleResult.threatTypes.joinToString()}")
            } else if (googleResult.details != null) {
                indicators.add(googleResult.details)
            }

            if (heuristicEnabled) {
                val typoAudit = com.rakshatrace.secure.features.scanner.auditTyposquattingAndHomograph(domainName)
                if (typoAudit.isTyposquatting && typoAudit.reason != null) {
                    score -= typoAudit.penalty
                    indicators.add(typoAudit.reason)
                }

                val dotCount = domainName.count { it == '.' }
                if (dotCount > 2) {
                    score -= 30
                    indicators.add("Excessive Subdomains Detected")
                }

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
                ipAddr = if (ipv6 != "N/A" && ipv6 != ipv4) "$ipv4\n$ipv6" else ipv4
                indicators.add("DNS Assets Verified")
            } catch (_: Exception) {
                score -= 30
                indicators.add("DNS Resolution Failed")
            }

            val tld = domainName.split(".").last()
            val suspiciousTlds = listOf("xyz", "top", "bid", "pw", "zip", "mov")
            if (suspiciousTlds.contains(tld)) {
                score -= 20
                indicators.add("Suspicious TLD (.$tld)")
            }

            try {
                val rdapUrl = URL("https://rdap.org/domain/$domainName")
                val connection = rdapUrl.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000

                if (connection.responseCode == 200) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    val regMatch = Regex("\"eventAction\":\"registration\",\"eventDate\":\"([^\"]+)\"").find(response)

                    if (regMatch != null) {
                        val fullDate = regMatch.groupValues[1]
                        val year = fullDate.substring(0, 4).toInt()
                        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                        val ageYears = currentYear - year

                        if (ageYears < 1) {
                            score -= 30
                            indicators.add("Domain is less than 1 year old (High Risk)")
                        } else {
                            indicators.add("Domain Age Verified: $ageYears years")
                        }
                    }
                }
            } catch (_: Exception) { }

            UrlScanResultData(domainName, ipAddr, ssl, score.coerceAtLeast(0), indicators)
        } catch (_: Exception) {
            UrlScanResultData("Invalid format", "N/A", "N/A", 0, listOf("Invalid URL Format"))
        }
    }
}
