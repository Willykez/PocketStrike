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

class AnthropicProvider(
    override val configId: String,
    private val baseUrl: String,
    private val apiKey: String?,
) : AiProvider {

    override val displayName: String = ProviderType.ANTHROPIC.displayName

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .build()

    override fun streamMessage(request: ChatRequest): Flow<ChatStreamEvent> = flow {
        val (system, msgs) = convertMessages(request.messages, request.params.systemPrompt)
        val body = JSONObject().apply {
            put("model", request.model)
            put("messages", msgs)
            if (!system.isNullOrBlank()) put("system", system)
            put("max_tokens", request.params.maxTokens)
            put("temperature", request.params.temperature.toDouble())
            put("top_p", request.params.topP.toDouble())
            put("stream", true)
            if (request.tools.isNotEmpty()) put("tools", convertTools(request.tools))
        }

        val reqBuilder = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/v1/messages")
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
        if (!apiKey.isNullOrBlank()) reqBuilder.addHeader("x-api-key", apiKey.trim())

        val toolIds = mutableMapOf<Int, String>()
        val toolNames = mutableMapOf<Int, String>()
        val toolArgs = mutableMapOf<Int, StringBuilder>()
        var inputTokens: Int? = null
        var outputTokens: Int? = null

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
                        when (json.optString("type")) {
                            "message_start" -> {
                                val usage = json.optJSONObject("message")?.optJSONObject("usage")
                                if (usage != null && usage.has("input_tokens")) {
                                    inputTokens = usage.optInt("input_tokens")
                                }
                            }
                            "content_block_start" -> {
                                val block = json.optJSONObject("content_block")
                                if (block?.optString("type") == "tool_use") {
                                    val idx = json.optInt("index", 0)
                                    toolIds[idx] = block.optString("id", "toolu_$idx")
                                    toolNames[idx] = block.optString("name", "")
                                    toolArgs[idx] = StringBuilder()
                                }
                            }
                            "content_block_delta" -> {
                                val delta = json.optJSONObject("delta") ?: continue
                                when (delta.optString("type")) {
                                    "text_delta" -> {
                                        val txt = delta.optString("text", "")
                                        if (txt.isNotEmpty()) emit(ChatStreamEvent.TextDelta(txt))
                                    }
                                    "input_json_delta" -> {
                                        val idx = json.optInt("index", 0)
                                        toolArgs[idx]?.append(delta.optString("partial_json", ""))
                                    }
                                }
                            }
                            "message_delta" -> {
                                val usage = json.optJSONObject("usage")
                                if (usage != null && usage.has("output_tokens")) {
                                    outputTokens = usage.optInt("output_tokens")
                                }
                            }
                        }
                    }
                }
            }
            if (inputTokens != null || outputTokens != null) {
                emit(ChatStreamEvent.Usage(UsageInfo(inputTokens, outputTokens)))
            }
            val calls = toolNames.entries.filter { it.value.isNotBlank() }.map { (idx, name) ->
                ToolCallInfo(
                    id = toolIds[idx] ?: "toolu_$idx",
                    name = name,
                    argumentsJson = toolArgs[idx]?.toString()?.ifBlank { "{}" } ?: "{}",
                )
            }
            if (calls.isNotEmpty()) emit(ChatStreamEvent.ToolCalls(calls))
            emit(ChatStreamEvent.Done)
        } catch (e: Exception) {
            emit(ChatStreamEvent.Error(e.message ?: "Anthropic streaming error"))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        try {
            val reqBuilder = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/v1/models")
                .addHeader("anthropic-version", "2023-06-01")
                .get()
            if (!apiKey.isNullOrBlank()) reqBuilder.addHeader("x-api-key", apiKey.trim())
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext ProviderType.ANTHROPIC.suggestedModels
                val arr = JSONObject(resp.body?.string() ?: "{}").optJSONArray("data")
                    ?: return@withContext ProviderType.ANTHROPIC.suggestedModels
                (0 until arr.length())
                    .mapNotNull { arr.optJSONObject(it)?.optString("id")?.takeIf(String::isNotEmpty) }
                    .ifEmpty { ProviderType.ANTHROPIC.suggestedModels }
            }
        } catch (_: Exception) {
            ProviderType.ANTHROPIC.suggestedModels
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
                MessageRole.USER -> arr.put(JSONObject().put("role", "user").put("content", m.content))
                MessageRole.ASSISTANT -> {
                    val content = JSONArray()
                    if (m.content.isNotEmpty()) {
                        content.put(JSONObject().put("type", "text").put("text", m.content))
                    }
                    m.toolCalls.forEach { call ->
                        content.put(
                            JSONObject().apply {
                                put("type", "tool_use")
                                put("id", call.id)
                                put("name", call.name)
                                put("input", runCatching { JSONObject(call.argumentsJson) }.getOrDefault(JSONObject()))
                            },
                        )
                    }
                    arr.put(JSONObject().put("role", "assistant").put("content", content))
                }
                MessageRole.TOOL -> {
                    val content = JSONArray().put(
                        JSONObject().apply {
                            put("type", "tool_result")
                            put("tool_use_id", m.toolCallId ?: "")
                            put("content", m.content)
                        },
                    )
                    arr.put(JSONObject().put("role", "user").put("content", content))
                }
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
                    put("input_schema", runCatching { JSONObject(tool.parametersJson) }.getOrDefault(JSONObject()))
                },
            )
        }
    }
}
