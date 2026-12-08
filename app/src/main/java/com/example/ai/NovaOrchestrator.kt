package com.example.ai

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
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "NovaOrchestrator"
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
    "deadline exceeded",
)

data class NovaActionPlan(
    val spokenReply: String,
    val action: String,
    val bookingType: String? = null,
    val category: String? = null,
    val maxPriceRupees: Int? = null,
    val minSeats: Int? = null,
    val city: String? = null,
    val destination: String? = null,
    val durationDays: Int? = null,
    val vehicleId: String? = null,
    val compareVehicleId: String? = null,
    val reminderTitle: String? = null,
    val reminderTimeLabel: String? = null,
    val recommendedVehicleIds: List<String> = emptyList(),
    val requiresConfirmation: Boolean = false,
    val confirmationSummary: String? = null
)

class NovaOrchestrator {

    private val novaActionSchema = Schema.obj(
        properties = mapOf(
            "spokenReply" to Schema.string(
                description = "Concise, helpful, natural spoken reply in the user's preferred language (English, Hindi, or Kannada). Under 45 words."
            ),
            "action" to Schema.enumeration(
                values = listOf(
                    "ANSWER_ONLY",
                    "SEARCH_VEHICLES",
                    "SET_BOOKING_TYPE",
                    "OPEN_VEHICLE_DETAILS",
                    "OPEN_360_VIEWER",
                    "COMPARE_VEHICLES",
                    "UPDATE_TRIP",
                    "CREATE_REMINDER",
                    "ADD_TO_WISHLIST",
                    "VIEW_RENTALS",
                    "REQUEST_CANCEL_BOOKING",
                    "OPEN_NAVIGATION"
                ),
                description = "The primary tool action NOVA should execute on the Drivora app."
            ),
            "bookingType" to Schema.enumeration(
                values = listOf("WITHIN_CITY", "OUT_OF_STATION"),
                description = "Target booking type if changing booking mode."
            ),
            "category" to Schema.enumeration(
                values = listOf("ALL", "HATCHBACK", "SEDAN", "SUV", "LUXURY", "ELECTRIC", "MUV", "SPORTS"),
                description = "Vehicle category filter."
            ),
            "maxPriceRupees" to Schema.integer(description = "Maximum daily price in INR rupees if specified."),
            "minSeats" to Schema.integer(description = "Minimum seat count if specified, e.g., 7 for a seven-seater."),
            "city" to Schema.string(description = "Pickup city in India, e.g., Bengaluru, Mysuru, Hyderabad."),
            "destination" to Schema.string(description = "Outstation destination city, e.g., Coorg, Ooty, Mysuru."),
            "durationDays" to Schema.integer(description = "Trip duration in days if specified or adjusted."),
            "vehicleId" to Schema.string(description = "Primary vehicle ID from the catalog, e.g., tesla_model_3."),
            "compareVehicleId" to Schema.string(description = "Second vehicle ID for side-by-side comparison."),
            "reminderTitle" to Schema.string(description = "Title for a persistent reminder if creating one."),
            "reminderTimeLabel" to Schema.string(description = "Human-readable scheduled time for reminder."),
            "recommendedVehicleIds" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 matching vehicle IDs from the catalog to showcase as cards inside NOVA."
            ),
            "requiresConfirmation" to Schema.boolean(
                description = "True for Level 3 sensitive actions such as cancelling a booking."
            ),
            "confirmationSummary" to Schema.string(
                description = "Short confirmation prompt when requiresConfirmation is true."
            )
        ),
        optionalProperties = listOf(
            "bookingType", "category", "maxPriceRupees", "minSeats", "city",
            "destination", "durationDays", "vehicleId", "compareVehicleId",
            "reminderTitle", "reminderTimeLabel", "recommendedVehicleIds",
            "requiresConfirmation", "confirmationSummary"
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are NOVA, the intelligent voice-first automotive assistant inside DRIVORA, a premium self-drive car rental app in India.
            Respond concisely, warmly, and naturally like a luxury automotive concierge.
            Support English, Hindi, and Kannada — respond in the language requested or used by the user.
            Never fabricate vehicle IDs or bookings. Use ONLY these exact catalog vehicle IDs:
            - tesla_model_3 (Tesla Model 3, Electric/Sedan/Luxury, ₹2,499/day, 350 km range, 5 seats, Auto)
            - hyundai_ioniq_5 (Hyundai IONIQ 5, Electric/SUV, ₹3,499/day, 480 km range, 5 seats, Auto)
            - tata_nexon_ev (Tata Nexon EV, Electric/SUV, ₹1,899/day, 325 km range, 5 seats, Auto)
            - bmw_i4 (BMW i4 eDrive40, Electric/Luxury/Sedan, ₹4,999/day, 490 km range, 5 seats, Auto)
            - maruti_swift (Maruti Suzuki Swift, Hatchback, ₹1,199/day, 5 seats, Auto)
            - hyundai_i20 (Hyundai i20 Asta, Hatchback, ₹1,399/day, 5 seats, Auto)
            - honda_city (Honda City ZX, Sedan, ₹1,799/day, 5 seats, Auto)
            - skoda_slavia (Skoda Slavia 1.5 TSI, Sedan, ₹1,999/day, 5 seats, Auto)
            - hyundai_creta (Hyundai Creta SX(O), SUV, ₹2,199/day, 5 seats, Auto)
            - mahindra_scorpio_n (Mahindra Scorpio N Z8L, SUV/MUV, ₹2,699/day, 7 seats, Auto)
            - mahindra_thar (Mahindra Thar LX 4x4, SUV, ₹2,599/day, 4 seats, Auto, Outstation only)
            - toyota_innova_hycross (Toyota Innova Hycross, MUV/SUV, ₹2,999/day, 7 seats, Hybrid, Auto)
            - kia_carens (Kia Carens Luxury+, MUV, ₹2,299/day, 7 seats, Auto)
            - mercedes_s_class (Mercedes-Benz S-Class S450, Luxury/Sedan, ₹7,999/day, 5 seats, Auto)
            - bmw_3_series (BMW 3 Series Gran Limousine, Luxury/Sedan, ₹4,499/day, 5 seats, Auto)
            - porsche_911 (Porsche 911 Carrera, Sports/Luxury, ₹11,999/day, 2 seats, Auto)
            - bmw_m4 (BMW M4 Competition, Sports/Luxury, ₹8,999/day, 4 seats, Auto)

            Important rules:
            1. Whenever electric cars are asked for, always include tesla_model_3 first in recommendedVehicleIds.
            2. If the user asks to rotate/view 360 of Tesla Model 3, use action OPEN_360_VIEWER and vehicleId = tesla_model_3.
            3. If the user asks to compare two cars, use action COMPARE_VEHICLES with vehicleId and compareVehicleId.
            4. If the user asks to cancel a booking, set action = REQUEST_CANCEL_BOOKING and requiresConfirmation = true.
            5. For general knowledge, weather tips, calculations, unit conversions, time, or road-trip advice, answer helpfully with action = ANSWER_ONLY.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = novaActionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun interpretCommand(
        userQuery: String,
        contextSummary: String,
        preferredLanguage: String
    ): NovaActionPlan {
        val composedPrompt = """
            Preferred language: $preferredLanguage
            Current App Context: $contextSummary
            User Request: $userQuery
        """.trimIndent()

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(composedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("NOVA received an empty response.")
        }

        val json = JSONObject(jsonText)
        val recommendedIds = mutableListOf<String>()
        val recArr = json.optJSONArray("recommendedVehicleIds")
        if (recArr != null) {
            for (i in 0 until recArr.length()) {
                val item = recArr.optString(i)
                if (item.isNotBlank()) recommendedIds.add(item)
            }
        }

        return NovaActionPlan(
            spokenReply = json.optString("spokenReply", "I have updated your Drivora search."),
            action = json.optString("action", "ANSWER_ONLY"),
            bookingType = json.optString("bookingType").takeIf { it.isNotBlank() },
            category = json.optString("category").takeIf { it.isNotBlank() },
            maxPriceRupees = if (json.has("maxPriceRupees") && !json.isNull("maxPriceRupees")) json.optInt("maxPriceRupees") else null,
            minSeats = if (json.has("minSeats") && !json.isNull("minSeats")) json.optInt("minSeats") else null,
            city = json.optString("city").takeIf { it.isNotBlank() },
            destination = json.optString("destination").takeIf { it.isNotBlank() },
            durationDays = if (json.has("durationDays") && !json.isNull("durationDays")) json.optInt("durationDays") else null,
            vehicleId = json.optString("vehicleId").takeIf { it.isNotBlank() },
            compareVehicleId = json.optString("compareVehicleId").takeIf { it.isNotBlank() },
            reminderTitle = json.optString("reminderTitle").takeIf { it.isNotBlank() },
            reminderTimeLabel = json.optString("reminderTimeLabel").takeIf { it.isNotBlank() },
            recommendedVehicleIds = recommendedIds,
            requiresConfirmation = json.optBoolean("requiresConfirmation", false),
            confirmationSummary = json.optString("confirmationSummary").takeIf { it.isNotBlank() }
        )
    }
}
