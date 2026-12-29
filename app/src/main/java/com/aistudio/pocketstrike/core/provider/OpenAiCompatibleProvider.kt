package com.aistudio.pocketstrike.core.provider

import com.aistudio.pocketstrike.core.model.ChatMessage
import com.aistudio.pocketstrike.core.model.ChatStreamEvent
import com.aistudio.pocketstrike.core.model.MessageRole
import com.aistudio.pocketstrike.core.model.ProviderToolSpec
import com.aistudio.pocketstrike.core.model.ProviderType
import com.aistudio.pocketstrike.core.model.ToolCallInfo
import com.aistudio.pocketstrike.core.model.UsageInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

class OpenAiCompatibleProvider(
    override val configId: String,
    private val type: ProviderType,
    private val baseUrl: String,
    private val apiKey: String?,
) : AiProvider {

    override val displayName: String = type.displayName

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .build()

    private val cleanBaseUrl: String get() = baseUrl.trim().trimEnd('/')

    private val chatUrl: String
        get() = if (cleanBaseUrl.endsWith("/chat/completions")) cleanBaseUrl else "$cleanBaseUrl/chat/completions"

    private val modelsUrl: String
        get() = when {
            cleanBaseUrl.endsWith("/chat/completions") -> cleanBaseUrl.replace("/chat/completions", "/models")
            cleanBaseUrl.endsWith("/models") -> cleanBaseUrl
            else -> "$cleanBaseUrl/models"
        }

    override fun streamMessage(request: ChatRequest): Flow<ChatStreamEvent> = flow {
        val body = JSONObject().apply {
            put("model", request.model)
            put("messages", convertMessages(request.messages, request.params.systemPrompt))
            put("stream", true)
            put("temperature", request.params.temperature.toDouble())
            put("top_p", request.params.topP.toDouble())
            put("max_tokens", request.params.maxTokens)
            if (type == ProviderType.OPENAI) {
                put("stream_options", JSONObject().put("include_usage", true))
            }
            if (type.supportsPenalties) {
                put("frequency_penalty", request.params.frequencyPenalty.toDouble())
                put("presence_penalty", request.params.presencePenalty.toDouble())
            }
            if (request.tools.isNotEmpty()) {
                put("tools", convertTools(request.tools))
                put("tool_choice", "auto")
            }
        }

        val httpReqBuilder = Request.Builder()
            .url(chatUrl)
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
        if (!apiKey.isNullOrBlank()) {
            httpReqBuilder.addHeader("Authorization", "Bearer ${apiKey.trim()}")
        }

        val toolIds = mutableMapOf<Int, String>()
        val toolNames = mutableMapOf<Int, String>()
        val toolArgs = mutableMapOf<Int, StringBuilder>()
        var finishReason: String? = null

        try {
            client.newCall(httpReqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string()?.take(300) ?: response.message
                    emit(ChatStreamEvent.Error("HTTP ${response.code}: $err"))
                    return@flow
                }
                val stream = response.body?.byteStream() ?: run {
                    emit(ChatStreamEvent.Error("Empty response body"))
                    return@flow
                }
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val l = line!!.trim()
                        if (!l.startsWith("data:")) continue
                        val payload = l.removePrefix("data:").trim()
                        if (payload == "[DONE]" || payload.isEmpty()) continue
                        val json = try {
                            JSONObject(payload)
                        } catch (_: Exception) {
                            continue
                        }
                        val usage = json.optJSONObject("usage")
                        if (usage != null) {
                            emit(
                                ChatStreamEvent.Usage(
                                    UsageInfo(
                                        promptTokens = usage.optInt("prompt_tokens").takeIf { usage.has("prompt_tokens") },
                                        completionTokens = usage.optInt("completion_tokens").takeIf { usage.has("completion_tokens") },
                                    ),
                                ),
                            )
                        }
                        val choices = json.optJSONArray("choices") ?: continue
                        if (choices.length() == 0) continue
                        val choice = choices.getJSONObject(0)
                        if (!choice.isNull("finish_reason")) {
                            finishReason = choice.optString("finish_reason")
                        }
                        val delta = choice.optJSONObject("delta") ?: continue
                        val content = if (!delta.isNull("content")) delta.optString("content", "") else ""
                        if (content.isNotEmpty()) {
                            emit(ChatStreamEvent.TextDelta(content))
                        }
                        val tcs = delta.optJSONArray("tool_calls")
                        if (tcs != null) {
                            for (i in 0 until tcs.length()) {
                                val tc = tcs.getJSONObject(i)
                                val idx = tc.optInt("index", 0)
                                tc.optString("id").takeIf(String::isNotEmpty)?.let { toolIds[idx] = it }
                                val fn = tc.optJSONObject("function")
                                fn?.optString("name")?.takeIf(String::isNotEmpty)?.let { toolNames[idx] = it }
                                fn?.optString("arguments")?.takeIf(String::isNotEmpty)?.let {
                                    toolArgs.getOrPut(idx) { StringBuilder() }.append(it)
                                }
                            }
                        }
                    }
                }
            }

            if (toolNames.isNotEmpty() || finishReason == "tool_calls") {
                val calls = toolNames.entries.map { (idx, name) ->
                    ToolCallInfo(
                        id = toolIds[idx] ?: "call_$idx",
                        name = name,
                        argumentsJson = toolArgs[idx]?.toString()?.ifBlank { "{}" } ?: "{}",
                    )
                }
                if (calls.isNotEmpty()) emit(ChatStreamEvent.ToolCalls(calls))
            }
            emit(ChatStreamEvent.Done)
        } catch (e: Exception) {
            emit(ChatStreamEvent.Error(e.message ?: "Streaming error"))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun listModels(): List<String> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        try {
            val reqBuilder = Request.Builder().url(modelsUrl).get()
            if (!apiKey.isNullOrBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer ${apiKey.trim()}")
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext type.suggestedModels
                val obj = JSONObject(resp.body?.string() ?: "{}")
                val arr = obj.optJSONArray("data") ?: return@withContext type.suggestedModels
                val list = (0 until arr.length())
                    .mapNotNull { arr.optJSONObject(it)?.optString("id")?.takeIf(String::isNotEmpty) }
                    .sorted()
                list.ifEmpty { type.suggestedModels }
            }
        } catch (_: Exception) {
            type.suggestedModels
        }
    }

    private fun convertMessages(messages: List<ChatMessage>, extraSystem: String): JSONArray {
        val arr = JSONArray()
        if (extraSystem.isNotBlank() && messages.none { it.role == MessageRole.SYSTEM }) {
            arr.put(JSONObject().put("role", "system").put("content", extraSystem))
        }
        for (m in messages) {
            val obj = JSONObject()
            when (m.role) {
                MessageRole.SYSTEM -> obj.put("role", "system").put("content", m.content)
                MessageRole.USER -> obj.put("role", "user").put("content", m.content)
                MessageRole.ASSISTANT -> {
                    obj.put("role", "assistant")
                    obj.put("content", if (m.content.isEmpty()) JSONObject.NULL else m.content)
                    if (m.toolCalls.isNotEmpty()) {
                        val tcArr = JSONArray()
                        m.toolCalls.forEach { call ->
                            tcArr.put(
                                JSONObject().apply {
                                    put("id", call.id)
                                    put("type", "function")
                                    put(
                                        "function",
                                        JSONObject().put("name", call.name).put("arguments", call.argumentsJson),
                                    )
                                },
                            )
                        }
                        obj.put("tool_calls", tcArr)
                    }
                }
                MessageRole.TOOL -> {
                    obj.put("role", "tool")
                    obj.put("tool_call_id", m.toolCallId ?: "")
                    if (m.toolName != null) obj.put("name", m.toolName)
                    obj.put("content", m.content)
                }
            }
            arr.put(obj)
        }
        return arr
    }

    private fun convertTools(tools: List<ProviderToolSpec>): JSONArray = JSONArray().apply {
        tools.forEach { tool ->
            put(
                JSONObject().apply {
                    put("type", "function")
                    put(
                        "function",
                        JSONObject().apply {
                            put("name", tool.name)
                            put("description", tool.description)
                            put("parameters", runCatching { JSONObject(tool.parametersJson) }.getOrDefault(JSONObject()))
                        },
                    )
                },
            )
        }
    }
}
