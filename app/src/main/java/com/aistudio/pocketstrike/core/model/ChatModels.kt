package com.aistudio.pocketstrike.core.model

import org.json.JSONArray
import org.json.JSONObject

enum class MessageRole(val value: String) {
    SYSTEM("system"),
    USER("user"),
    ASSISTANT("assistant"),
    TOOL("tool");

    companion object {
        fun fromValue(v: String): MessageRole =
            entries.firstOrNull { it.value == v } ?: USER
    }
}

enum class ChatMode(val label: String) {
    CHAT("Chat"),
    AGENT("Agent"),
    LOCAL("Local"),
}

enum class ToolRisk { SAFE, EXTERNAL, DESTRUCTIVE }

enum class ConfirmResult { ALLOW, ALLOW_ALWAYS, DENY }

enum class ConfirmationPolicy(val id: String, val label: String) {
    ALWAYS_ASK("always_ask", "Always ask before running any tool"),
    DESTRUCTIVE_ONLY("destructive_only", "Ask only for external & destructive actions"),
    AUTONOMOUS("autonomous", "Autonomous (never ask)");

    companion object {
        fun fromId(id: String?): ConfirmationPolicy =
            entries.firstOrNull { it.id == id } ?: DESTRUCTIVE_ONLY
    }
}

enum class ProviderType(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val suggestedModels: List<String>,
    val keyOptional: Boolean = false,
    val supportsPenalties: Boolean = true,
) {
    OPENAI(
        "openai", "OpenAI", "https://api.openai.com/v1",
        listOf("gpt-4o", "gpt-4o-mini", "o4-mini"),
    ),
    ANTHROPIC(
        "anthropic", "Anthropic (Claude)", "https://api.anthropic.com",
        listOf("claude-sonnet-4-5", "claude-opus-4-1", "claude-haiku-4-5"),
        supportsPenalties = false,
    ),
    GEMINI(
        "gemini", "Google Gemini", "https://generativelanguage.googleapis.com",
        listOf("gemini-2.5-pro", "gemini-2.5-flash", "gemini-2.5-flash-lite"),
        supportsPenalties = false,
    ),
    GROQ(
        "groq", "Groq", "https://api.groq.com/openai/v1",
        listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "openai/gpt-oss-120b"),
    ),
    OPENROUTER(
        "openrouter", "OpenRouter", "https://openrouter.ai/api/v1",
        listOf("openai/gpt-4o", "anthropic/claude-sonnet-4-5", "google/gemini-2.5-pro"),
    ),
    OLLAMA(
        "ollama", "Ollama", "http://localhost:11434/v1",
        listOf("llama3.2", "qwen3", "deepseek-r1"),
        keyOptional = true,
    ),
    OPENCODE(
        "opencode", "OpenCode Zen", "https://opencode.ai/zen/v1",
        listOf("opencode-zen", "claude-3-5-sonnet", "deepseek-coder", "opencode-coder"),
    ),
    NVIDIA(
        "nvidia", "NVIDIA NIM", "https://integrate.api.nvidia.com/v1",
        listOf(
            "meta/llama-3.1-70b-instruct",
            "meta/llama-3.1-8b-instruct",
            "deepseek-ai/deepseek-r1",
            "nvidia/nemotron-4-340b-instruct",
        ),
    ),
    CUSTOM("custom", "Custom (OpenAI-compatible)", "", emptyList()),
    MOCK(
        "mock", "Demo (offline mock)", "",
        listOf("pocketstrike-demo-1"),
        keyOptional = true,
        supportsPenalties = false,
    );

    companion object {
        fun fromId(id: String): ProviderType =
            entries.firstOrNull { it.id == id } ?: MOCK
    }
}

data class ToolCallInfo(
    val id: String,
    val name: String,
    val argumentsJson: String = "{}",
    val result: String? = null,
    val isError: Boolean = false,
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("argumentsJson", argumentsJson)
        if (result != null) put("result", result)
        put("isError", isError)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): ToolCallInfo = ToolCallInfo(
            id = obj.optString("id", ""),
            name = obj.optString("name", "tool"),
            argumentsJson = obj.optString("argumentsJson", "{}"),
            result = if (obj.has("result") && !obj.isNull("result")) obj.optString("result") else null,
            isError = obj.optBoolean("isError", false),
        )

        fun listToJson(list: List<ToolCallInfo>): String =
            JSONArray().apply { list.forEach { put(it.toJsonObject()) } }.toString()

        fun listFromJson(raw: String?): List<ToolCallInfo> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { fromJsonObject(arr.getJSONObject(it)) }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

