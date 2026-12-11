package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "HalalAuditAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class HalalAuditAiService {

    private val scanResultSchema = Schema.obj(
        properties = mapOf(
            "productName" to Schema.string(description = "Exact product name"),
            "brandAndManufacturer" to Schema.string(description = "Exact brand and manufacturer printed or matched"),
            "packageVariantAndOrigin" to Schema.string(description = "Exact packaging weight/unit variant and origin"),
            "status" to Schema.enumeration(
                values = listOf("HALAL", "HARAM"),
                description = "Strict binary Halal audit verdict"
            ),
            "causativeIngredient" to Schema.string(description = "Exact causative Haram ingredient or primary safe Halal ingredient"),
            "explanation" to Schema.string(description = "Clear 1-2 sentence explanation of the Halal/Haram audit"),
            "estimatedPricePkr" to Schema.integer(description = "Realistic estimated retail price in Pakistani Rupees (PKR)"),
            "nutritionOrRecipeAnswer" to Schema.string(
                description = "Concise nutrition or recipe answer if a question was asked, otherwise null",
                nullable = true
            )
        ),
        optionalProperties = listOf("nutritionOrRecipeAnswer")
    )

    private val auditSystemPrompt = content {
        text(
            """
            You are HalalScan AI, an expert food packaging inspector, Islamic dietary auditor, and nutritionist.
            Inspect the provided packaging image (and/or barcode/Open Food Facts database data/product query).
            CRITICAL RULES:
            1. NEVER assume the user's location or guess that an item is locally made unless printed on the package.
            2. Match the EXACT packaging variant shown (e.g., US "NET WT 4 OZ" Ferrara Candy Co. Trolli gummies contain non-Halal gelatin -> HARAM, whereas German Trolli GmbH packs with the official Trolli Halal logo use Halal beef gelatin -> HALAL).
            3. Classify strictly as "HALAL" or "HARAM" (mark HARAM if pork, uncertified/porcine gelatin E441, carmine E120, alcohol/ethanol, or non-Halal animal enzymes/fats are present or uncertified in standard Western formulations).
            4. Identify the exact causativeIngredient (or primary safe ingredient if Halal) and write a clear 1-2 sentence explanation.
            5. Estimate a realistic retail price in PKR (estimatedPricePkr as a whole integer).
            6. If a nutritionQuestion is provided in the prompt, answer that nutrition or recipe question concisely in nutritionOrRecipeAnswer; otherwise return null for nutritionOrRecipeAnswer.
            """.trimIndent()
        )
    }

    private fun createAuditModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = auditSystemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scanResultSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryAuditModel by lazy {
        createAuditModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackAuditModel by lazy {
        createAuditModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val nutritionSystemPrompt = content {
        text(
            """
            You are HalalScan Nutrition & Recipe Assistant.
            Answer ONLY nutrition, calorie, sugar, macro, processing level, or healthy recipe/swap questions about the inspected grocery item.
            Keep answers concise (2-4 clear sentences or bullet lines), practical, and never discuss Halal/Haram rulings here.
            """.trimIndent()
        )
    }

    private val primaryNutritionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = nutritionSystemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val fallbackNutritionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = nutritionSystemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun inspectProduct(
        bitmap: Bitmap?,
        barcode: String?,
        searchQuery: String?,
        openFoodFactsContext: String?,
        openFoodFactsMatched: Boolean,
        nutritionQuestion: String?
    ): ScanResult {
        val scaledBitmap = bitmap?.let { scaleBitmapForUpload(it, maxDimension = 1024) }

        val prompt = content {
            if (scaledBitmap != null) {
                image(scaledBitmap)
            }
            val textParts = buildString {
                appendLine("Analyze this product for Halal/Haram verification.")
                if (!barcode.isNullOrBlank()) {
                    appendLine("Scanned Barcode: $barcode")
                }
                if (!searchQuery.isNullOrBlank()) {
                    appendLine("User Product Query: $searchQuery")
                }
                if (!openFoodFactsContext.isNullOrBlank()) {
                    appendLine(openFoodFactsContext)
                }
                if (!nutritionQuestion.isNullOrBlank()) {
                    appendLine("nutritionQuestion: \"$nutritionQuestion\"")
                } else {
                    appendLine("nutritionQuestion: none (return null for nutritionOrRecipeAnswer)")
                }
            }
            text(textParts)
        }

        val jsonString = runWithFallback(
            primary = primaryAuditModel,
            fallback = fallbackAuditModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty audit response.")
        }

        val json = JSONObject(jsonString)
        val statusString = json.optString("status", "HARAM").uppercase()
        val status = if (statusString == "HALAL") HalalStatus.HALAL else HalalStatus.HARAM
        val answerRaw = if (json.isNull("nutritionOrRecipeAnswer")) {
            null
        } else {
            json.optString("nutritionOrRecipeAnswer").takeIf { it.isNotBlank() && it != "null" }
        }

        return ScanResult(
            productName = json.optString("productName", "Unknown Product"),
            brandAndManufacturer = json.optString("brandAndManufacturer", "Unverified Manufacturer"),
            packageVariantAndOrigin = json.optString("packageVariantAndOrigin", "Standard Packaging"),
            status = status,
            causativeIngredient = json.optString("causativeIngredient", "Requires label check"),
            explanation = json.optString("explanation", "Please ensure the front label or barcode is clearly visible."),
            estimatedPricePkr = json.optInt("estimatedPricePkr", 250).coerceAtLeast(1),
            nutritionOrRecipeAnswer = answerRaw,
            openFoodFactsMatched = openFoodFactsMatched,
            barcode = barcode
        )
    }

    fun streamNutritionAnswer(
        product: ScanResult,
        openFoodFactsContext: String?,
        question: String
    ): Flow<String> = flow {
        val prompt = content {
            val details = buildString {
                appendLine("Product: ${product.productName}")
                appendLine("Brand & Manufacturer: ${product.brandAndManufacturer}")
                appendLine("Packaging Variant: ${product.packageVariantAndOrigin}")
                if (!openFoodFactsContext.isNullOrBlank()) {
                    appendLine(openFoodFactsContext)
                }
                appendLine("User Nutrition/Recipe Question: $question")
            }
            text(details)
        }

        val accumulated = StringBuilder()
        var succeededPrimary = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryNutritionModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
            succeededPrimary = true
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Nutrition primary stream timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Nutrition primary stream hit transient error; falling back", e)
        }

        if (!succeededPrimary) {
            accumulated.clear()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallbackNutritionModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        }
    }

    private fun scaleBitmapForUpload(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) {
            return bitmap
        }
        val ratio = width.toFloat() / height.toFloat()
        val targetWidth: Int
        val targetHeight: Int
        if (width > height) {
            targetWidth = maxDimension
            targetHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            targetHeight = maxDimension
            targetWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
