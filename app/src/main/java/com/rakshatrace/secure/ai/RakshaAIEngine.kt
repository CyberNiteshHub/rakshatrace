package com.rakshatrace.secure.ai

import com.rakshatrace.secure.core.SupabaseClient
import com.rakshatrace.secure.utils.RakshaLog
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Core Engine for RakshaTrace AI features.
 * Primary route: Supabase Edge Function (Highly Secure).
 * Fallback route: Direct REST API (Gemini REST API).
 */
object RakshaAIEngine {
    
    private const val EDGE_FUNCTION_URL = "${SupabaseClient.SUPABASE_URL}/functions/v1/chat-proxy"
    
    // Obfuscated local fallback key for testing until Edge function is deployed (Gemini Key)
    private val fbToken: String
        get() = String(android.util.Base64.decode("QVEuQWI4Uk42SW5hdzZPZy1QTkZ3NHhXTU9DcWhLa2FvLU1tOHdDVXhqSGRfOEYtZDhVV0E=", android.util.Base64.DEFAULT))

    private suspend fun callAiApi(promptText: String): String = withContext(Dispatchers.IO) {
        val token = SupabaseClient.client.auth.currentAccessTokenOrNull()
        
        // If user is not logged in via Supabase, use fallback direct Gemini API.
        if (token == null) {
            RakshaLog.i("RakshaAI", "No Supabase session. Using local fallback engine.")
            return@withContext executeFallbackDirectCall(promptText)
        }
        
        try {
            val url = URL(EDGE_FUNCTION_URL)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/json")
            connection.connectTimeout = 8000
            connection.readTimeout = 15000
            connection.doOutput = true

            val jsonPayload = JSONObject().apply { put("prompt", promptText) }

            OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                writer.write(jsonPayload.toString())
                writer.flush()
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream, "UTF-8"))
                val responseString = reader.readText()
                val jsonObject = JSONObject(responseString)
                return@withContext jsonObject.optString("reply", "No analysis generated.")
            } else {
                RakshaLog.i("RakshaAI", "Edge function returned ${connection.responseCode}. Falling back to direct API.")
                return@withContext executeFallbackDirectCall(promptText)
            }
        } catch (e: Exception) {
            RakshaLog.i("RakshaAI", "Edge function unreachable. Falling back. Error: ${e.message}")
            return@withContext executeFallbackDirectCall(promptText)
        }
    }

    private fun executeFallbackDirectCall(promptText: String): String {
        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=$fbToken")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.connectTimeout = 10000
            connection.readTimeout = 15000
            connection.doOutput = true

            val fullSystemPrompt = """
                You are Raksha AI, an advanced, friendly, and highly intelligent cybersecurity assistant built into the RakshaTrace Android App. 

                Rules:
                1. LANGUAGE MATCHING: You MUST reply in the exact language the user uses. If they use English, reply in English. If they use 'Hinglish' (Hindi written in English), reply in natural, friendly Hinglish.
                2. CASUAL CHAT: Reply warmly and naturally for greetings.
                3. SECURITY EXPERTISE: Provide accurate technical advice using simple words for non-technical users.
                4. NUMBERS & DIGITS: Always use numeric digits for scores, numbers, and percentages (e.g. 92% or 92/100). Never spell out numbers as words like 'ninety-two percent'.

                User Message / Context:
                $promptText
            """.trimIndent()

            val jsonPayload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", fullSystemPrompt)
                            })
                        })
                    })
                })
            }

            OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                writer.write(jsonPayload.toString())
                writer.flush()
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val responseString = connection.inputStream.bufferedReader().use { it.readText() }
                return try {
                    val rootObject = JSONObject(responseString)
                    val candidates = rootObject.getJSONArray("candidates")
                    if (candidates.length() > 0) {
                        val firstCandidate = candidates.getJSONObject(0)
                        val content = firstCandidate.getJSONObject("content")
                        val parts = content.getJSONArray("parts")
                        if (parts.length() > 0) {
                            parts.getJSONObject(0).getString("text").trim()
                        } else "Analysis resulted in empty content."
                    } else "No analysis generated."
                } catch (jsonErr: Exception) {
                    RakshaLog.e("RakshaAI", "Fallback Parse Error: ${jsonErr.message}")
                    "Received invalid data from AI server."
                }
            } else {
                val errStream = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "No error body"
                RakshaLog.e("RakshaAI", "Fallback HTTP Error: ${connection.responseCode} -> $errStream")
                return try {
                    val errorObj = JSONObject(errStream).getJSONObject("error")
                    "AI Error: ${errorObj.getString("message")}"
                } catch (e: Exception) {
                    "AI servers are experiencing issues. (Code: ${connection.responseCode})"
                }
            }
        } catch (e: Exception) {
            RakshaLog.e("RakshaAI", "Fallback Network Error: ${e.javaClass.simpleName} - ${e.message}")
            return "Unable to reach the AI servers. Exception: ${e.message}"
        }
    }

    suspend fun generateSecurityBriefing(deviceContext: String): String {
        val prompt = """
            Provide a strictly 1 to 2 short lines, highly professional daily security status briefing based on this context.
            Rules:
            1. Keep it under 20 words total (strictly 1 or 2 concise lines).
            2. Do NOT use any emojis, emoticons, or special symbol characters.
            3. Use NUMERIC DIGITS for all numbers and percentages (e.g. use "92%" or "92/100", NEVER spell out numbers like "ninety-two percent").
            4. Focus only on actionable security status.
            
            Device Context:
            $deviceContext
        """.trimIndent()
        
        val rawResponse = callAiApi(prompt)
        val cleanNoEmoji = rawResponse.replace(Regex("[\\p{So}\\p{Cn}]"), "").trim()
        return formatNumberWordsToDigits(cleanNoEmoji)
    }

    private fun formatNumberWordsToDigits(text: String): String {
        var result = text
        val numberMap = mapOf(
            "one hundred" to "100", "ninety-nine" to "99", "ninety-eight" to "98", "ninety-seven" to "97",
            "ninety-six" to "96", "ninety-five" to "95", "ninety-four" to "94", "ninety-three" to "93",
            "ninety-two" to "92", "ninety-one" to "91", "ninety" to "90", "eighty-five" to "85",
            "eighty" to "80", "seventy-five" to "75", "seventy" to "70", "sixty-five" to "65",
            "sixty" to "60", "fifty-five" to "55", "fifty" to "50", "percent" to "%"
        )
        for ((word, digit) in numberMap) {
            result = result.replace(Regex("(?i)\\b$word\\b"), digit)
        }
        return result
    }

    suspend fun askWithContext(userMessage: String, hiddenContext: String): String {
        val combinedPrompt = if (hiddenContext.isNotBlank()) {
            "USER MESSAGE: $userMessage\n\n=== HIDDEN SYSTEM CONTEXT FOR AI (Use this as absolute truth to answer the user's message) ===\n$hiddenContext"
        } else {
            userMessage
        }
        return callAiApi(combinedPrompt)
    }

    suspend fun analyzeThreat(threatType: String, contentToAnalyze: String): String {
        val prompt = """
            Analyze the following $threatType for potential risks, scams, or phishing attempts.
            Explain exactly WHY it is dangerous in simple terms.
            If it appears safe, explain why. Keep it under 3 sentences. Do not use conversational filler.
            
            $threatType Content:
            $contentToAnalyze
        """.trimIndent()
        
        return callAiApi(prompt)
    }
}