data class AttachmentMeta(
    val name: String,
    val path: String,
    val mimeType: String,
    val sizeBytes: Long? = null,
) {
    val isImage: Boolean get() = mimeType.startsWith("image/")

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("name", name)
        put("path", path)
        put("mimeType", mimeType)
        if (sizeBytes != null) put("sizeBytes", sizeBytes)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): AttachmentMeta = AttachmentMeta(
            name = obj.optString("name", "file"),
            path = obj.optString("path", ""),
            mimeType = obj.optString("mimeType", "application/octet-stream"),
            sizeBytes = if (obj.has("sizeBytes") && !obj.isNull("sizeBytes")) obj.optLong("sizeBytes") else null,
        )

        fun listToJson(list: List<AttachmentMeta>): String =
            JSONArray().apply { list.forEach { put(it.toJsonObject()) } }.toString()

        fun listFromJson(raw: String?): List<AttachmentMeta> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { fromJsonObject(arr.getJSONObject(it)) }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val toolCalls: List<ToolCallInfo> = emptyList(),
    val toolCallId: String? = null,
    val toolName: String? = null,
    val attachments: List<AttachmentMeta> = emptyList(),
    val tokensPerSecond: Double? = null,
    val tokenCount: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

data class UsageInfo(
    val promptTokens: Int? = null,
    val completionTokens: Int? = null,
)

data class GenerationParams(
    val temperature: Float = 0.7f,
    val topP: Float = 1.0f,
    val maxTokens: Int = 4096,
    val frequencyPenalty: Float = 0.0f,
    val presencePenalty: Float = 0.0f,
    val systemPrompt: String = "",
)

data class ProviderToolSpec(
    val name: String,
    val description: String,
    val parametersJson: String,
)

sealed class ChatStreamEvent {
    data class TextDelta(val text: String) : ChatStreamEvent()
    data class SpeedMetrics(
        val tokensPerSecond: Double,
        val tokenCount: Int? = null,
        val latencyMs: Long? = null,
    ) : ChatStreamEvent()
    data class ToolCalls(val calls: List<ToolCallInfo>) : ChatStreamEvent()
    data class Usage(val usage: UsageInfo) : ChatStreamEvent()
    data object Done : ChatStreamEvent()
    data class Error(val message: String) : ChatStreamEvent()
}

