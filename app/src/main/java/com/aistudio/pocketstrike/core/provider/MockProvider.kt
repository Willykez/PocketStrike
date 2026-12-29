package com.aistudio.pocketstrike.core.provider

import com.aistudio.pocketstrike.core.model.ChatStreamEvent
import com.aistudio.pocketstrike.core.model.MessageRole
import com.aistudio.pocketstrike.core.model.ProviderType
import com.aistudio.pocketstrike.core.model.ToolCallInfo
import com.aistudio.pocketstrike.core.model.UsageInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class MockProvider : AiProvider {
    override val configId: String = CONFIG_ID
    override val displayName: String = ProviderType.MOCK.displayName

    override suspend fun listModels(): List<String> = ProviderType.MOCK.suggestedModels

    override fun streamMessage(request: ChatRequest): Flow<ChatStreamEvent> = flow {
        val lastMessage = request.messages.lastOrNull()
        if (lastMessage != null && lastMessage.role == MessageRole.TOOL) {
            streamChunks(
                "Tool `${lastMessage.toolName ?: "unknown"}` returned:\n\n" +
                    "```\n${lastMessage.content}\n```\n\n" +
                    "The agent run is complete. Ask another question to continue.",
            ).forEach { emit(it) }
            emit(ChatStreamEvent.Usage(UsageInfo(64, 32)))
            emit(ChatStreamEvent.Done)
            return@flow
        }

        val lastUser = request.messages.lastOrNull { it.role == MessageRole.USER }?.content?.lowercase().orEmpty()
        if (request.tools.isNotEmpty() && lastUser.isNotBlank()) {
            val wantsTime = "time" in lastUser || "date" in lastUser
            val wantsCalc = "calculate" in lastUser || "calc" in lastUser
            if (wantsTime && request.tools.any { it.name == "get_current_time" }) {
                emit(ChatStreamEvent.TextDelta("Let me check the current time.\n\n"))
                delay(300)
                emit(ChatStreamEvent.ToolCalls(listOf(ToolCallInfo("mock_call_time", "get_current_time", "{}"))))
                emit(ChatStreamEvent.Done)
                return@flow
            }
            if (wantsCalc && request.tools.any { it.name == "calculator" }) {
                val expr = extractExpression(lastUser)
                emit(ChatStreamEvent.TextDelta("I'll compute `$expr` for you.\n\n"))
                delay(300)
                emit(ChatStreamEvent.ToolCalls(listOf(ToolCallInfo("mock_call_calc", "calculator", "{\"expression\": \"$expr\"}"))))
                emit(ChatStreamEvent.Done)
                return@flow
            }
        }

        streamChunks(CANNED_REPLY).forEach { emit(it) }
        emit(ChatStreamEvent.Usage(UsageInfo(128, 96)))
        emit(ChatStreamEvent.Done)
    }

    private suspend fun streamChunks(text: String): List<ChatStreamEvent> {
        val events = mutableListOf<ChatStreamEvent>()
        var i = 0
        while (i < text.length) {
            val end = (i + 6).coerceAtMost(text.length)
            events += ChatStreamEvent.TextDelta(text.substring(i, end))
            i = end
        }
        return events
    }

    private fun extractExpression(input: String): String {
        val match = Regex("[\\d+\\-*/(). ^%]+").findAll(input)
            .map { it.value.trim() }
            .firstOrNull { it.any(Char::isDigit) }
        return if (match.isNullOrBlank()) "2 + 2" else match
    }

    companion object {
        const val CONFIG_ID = "builtin_mock"
        private const val CANNED_REPLY = """I'm the **PocketStrike demo provider** — running fully offline.

Here's what I can render:

- **Markdown**: *italic*, **bold**, inline `code`
- Lists, quotes, and tables
- Syntax-styled code blocks:

```kotlin
fun main() {
    println("Hello from PocketStrike!")
}
```

> Add a real provider in **Settings → AI Providers** to chat with OpenAI, Claude, Gemini, Groq, OpenRouter, or Ollama.

**Agent demo:** switch to *Agent* mode above, then ask me to "calculate 42 * 17" or "what time is it" to see the tool-call loop in action."""
    }
}
