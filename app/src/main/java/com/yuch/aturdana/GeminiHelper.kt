package com.yuch.aturdana

import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object GeminiHelper {
    internal val API_KEY = BuildConfig.GEMINI_API_KEY
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun getResponse(prompt: String, callback: (String) -> Unit) {
        val payload = JSONObject().put("contents", JSONArray().put(
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        ))
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/${BuildConfig.GEMINI_MODEL}:generateContent")
            .header("x-goog-api-key", API_KEY)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback("❌ Koneksi gagal atau terlalu lama. Periksa internet dan coba lagi.")
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.use {
                    try {
                        val json = JSONObject(it.body?.string().orEmpty())
                        if (!it.isSuccessful || json.has("error")) {
                            val message = json.optJSONObject("error")?.optString("message").orEmpty()
                            if (message.isBlank()) "❌ Layanan AI gagal diakses (HTTP ${it.code})."
                            else "❌ API Error: $message"
                        } else {
                            parseResponse(json)
                        }
                    } catch (e: Exception) {
                        "❌ Respons AI tidak dapat dibaca. Coba lagi."
                    }
                }
                callback(result)
            }
        })
    }

    internal fun parseResponse(json: JSONObject): String {
        val candidate = json.optJSONArray("candidates")?.optJSONObject(0)
        val reason = candidate?.optString("finishReason").orEmpty()
        val parts = candidate?.optJSONObject("content")?.optJSONArray("parts")
        val text = buildString {
            if (parts != null) {
                for (index in 0 until parts.length()) {
                    val part = parts.optJSONObject(index) ?: continue
                    if (!part.optBoolean("thought", false)) append(part.optString("text", ""))
                }
            }
        }.trim()
        if (text.isEmpty()) {
            return when (reason) {
                "MAX_TOKENS" -> "❌ Respons AI terhenti karena batas token. Coba lagi."
                "SAFETY" -> "❌ Respons AI diblokir oleh filter keamanan."
                else -> "❌ AI tidak memberikan respons. Coba lagi."
            }
        }
        return when (reason) {
            "", "STOP" -> text
            "MAX_TOKENS" -> "$text\n\n⚠️ Respons terpotong karena batas token. Coba lagi."
            else -> "$text\n\n⚠️ Respons AI berhenti sebelum selesai ($reason)."
        }
    }
}
