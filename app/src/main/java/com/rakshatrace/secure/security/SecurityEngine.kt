package com.rakshatrace.secure.security

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.rakshatrace.secure.domain.model.*
import com.rakshatrace.secure.utils.RakshaLog
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

class SecurityEngine(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    suspend fun runFullScan(onProgress: (Float, String) -> Unit): DetailedSecurityResult = withContext(Dispatchers.IO) {
        val findings = mutableListOf<SecurityFinding>()
        
        // Helper for smooth, simulated micro-progress
        suspend fun smoothProgress(target: Float, message: String) {
            val current = target - 0.1f
            for (i in 1..10) {
                onProgress(current + (i * 0.01f), message)
                delay(80)
                suspend fun getAppPermissions(context: Context, appNameQuery: String): String = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        val targetApp = packages.find { 
            it.applicationInfo?.let { appInfo -> 
                pm.getApplicationLabel(appInfo).toString().contains(appNameQuery, ignoreCase = true) 
            } == true
        }
        
        if (targetApp == null) return@withContext "App not found on device."
        
        val permissions = targetApp.requestedPermissions?.toList() ?: emptyList()
        val dangerous = permissions.filter { it.startsWith("android.permission.") && (it.contains("CAMERA") || it.contains("RECORD_AUDIO") || it.contains("READ_SMS") || it.contains("ACCESS_FINE_LOCATION") || it.contains("READ_CONTACTS")) }
        
        return@withContext "App: ${pm.getApplicationLabel(targetApp.applicationInfo!!)}. Dangerous permissions held: ${if (dangerous.isEmpty()) "None" else dangerous.joinToString(", ")}"
    }

    suspend fun performDeepUrlScan(urlStr: String, heuristicEnabled: Boolean):   aho ye kya hai UrlScanResultData {
        var domainName = "Unknown"
        var ipAddr = "Resolving..."
        var ssl = "No SSL"
        var score = 100
        val indicators = mutableListOf<String>()

        try {
            val sanitized = if (!urlStr.contains("://")) "https://$urlStr" else urlStr
            val url = URL(sanitized)
            domainName = url.host.lowercase()
            
            if (heuristicEnabled) {
                val commonSubstitutions = listOf("0" to "o", "1" to "l", "i" to "l", "v" to "vv")
                if (domainName.any { char -> commonSubstitutions.any { it.first == char.toString() } }) {
                    if (domainName.contains("g00gle") || domainName.contains("amazaon") || domainName.contains("paytmm")) {
                        score -= 40
                        indicators.add("Homograph/Typosquatting Match")
                    }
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
                        val year = fullDate.substring(0, 4)
                        val currentYear = Date().year + 1900
                        val ageYears = currentYear - year.toInt()
                        
                        if (ageYears < 1) {
                            score -= 30
                            indicators.add("Domain is less than 1 year old (High Risk)")
                        } else {
                            indicators.add("Domain Age Verified: $ageYears years")
                        }
                    }
                }
            } catch (e: Exception) { }

        } catch (e: Exception) {
            return UrlScanResultData("Invalid format", "N/A", "N/A", 0, listOf("Invalid URL Format"))
        }

        return UrlScanResultData(domainName, ipAddr, ssl, score.coerceAtLeast(0), indicators)
    }
}

data class UrlScanResultData(
    val domain: String,
    val ipAddress: String,
    val sslStatus: String,
    val safetyScore: Int,
    val indicators: List<String>
)
            suspend fun getAppPermissions(context: Context, appNameQuery: String): String = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        val targetApp = packages.find { 
            it.applicationInfo?.let { appInfo -> 
                pm.getApplicationLabel(appInfo).toString().contains(appNameQuery, ignoreCase = true) 
            } == true
        }
        
        if (targetApp == null) return@withContext "App not found on device."
        
        val permissions = targetApp.requestedPermissions?.toList() ?: emptyList()
        val dangerous = permissions.filter { it.startsWith("android.permission.") && (it.contains("CAMERA") || it.contains("RECORD_AUDIO") || it.contains("READ_SMS") || it.contains("ACCESS_FINE_LOCATION") || it.contains("READ_CONTACTS")) }
        
        return@withContext "App: ${pm.getApplicationLabel(targetApp.applicationInfo!!)}. Dangerous permissions held: ${if (dangerous.isEmpty()) "None" else dangerous.joinToString(", ")}"
    }

    suspend fun performDeepUrlScan(urlStr: String, heuristicEnabled: Boolean): UrlScanResultData {
        var domainName = "Unknown"
        var ipAddr = "Resolving..."
        var ssl = "No SSL"
        var score = 100
        val indicators = mutableListOf<String>()

        try {
            val sanitized = if (!urlStr.contains("://")) "https://$urlStr" else urlStr
            val url = URL(sanitized)
            domainName = url.host.lowercase()
            
            if (heuristicEnabled) {
                val commonSubstitutions = listOf("0" to "o", "1" to "l", "i" to "l", "v" to "vv")
                if (domainName.any { char -> commonSubstitutions.any { it.first == char.toString() } }) {
                    if (domainName.contains("g00gle") || domainName.contains("amazaon") || domainName.contains("paytmm")) {
                        score -= 40
                        indicators.add("Homograph/Typosquatting Match")
                    }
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
                        val year = fullDate.substring(0, 4)
                        val currentYear = Date().year + 1900
                        val ageYears = currentYear - year.toInt()
                        
                        if (ageYears < 1) {
                            score -= 30
                            indicators.add("Domain is less than 1 year old (High Risk)")
                        } else {
                            indicators.add("Domain Age Verified: $ageYears years")
                        }
                    }
                }
            } catch (e: Exception) { }

        } catch (e: Exception) {
            return UrlScanResultData("Invalid format", "N/A", "N/A", 0, listOf("Invalid URL Format"))
        }

        return UrlScanResultData(domainName, ipAddr, ssl, score.coerceAtLeast(0), indicators)
    }
}

