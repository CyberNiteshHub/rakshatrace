package com.rakshatrace.secure.ai

import com.rakshatrace.secure.core.SupabaseClient
import com.rakshatrace.secure.utils.RakshaLog
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Core Engine for RakshaTrace AI features.
 * Primary route: Supabase Edge Function (Highly Secure).
 * Fallback route: Direct REST API (For local testing/developer bypass).
 */
object RakshaAIEngine {
    
    private const val EDGE_FUNCTION_URL = "${SupabaseClient.SUPABASE_URL}/functions/v1/chat-proxy"
    
    // Obfuscated local fallback key for testing until Edge function is deployed (Gemini Key)
    private val fbToken: String
        get() = String(android.util.Base64.decode("QVEuQWI4Uk42SW5hdzZPZy1QTkZ3NHhXTU9DcWhLa2FvLU1tOHdDVXhqSGRfOEYtZDhVV0E=", android.util.Base64.DEFAULT))

    private suspend fun callAiApi(promptText: String): String = withContext(Dispatchers.IO) {
        val token = SupabaseClient.client.auth.currentAccessTokenOrNull()
        
        // If user is not logged in via Supabase (e.g. using Dev Bypass), use fallback.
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

            val cleanPrompt = promptText.replace("\"", "\\\"").replace("\n", " ")
            val jsonPayload = JSONObject().apply { put("prompt", cleanPrompt) }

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
                // If the Edge function fails (e.g., not deployed yet), fail over to direct API
                RakshaLog.i("RakshaAI", "Edge function returned ${connection.responseCode}. Falling back to direct API.")
                return@withContext executeFallbackDirectCall(promptText)
            }
        } catch (e: Exception) {
            RakshaLog.i("RakshaAI", "Edge function unreachable. Falling back. Error: ${e.message}")
            return@withContext executeFallbackDirectCall(promptText)
        }
    }

    /**
     * Fallback mechanism to ensure the presentation works even if the backend isn't deployed.
     */
    private fun executeFallbackDirectCall(promptText: String): String {
        try {
            // FIXED MODEL NAME: Using the Google-mandated version 'gemini-3.5-flash-lite' as per their explicit error message.
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=$fbToken")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.doOutput = true

            val cleanPrompt = promptText.replace("\"", "\\\"").replace("\n", " ")
            val fullPrompt = """
                You are Raksha AI, an advanced, friendly, and highly intelligent cybersecurity assistant built into the RakshaTrace Android App. 

                Rules:
                1. LANGUAGE MATCHING: You MUST reply in the exact language the user uses. If they use English, reply in English. If they use 'Hinglish' (Hindi written in English like 'kaise ho' or 'bhai kaisa hai'), you MUST reply in natural, friendly Hinglish.
                2. CASUAL CHAT: If the user says hello, greets you, or makes casual conversation, reply warmly and naturally like a helpful human assistant. Do NOT analyze their greeting for malware or security risks. Just say hello back and ask how you can help secure their device.
                3. SECURITY EXPERTISE: If the user asks about scams, links, permissions, viruses, or hacking, provide deep, highly detailed, and accurate technical advice. Use simple words so non-technical users can understand.
                4. FORMATTING: Use emojis, bullet points, and short paragraphs to make your answer easy to read on a mobile screen.

                User Message: $cleanPrompt
                Raksha AI Response:
            """.trimIndent().replace("\"", "\\\"").replace("\n", " ")
            
            val payload = """
                {
                  "contents": [{
                    "parts": [{"text": "$fullPrompt"}]
                  }]
                }
            """.trimIndent()

            OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                writer.write(payload)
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
                
                // Expose exactly what Google says in the Chat UI for instant debugging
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


    /**
     * Generates a security briefing based on the provided context.
     */
    suspend fun generateSecurityBriefing(deviceContext: String): String {
        val prompt = """
            Provide a very brief (2 sentences), personalized daily security briefing.
            Use the provided device context to give specific, actionable advice.
            Do not introduce yourself, just provide the briefing.
            
            Device Context:
            $deviceContext
        """.trimIndent()
        
        return callAiApi(prompt)
    }

    suspend fun askWithContext(userMessage: String, hiddenContext: String): String {
        val combinedPrompt = if (hiddenContext.isNotBlank()) {
            "USER MESSAGE: $userMessage\n\n=== HIDDEN SYSTEM CONTEXT FOR AI (Use this as absolute truth to answer the user's message) ===\n$hiddenContext"
        } else {
            userMessage
        }
        return callAiApi(combinedPrompt)
    }

    /**
     * Analyzes a specific URL or SMS for phishing indicators.
     */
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
