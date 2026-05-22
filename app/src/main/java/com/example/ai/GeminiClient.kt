package com.example.ai

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Sends a prompt to the Gemini API and returns the text response.
     * Accessible safely via Coroutines.
     */
    suspend fun generateContent(prompt: String, systemInstruction: String? = null): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API key is placeholder or missing!")
            return@withContext "Error: Chave de API do Gemini não configurada. Por favor, adicione sua chave de API nos Segredos do AI Studio para habilitar a conversa por Inteligência Artificial."
        }

        try {
            val jsonRequest = JSONObject()

            // System Instruction configuration
            if (systemInstruction != null) {
                val systemParts = JSONObject().put("text", systemInstruction)
                val systemContent = JSONObject().put("parts", org.json.JSONArray().put(systemParts))
                jsonRequest.put("systemInstruction", systemContent)
            }

            // User prompt contents
            val userParts = JSONObject().put("text", prompt)
            val userContent = JSONObject().put("parts", org.json.JSONArray().put(userParts))
            val contentsArray = org.json.JSONArray().put(userContent)
            jsonRequest.put("contents", contentsArray)

            // Optional high-quality response configuration
            val generationConfig = JSONObject().put("temperature", 0.7)
            jsonRequest.put("generationConfig", generationConfig)

            val requestBody = jsonRequest.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string()
                if (!response.isSuccessful || bodyStr == null) {
                    Log.e(TAG, "Unsuccessful response or empty body: ${response.code}, body: $bodyStr")
                    return@withContext "Error: Erro na rede da API do Gemini (Http ${response.code})."
                }

                val jsonResponse = JSONObject(bodyStr)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val contentObj = firstCandidate.optJSONObject("content")
                    if (contentObj != null) {
                        val parts = contentObj.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return@withContext parts.getJSONObject(0).optString("text", "Não foi recebida nenhuma mensagem.")
                        }
                    }
                }
                return@withContext "Error: Resposta vazia ou malformada recebida do robô."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini call failed with exception", e)
            return@withContext "Error: Falha na conexão (${e.localizedMessage}). Verifique a sua conexão de internet."
        }
    }

    /**
     * Conducts a specialized English conversation speech roleplay evaluation.
     * Split-token markers make parsing fast, lightweight, and guaranteed safe.
     */
    suspend fun processConversationTurn(
        userMessage: String,
        scenarioContext: String,
        history: List<Pair<String, String>> = emptyList()
    ): ConversationTurnResult {
        // Build conversational context
        val contextPrompt = """
            Você é um assistente de conversação de inglês inteligente e amigável que ajuda alunos brasileiros a praticarem.
            
            Contexto da situação/roleplay atual:
            $scenarioContext
            
            O usuário está interagindo com você. Caso ele cometa erros de gramática, pronúncia escrita ou vocabulário, seja compreensivo e ofereça feedback curto em português após fornecer sua resposta natural de conversação em inglês.
            
            Responda EXATAMENTE no formato com as marcas/tags abaixo:
            [REPLY]
            (sua resposta amigável de conversação em inglês aqui, continuando naturalmente o diálogo)
            [FEEDBACK]
            (suas dicas de vocabulário, correções de gramática ou pronúncia e incentivo ao estudante em português. Se o estudante falar perfeitamente, elogie-o de forma curta)
            
            Aqui está o histórico recente de diálogos (se houver):
            ${history.joinToString("\n") { "${it.first}: ${it.second}" }}
            
            Estudante atual falou: "$userMessage"
        """.trimIndent()

        val response = generateContent(contextPrompt, "You are a native English conversation coach. Always respond in English, then guide with corrections in Portuguese using [REPLY] and [FEEDBACK] tags.")
        
        return if (response.contains("[REPLY]") && response.contains("[FEEDBACK]")) {
            val replyPart = response.substringAfter("[REPLY]").substringBefore("[FEEDBACK]").trim()
            val feedbackPart = response.substringAfter("[FEEDBACK]").trim()
            ConversationTurnResult(replyPart, feedbackPart)
        } else if (response.startsWith("Error:")) {
            ConversationTurnResult("Error: Unable to connect", response)
        } else {
            // Fallback split
            ConversationTurnResult(response, "Excelente conversação! Continue praticando diariamente para expandir seu vocabulário.")
        }
    }

    /**
     * Grammar check tool for student sentences. Output is structured as explanations and corrections.
     */
    suspend fun checkGrammar(sentence: String): GrammarCheckResult {
        val prompt = """
            Como especialista em ensino de língua inglesa para falantes de português brasileiro, examine a seguinte frase fornecida pelo estudante:
            
            Frase a analisar: "$sentence"
            
            Determine se a frase está correta gramaticalmente. Se houver qualquer erro de conjugação, pronomes, preposições ou gírias erradas, explique e forneça as opções de correção corretas de forma clara e amigável.
            
            Responda EXATAMENTE no formato com marcas/tags:
            [IS_CORRECT]
            (TRUE ou FALSE)
            [CORRECTED]
            (Frase ideal corrigida em inglês)
            [EXPLANATION]
            (Uma explicação amigável em português do erro, com dicas de uso real e cotidiano)
        """.trimIndent()

        val response = generateContent(prompt, "You are a specialized ESL English grammar teacher. Always reply using [IS_CORRECT], [CORRECTED], and [EXPLANATION] tags.")

        return if (response.contains("[IS_CORRECT]") && response.contains("[CORRECTED]") && response.contains("[EXPLANATION]")) {
            val isCorrectStr = response.substringAfter("[IS_CORRECT]").substringBefore("[CORRECTED]").trim()
            val corrected = response.substringAfter("[CORRECTED]").substringBefore("[EXPLANATION]").trim()
            val explanation = response.substringAfter("[EXPLANATION]").trim()
            GrammarCheckResult(isCorrectStr.equals("TRUE", ignoreCase = true), corrected, explanation)
        } else {
            GrammarCheckResult(false, sentence, "Dica: Tente falar de forma clara, utilizando preposições e conjugações verbais básicas comuns.")
        }
    }
}

data class ConversationTurnResult(
    val reply: String,
    val feedback: String
)

data class GrammarCheckResult(
    val isCorrect: Boolean,
    val correctedText: String,
    val explanation: String
)
