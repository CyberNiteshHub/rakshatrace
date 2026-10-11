package com.rakshatrace.secure.ai

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date

/**
 * RAG (Retrieval-Augmented Generation) Engine for Raksha AI.
 * This class silently intercepts user messages, looks for URLs or App names,
 * and runs background security scans to feed real data to the AI prompt.
 */
object RakshaAIContext {

    suspend fun extractContext(context: Context, userMessage: String): String {
        val urls = extractUrls(userMessage)
        val apps = extractPotentialAppNames(userMessage)

        var contextData = ""

        if (urls.isNotEmpty()) {
            contextData += "[BACKGROUND SYSTEM SCAN - URLS]\n"
            urls.forEach { url ->
                val result = scanUrl(url)
                contextData += "URL: $url | Safety Score: ${result.safetyScore}/100 | SSL: ${result.sslStatus} | Threat Indicators: ${if (result.indicators.isEmpty()) "None" else result.indicators.joinToString(", ")}\n"
            }
            contextData += "\n"
        }

        if (apps.isNotEmpty()) {
            contextData += "[BACKGROUND SYSTEM SCAN - APPS INSTALLED ON DEVICE]\n"
            apps.forEach { app ->
                val perms = getAppPermissions(context, app)
                if (perms.isNotEmpty()) {
                    contextData += "App Name: $app | Dangerous Permissions Held: $perms\n"
                }
            }
            contextData += "\n"
        }

        return contextData.trim()
    }

    private fun extractUrls(text: String): List<String> {
        val urlRegex = "(?i)\\b((?:https?://|www\\d{0,3}[.]|[a-z0-9.\\-]+[.][a-z]{2,4}/)(?:[^\\s()<>]+|\\((?:[^\\s()<>]+|(?:\\([^\\s()<>]+\\)))*\\))+(?:\\((?:[^\\s()<>]+|(?:\\([^\\s()<>]+\\)))*\\)|[^\\s`!()\\[\\]{};:'\".,<>?«»“”‘’]))".toRegex()
        return urlRegex.findAll(text).map { it.value }.toList()
    }

    private fun extractPotentialAppNames(text: String): List<String> {
        val commonApps = listOf("whatsapp", "facebook", "instagram", "snapchat", "chrome", "tiktok", "telegram", "messenger", "twitter", "x")
        val words = text.lowercase().split(Regex("\\s+"))
        return commonApps.filter { words.contains(it) }
    }

    private suspend fun scanUrl(urlStr: String): UrlScanData = withContext(Dispatchers.IO) {
        var ssl = "No SSL"
        var score = 100
        val indicators = mutableListOf<String>()

        try {
            val sanitized = if (!urlStr.contains("://")) "https://$urlStr" else urlStr
            val url = URL(sanitized)
            val domainName = url.host.lowercase()

            if (url.protocol == "https") {
                ssl = "Valid SSL"
            } else {
                ssl = "Insecure (HTTP)"
                score -= 20
                indicators.add("Unencrypted Protocol")
            }

            val suspiciousTlds = listOf("xyz", "top", "bid", "pw", "zip", "mov")
            if (suspiciousTlds.contains(domainName.split(".").last())) {
                score -= 20
                indicators.add("Suspicious TLD")
            }

            try {
                val rdapUrl = URL("https://rdap.org/domain/$domainName")
                val connection = rdapUrl.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 3000
                if (connection.responseCode == 200) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    val regMatch = Regex("\"eventAction\":\"registration\",\"eventDate\":\"([^\"]+)\"").find(response)
                    if (regMatch != null) {
                        val year = regMatch.groupValues[1].substring(0, 4).toInt()
                        val age = (Date().year + 1900) - year
                        if (age < 1) {
                            score -= 30
                            indicators.add("Domain less than 1 year old")
                        }
                    }
                }
            } catch (e: Exception) {}

            return@withContext UrlScanData(ssl, score, indicators)
        } catch (e: Exception) {
            return@withContext UrlScanData("Unknown", 0, listOf("Invalid URL Format"))
        }
    }

    private fun getAppPermissions(context: Context, appNameQuery: String): String {
        try {
            val pm = context.packageManager
            val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
            val targetApp = packages.find {
                it.applicationInfo?.let { appInfo ->
                    pm.getApplicationLabel(appInfo).toString().contains(appNameQuery, ignoreCase = true)
                } == true
            } ?: return ""

            val permissions = targetApp.requestedPermissions?.toList() ?: emptyList()
            val dangerous = permissions.filter { 
                it.startsWith("android.permission.") && 
                (it.contains("CAMERA") || it.contains("RECORD_AUDIO") || it.contains("READ_SMS") || it.contains("ACCESS_FINE_LOCATION") || it.contains("READ_CONTACTS")) 
            }
            
            return if (dangerous.isEmpty()) "None" else dangerous.joinToString(", ") { it.substringAfterLast(".") }
        } catch (e: Exception) {
            return ""
        }
    }
}

data class UrlScanData(val sslStatus: String, val safetyScore: Int, val indicators: List<String>)