data class UrlScanResultData(
    val domain: String,
    val ipAddress: String,
    val sslStatus: String,
    val safetyScore: Int,
    val indicators: List<String>
)

        smoothProgress(0.1f, "Initializing Cyber Guard Engine...")
        smoothProgress(0.2f, "Analyzing Device Integrity...")
        findings.addAll(checkDeviceSecurity())
        
        smoothProgress(0.4f, "Auditing Application Sandbox...")
        val apps = getDetailedAppList()
        findings.addAll(checkAppSecurity(apps))

        smoothProgress(0.6f, "Spyware Exposure Check...")
        val spyAppCount = checkSpyAppsCount()

        smoothProgress(0.7f, "Privacy Exposure Audit...")
        findings.addAll(checkPrivacySecurity(apps))

        smoothProgress(0.8f, "Storage Health Audit...")
        val junkSizeMb = checkJunkSize()

        smoothProgress(0.9f, "Network Guard Analysis...")
        findings.addAll(checkNetworkSecurity())

        onProgress(1.0f, "Finalizing Security Posture...")

        val categoryScores = mutableMapOf<SecurityCategory, Int>()
        SecurityCategory.entries.forEach { category ->
            val categoryFindings = findings.filter { it.category == category     suspend fun getAppPermissions(context: Context, appNameQuery: String): String = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        val targetApp = packages.find { 
            it.applicationInfo?.let { appInfo -> 
                pm.getApplicationLabel(appInfo).toString().contains(appNameQuery, ignoreCase = true) 
            } == true
        }
        
        if (targetApp == null) return@withContext "App not found on device."
        
        val permissions = targetApp.requestedPermissions?.toList() ?: emptyList()
        val dangerous = permissions.filter { it.startsWith("android.permission.") && (it.contains("CAMERA") || it.contains("RECORD_AUDIO") || it.contains("READ_SMS") || it.contains("ACCESS_FINE_LOCATION") || it.contains("READ_CONTACTS")) }
        
        return@withContext "App: ${pm.getApplicationLabel(targetApp.applicationInfo!!)}. Dangerous permissions held: ${if (dangerous.isEmpty()) "None" else dangerous.joinToString(", ")}"
    }

    suspend fun performDeepUrlScan(urlStr: String, heuristicEnabled: Boolean): UrlScanResultData {
        var domainName = "Unknown"
        var ipAddr = "Resolving..."
        var ssl = "No SSL"
        var score = 100
        val indicators = mutableListOf<String>()

        try {
            val sanitized = if (!urlStr.contains("://")) "https://$urlStr" else urlStr
            val url = URL(sanitized)
            domainName = url.host.lowercase()
            
            if (heuristicEnabled) {
                val commonSubstitutions = listOf("0" to "o", "1" to "l", "i" to "l", "v" to "vv")
                if (domainName.any { char -> commonSubstitutions.any { it.first == char.toString() } }) {
                    if (domainName.contains("g00gle") || domainName.contains("amazaon") || domainName.contains("paytmm")) {
                        score -= 40
                        indicators.add("Homograph/Typosquatting Match")
                    }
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
                        val year = fullDate.substring(0, 4)
                        val currentYear = Date().year + 1900
                        val ageYears = currentYear - year.toInt()
                        
                        if (ageYears < 1) {
                            score -= 30
                            indicators.add("Domain is less than 1 year old (High Risk)")
                        } else {
                            indicators.add("Domain Age Verified: $ageYears years")
                        }
                    }
                }
            } catch (e: Exception) { }

        } catch (e: Exception) {
            return UrlScanResultData("Invalid format", "N/A", "N/A", 0, listOf("Invalid URL Format"))
        }

        return UrlScanResultData(domainName, ipAddr, ssl, score.coerceAtLeast(0), indicators)
    }
}

data class UrlScanResultData(
    val domain: String,
    val ipAddress: String,
    val sslStatus: String,
    val safetyScore: Int,
    val indicators: List<String>
)
            if (categoryFindings.isEmpty()) {
                categoryScores[category] = 100
}
}
