package com.example.api

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CalibrationResponse(
    val explanation: String,
    val band31: Float,
    val band62: Float,
    val band125: Float,
    val band250: Float,
    val band500: Float,
    val band1000: Float,
    val band2000: Float,
    val band4000: Float,
    val band8000: Float,
    val band16000: Float,
    val preamp: Float
)

object GeminiApiClient {
    private const val TAG = "GeminiApiClient"
    private const val MODEL = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    suspend fun getCalibrationRecommendation(
        roomType: String,
        materials: String,
        decor: String,
        placement: String,
        noiseLevelDb: Int
    ): CalibrationResponse? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey == "MY_GEMINI_API_KEY" || apiKey.isEmpty()) {
            Log.e(TAG, "API Key is missing or placeholder value is found!")
            return@withContext getFallbackResponse(roomType)
        }

        val prompt = """
            You are a professional acoustics engineer calibrating a Bose Home speaker or SoundLink system to achieve optimal, clear soundstage.
            Analyze this room setup:
            - Room Type: $roomType
            - Floor Materials: $materials
            - Wall Decor/Dampeners: $decor
            - Speaker Placement: $placement
            - Baseline Noise Level: $noiseLevelDb dB

            Generate a corrective EQ profile for a 10-band equalizer (31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000 Hz) with gains between -15 dB and +15 dB.
            For example, if the environment is a tiled bathroom, it is highly reflective and echoes, so you should decrease higher frequencies (-4dB at 4kHz, etc.) and boost low-mids to avoid thin sound. If carpeted, boost high frequencies to offset absorption.
            
            Return raw output strictly in valid JSON format. Do not use markdown wraps or code fences.
            JSON Schema:
            {
              "explanation": "Brief 2-sentence acoustic evaluation of $roomType.",
              "band31": -1.5,
              "band62": -0.5,
              "band125": 1.0,
              "band250": 1.5,
              "band500": 0.0,
              "band1000": -1.0,
              "band2000": 2.0,
              "band4000": 3.0,
              "band8000": 1.5,
              "band16000": 0.5,
              "preamp": -1.0
            }
        """.trimIndent()

        try {
            // Build the payload
            val jsonPayload = JSONObject().apply {
                val contentsArray = org.json.JSONArray().apply {
                    val contentObj = JSONObject().apply {
                        val partsArray = org.json.JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                        }
                        put("parts", partsArray)
                    }
                    put(contentObj)
                }
                put("contents", contentsArray)
                
                // Set the model to return JSON format mode if supported
                val generationConfig = JSONObject().apply {
                    put("responseMimeType", "application/json")
                }
                put("generationConfig", generationConfig)
            }

            val requestBody = jsonPayload.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(requestBody)
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Unsuccessful response from Gemini: ${response.code} ${response.message}")
                    return@withContext getFallbackResponse(roomType)
                }

                val bodyString = response.body?.string() ?: ""
                Log.d(TAG, "Response body: $bodyString")

                val rootObj = JSONObject(bodyString)
                val candidates = rootObj.getJSONArray("candidates")
                val firstCandidate = candidates.getJSONObject(0)
                val content = firstCandidate.getJSONObject("content")
                val parts = content.getJSONArray("parts")
                val textResponse = parts.getJSONObject(0).getString("text").trim()

                Log.d(TAG, "AI generated JSON: $textResponse")

                // Remove any accidental markdown backticks just in case
                val cleanJsonString = textResponse
                    .substringAfter("```json")
                    .substringAfter("```")
                    .substringBeforeLast("```")
                    .trim()

                val adapter = moshi.adapter(CalibrationResponse::class.java)
                return@withContext adapter.fromJson(cleanJsonString) ?: getFallbackResponse(roomType)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error invoking Gemini API", e)
            return@withContext getFallbackResponse(roomType)
        }
    }

    private fun getFallbackResponse(roomType: String): CalibrationResponse {
        return when (roomType.lowercase()) {
            "bathroom", "reflective room" -> CalibrationResponse(
                explanation = "A highly reflective environment prone to high-frequency echoes. Attenuations applied in the high end and treble to warm up the sound.",
                band31 = 3.0f, band62 = 2.0f, band125 = 1.0f, band250 = 0.5f, band500 = -1.5f,
                band1000 = -3.0f, band2000 = -4.0f, band4000 = -5.0f, band8000 = -4.0f, band16000 = -3.0f,
                preamp = -1.5f
            )
            "living room", "spacious lounge" -> CalibrationResponse(
                explanation = "A spacious area with mixed reflections. Smooth loudness curve applied, offering a balanced Bose signature warmth with elegant trebles.",
                band31 = 4.0f, band62 = 2.5f, band125 = 1.0f, band250 = -0.5f, band500 = -1.0f,
                band1000 = 1.0f, band2000 = 2.0f, band4000 = 2.5f, band8000 = 3.0f, band16000 = 3.5f,
                preamp = 0f
            )
            else -> CalibrationResponse(
                explanation = "Optimal hybrid calibration. Enhanced sub-bass response and balanced upper mids to optimize Bose speaker soundstage dynamics.",
                band31 = 5.0f, band62 = 3.5f, band125 = 1.5f, band250 = 0.0f, band500 = -1.0f,
                band1000 = 1.0f, band2000 = 2.5f, band4000 = 3.5f, band8000 = 4.0f, band16000 = 4.5f,
                preamp = 0.5f
            )
        }
    }
}
