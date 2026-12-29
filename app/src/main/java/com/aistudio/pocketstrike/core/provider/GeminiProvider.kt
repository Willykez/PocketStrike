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
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

class GeminiProvider(
    override val configId: String,
    private val baseUrl: String,
    private val apiKey: String?,
) : AiProvider {

    override val displayName: String = ProviderType.GEMINI.displayName

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .build()

    override fun streamMessage(request: ChatRequest): Flow<ChatStreamEvent> = flow {
        val (system, contents) = convertMessages(request.messages, request.params.systemPrompt)
        val body = JSONObject().apply {
            put("contents", contents)
            if (!system.isNullOrBlank()) {
                put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            }
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", request.params.temperature.toDouble())
                    put("topP", request.params.topP.toDouble())
                    put("maxOutputTokens", request.params.maxTokens)
                },
            )
            if (request.tools.isNotEmpty()) {
                put("tools", JSONArray().put(JSONObject().put("functionDeclarations", convertTools(request.tools))))
            }
        }

        val reqBuilder = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/v1beta/models/${request.model}:streamGenerateContent?alt=sse")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
        if (!apiKey.isNullOrBlank()) reqBuilder.addHeader("x-goog-api-key", apiKey.trim())

        val toolCalls = mutableListOf<ToolCallInfo>()

        try {
            client.newCall(reqBuilder.build()).execute().use { response ->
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
                        if (payload.isEmpty()) continue
                        val json = try {
                            JSONObject(payload)
                        } catch (_: Exception) {
                            continue
                        }
                        val usage = json.optJSONObject("usageMetadata")
                        if (usage != null) {
                            emit(
                                ChatStreamEvent.Usage(
                                    UsageInfo(
                                        promptTokens = usage.optInt("promptTokenCount").takeIf { usage.has("promptTokenCount") },
                                        completionTokens = usage.optInt("candidatesTokenCount").takeIf { usage.has("candidatesTokenCount") },
                                    ),
                                ),
                            )
                        }
                        val parts = json.optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts") ?: continue
                        for (i in 0 until parts.length()) {
                            val part = parts.getJSONObject(i)
                            val text = part.optString("text", "")
                            if (text.isNotEmpty()) emit(ChatStreamEvent.TextDelta(text))
                            val fn = part.optJSONObject("functionCall")
                            if (fn != null) {
                                val name = fn.optString("name", "")
                                val args = fn.optJSONObject("args")?.toString() ?: "{}"
                                toolCalls += ToolCallInfo(
                                    id = "gemini_${toolCalls.size}_$name",
                                    name = name,
                                    argumentsJson = args,
                                )
                            }
                        }
                    }
                }
            }
            if (toolCalls.isNotEmpty()) emit(ChatStreamEvent.ToolCalls(toolCalls))
            emit(ChatStreamEvent.Done)
        } catch (e: Exception) {
            emit(ChatStreamEvent.Error(e.message ?: "Gemini streaming error"))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        try {
            val reqBuilder = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/v1beta/models")
                .get()
            if (!apiKey.isNullOrBlank()) reqBuilder.addHeader("x-goog-api-key", apiKey.trim())
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext ProviderType.GEMINI.suggestedModels
                val arr = JSONObject(resp.body?.string() ?: "{}").optJSONArray("models")
                    ?: return@withContext ProviderType.GEMINI.suggestedModels
                (0 until arr.length())
                    .mapNotNull { arr.optJSONObject(it)?.optString("name")?.removePrefix("models/")?.takeIf(String::isNotEmpty) }
                    .ifEmpty { ProviderType.GEMINI.suggestedModels }
            }
        } catch (_: Exception) {
            ProviderType.GEMINI.suggestedModels
        }
    }

    private fun convertMessages(
        messages: List<ChatMessage>,
        extraSystem: String,
    ): Pair<String?, JSONArray> {
        val systemParts = mutableListOf<String>()
        if (extraSystem.isNotBlank()) systemParts += extraSystem
        messages.filter { it.role == MessageRole.SYSTEM && it.content.isNotBlank() }
            .forEach { systemParts += it.content }
        val arr = JSONArray()
        for (m in messages) {
            when (m.role) {
                MessageRole.SYSTEM -> Unit
                MessageRole.USER -> arr.put(
                    JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", m.content))),
                )
                MessageRole.ASSISTANT -> {
                    val parts = JSONArray()
                    if (m.content.isNotEmpty()) parts.put(JSONObject().put("text", m.content))
                    m.toolCalls.forEach { call ->
                        parts.put(
                            JSONObject().put(
                                "functionCall",
                                JSONObject().put("name", call.name)
                                    .put("args", runCatching { JSONObject(call.argumentsJson) }.getOrDefault(JSONObject())),
                            ),
                        )
                    }
                    arr.put(JSONObject().put("role", "model").put("parts", parts))
                }
                MessageRole.TOOL -> arr.put(
                    JSONObject().put("role", "user").put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put(
                                "functionResponse",
                                JSONObject().put("name", m.toolName ?: "")
                                    .put("response", JSONObject().put("result", m.content)),
                            ),
                        ),
                    ),
                )
            }
        }
        return (if (systemParts.isEmpty()) null else systemParts.joinToString("\n\n")) to arr
    }

    private fun convertTools(tools: List<ProviderToolSpec>): JSONArray = JSONArray().apply {
        tools.forEach { tool ->
            put(
                JSONObject().apply {
                    put("name", tool.name)
                    put("description", tool.description)
                    put("parameters", runCatching { JSONObject(tool.parametersJson) }.getOrDefault(JSONObject()))
                },
            )
        }
    }
}
