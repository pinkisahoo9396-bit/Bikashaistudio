package com.example.samyambrain

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Optional live reasoning bridge backed by Firebase AI Logic (no API key required).
 * Strictly gated by [SamyamDecisionEngine] before calling Gemini.
 * Never fabricates mock AI responses when offline or unavailable.
 */
object SamyamReasoningClient {

    private const val PRIMARY_MODEL = "gemini-3.5-flash-lite"

    suspend fun analyzeWithSamyamGuard(prompt: String): Result<String> = withContext(Dispatchers.IO) {
        val gate = SamyamDecisionEngine.evaluate(SamyamDecisionInput(actionSummary = prompt))
        if (gate.verdict == SamyamDecisionVerdict.STOP_WITH_REASON) {
            return@withContext Result.failure(IllegalArgumentException(gate.reason))
        }
        if (prompt.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a prompt to analyze."))
        }
        runCatching {
            val systemPrefix = """
                You are the Supreme Samyam Brain planner for BIKASH AI STUDIO.
                Follow SATYA (truthfulness), SAMYAM (₹0.00 cost cap), VIVEK, JIMMEDARI, MANAV KALYAN, SURAKSHA, and TRANSPARENCY.
                Distinguish VERIFIED FACTS, ESTIMATES, and PREDICTIONS. Never claim 'world's first' without proof, and never fabricate metrics or revenue.
            """.trimIndent()
            val model = Firebase.ai.generativeModel(modelName = PRIMARY_MODEL)
            val response = model.generateContent(
                content {
                    text("$systemPrefix\n\nTask:\n${prompt.trim()}")
                }
            )
            response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Empty response from Firebase AI Logic.")
        }
    }
}