data class AgentStepItem(
    val id: String,
    val kind: AgentStepKind,
    val label: String,
    val detail: String? = null,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

enum class AgentStepKind { STATUS, TOOL_CALL, TOOL_RESULT, DENIED, ERROR }

enum class LocalModelType(val label: String) {
    CHAT_GGUF("Chat"),
    UNCENSORED_GGUF("Uncensored"),
    IMAGE_MODEL("Image"),
}

data class LocalModelInfo(
    val id: String,
    val name: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val type: LocalModelType,
    val quantization: String,
    val downloadUrl: String? = null,
    val description: String? = null,
    val isLoadedInRam: Boolean = false,
    val ramUsageMb: Double = 0.0,
    val contextSize: Int = 2048,
    val threads: Int = 4,
    val gpuLayers: Int = 0,
    val steps: Int = 20,
    val cfgScale: Float = 7.0f,
    val aspectRatio: String = "1:1",
    val sampler: String = "Euler A",
    val negativePrompt: String = "low quality, blurry, distorted, watermark",
    val isDefault: Boolean = false,
    val importedAt: Long = System.currentTimeMillis(),
) {
    val isUncensored: Boolean
        get() = type == LocalModelType.UNCENSORED_GGUF ||
            name.contains("heretic", ignoreCase = true) ||
            name.contains("abliterated", ignoreCase = true) ||
            name.contains("uncensored", ignoreCase = true)

    val formattedSize: String
        get() = if (fileSizeBytes >= 1024L * 1024L * 1024L) {
            "%.2f GB".format(fileSizeBytes / (1024.0 * 1024.0 * 1024.0))
        } else {
            "%.1f MB".format(fileSizeBytes / (1024.0 * 1024.0))
        }

    val formattedRamUsage: String
        get() = if (ramUsageMb >= 1024.0) {
            "%.2f GB RAM".format(ramUsageMb / 1024.0)
        } else {
            "%.0f MB RAM".format(ramUsageMb)
        }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("filePath", filePath)
        put("fileSizeBytes", fileSizeBytes)
        put("type", type.name)
        put("quantization", quantization)
        if (downloadUrl != null) put("downloadUrl", downloadUrl)
        if (description != null) put("description", description)
        put("isLoadedInRam", isLoadedInRam)
        put("ramUsageMb", ramUsageMb)
        put("contextSize", contextSize)
        put("threads", threads)
        put("gpuLayers", gpuLayers)
        put("steps", steps)
        put("cfgScale", cfgScale.toDouble())
        put("aspectRatio", aspectRatio)
        put("sampler", sampler)
        put("negativePrompt", negativePrompt)
        put("isDefault", isDefault)
        put("importedAt", importedAt)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LocalModelInfo = LocalModelInfo(
            id = obj.getString("id"),
            name = obj.optString("name", "model.gguf"),
            filePath = obj.optString("filePath", ""),
            fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
            type = runCatching { LocalModelType.valueOf(obj.optString("type", "CHAT_GGUF")) }
                .getOrDefault(LocalModelType.CHAT_GGUF),
            quantization = obj.optString("quantization", "Q4_K_M"),
            downloadUrl = if (obj.has("downloadUrl") && !obj.isNull("downloadUrl")) obj.optString("downloadUrl") else null,
            description = if (obj.has("description") && !obj.isNull("description")) obj.optString("description") else null,
            isLoadedInRam = obj.optBoolean("isLoadedInRam", false),
            ramUsageMb = obj.optDouble("ramUsageMb", 0.0),
            contextSize = obj.optInt("contextSize", 2048),
            threads = obj.optInt("threads", 4),
            gpuLayers = obj.optInt("gpuLayers", 0),
            steps = obj.optInt("steps", 20),
            cfgScale = obj.optDouble("cfgScale", 7.0).toFloat(),
            aspectRatio = obj.optString("aspectRatio", "1:1"),
            sampler = obj.optString("sampler", "Euler A"),
            negativePrompt = obj.optString("negativePrompt", "low quality, blurry, distorted, watermark"),
            isDefault = obj.optBoolean("isDefault", false),
            importedAt = obj.optLong("importedAt", System.currentTimeMillis()),
        )
    }
}

enum class CronTaskType { ONE_SHOT, RECURRING }

data class CronTask(
    val id: String,
    val title: String,
    val prompt: String,
    val type: CronTaskType,
    val nextRunAt: Long,
    val recurringSchedule: String? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val lastRunAt: Long? = null,
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("prompt", prompt)
        put("type", type.name)
        put("nextRunAt", nextRunAt)
        if (recurringSchedule != null) put("recurringSchedule", recurringSchedule)
        put("isActive", isActive)
        put("createdAt", createdAt)
        if (lastRunAt != null) put("lastRunAt", lastRunAt)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): CronTask = CronTask(
            id = obj.getString("id"),
            title = obj.optString("title", "Reminder"),
            prompt = obj.optString("prompt", ""),
            type = runCatching { CronTaskType.valueOf(obj.optString("type", "ONE_SHOT")) }
                .getOrDefault(CronTaskType.ONE_SHOT),
            nextRunAt = obj.optLong("nextRunAt", System.currentTimeMillis() + 60_000),
            recurringSchedule = if (obj.has("recurringSchedule") && !obj.isNull("recurringSchedule")) obj.optString("recurringSchedule") else null,
            isActive = obj.optBoolean("isActive", true),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            lastRunAt = if (obj.has("lastRunAt") && !obj.isNull("lastRunAt")) obj.optLong("lastRunAt") else null,
        )
    }
}

data class GalleryItem(
    val filePath: String,
    val fileName: String,
    val sizeBytes: Long,
    val lastModified: Long,
) {
    val formattedSize: String
        get() = if (sizeBytes >= 1024L * 1024L) {
            "%.1f MB".format(sizeBytes / (1024.0 * 1024.0))
        } else {
            "%.0f KB".format((sizeBytes / 1024.0).coerceAtLeast(1.0))
        }
}
