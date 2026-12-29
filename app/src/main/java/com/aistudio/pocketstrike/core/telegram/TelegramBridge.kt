package com.aistudio.pocketstrike.core.telegram

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class TelegramBridgeStatus { DISABLED, POLLING, ERROR }

class TelegramBridge {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun verifyBotToken(token: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("https://api.telegram.org/bot${token.trim()}/getMe")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = JSONObject(resp.body?.string() ?: "{}")
                if (resp.isSuccessful && body.optBoolean("ok")) {
                    val username = body.optJSONObject("result")?.optString("username", "bot") ?: "bot"
                    Result.success("@$username")
                } else {
                    Result.failure(IllegalStateException(body.optString("description", "Invalid token")))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendMessage(token: String, chatId: String, text: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().put("chat_id", chatId).put("text", text)
            val req = Request.Builder()
                .url("https://api.telegram.org/bot${token.trim()}/sendMessage")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(Unit)
                else Result.failure(IllegalStateException("HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
