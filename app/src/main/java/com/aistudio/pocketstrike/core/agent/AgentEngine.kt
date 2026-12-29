package com.aistudio.pocketstrike.core.agent

import com.aistudio.pocketstrike.core.model.ChatMessage
import com.aistudio.pocketstrike.core.model.ChatStreamEvent
import com.aistudio.pocketstrike.core.model.ConfirmResult
import com.aistudio.pocketstrike.core.model.ConfirmationPolicy
import com.aistudio.pocketstrike.core.model.GenerationParams
import com.aistudio.pocketstrike.core.model.MessageRole
import com.aistudio.pocketstrike.core.model.ToolCallInfo
import com.aistudio.pocketstrike.core.model.ToolRisk
import com.aistudio.pocketstrike.core.model.UsageInfo
import com.aistudio.pocketstrike.core.provider.AiProvider
import com.aistudio.pocketstrike.core.provider.ChatRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.json.JSONObject
import java.util.UUID

sealed class AgentEvent {
    data class Status(val text: String) : AgentEvent()
    data class TextDelta(val text: String) : AgentEvent()
    data class ToolStarted(val call: ToolCallInfo) : AgentEvent()
    data class ToolCompleted(val call: ToolCallInfo, val result: String, val isError: Boolean) : AgentEvent()
    data class ToolDenied(val call: ToolCallInfo) : AgentEvent()
    data class AssistantMessage(val message: ChatMessage) : AgentEvent()
    data class Usage(val usage: UsageInfo) : AgentEvent()
    data class Error(val message: String) : AgentEvent()
    data object Finished : AgentEvent()
}

class AgentEngine(private val maxSteps: Int = 20) {
    fun run(
        provider: AiProvider,
        history: List<ChatMessage>,
        model: String,
        params: GenerationParams,
        tools: List<AgentTool>,
        policy: ConfirmationPolicy,
        requestConfirmation: suspend (AgentTool, ToolCallInfo) -> ConfirmResult,
    ): Flow<AgentEvent> = flow {
        val messages = history.toMutableList()
        val sessionApproved = mutableSetOf<String>()

        for (step in 0 until maxSteps) {
            emit(AgentEvent.Status(if (step == 0) "Thinking…" else "Thinking (step ${step + 1})…"))
            val textBuffer = StringBuilder()
            val requestedCalls = mutableListOf<ToolCallInfo>()
            var streamError: String? = null

            provider.streamMessage(
                ChatRequest(
                    messages = messages,
                    model = model,
                    params = params,
                    tools = tools.map { it.toSpec() },
                ),
            ).collect { ev ->
                when (ev) {
                    is ChatStreamEvent.TextDelta -> {
                        textBuffer.append(ev.text)
                        emit(AgentEvent.TextDelta(ev.text))
                    }
                    is ChatStreamEvent.ToolCalls -> requestedCalls += ev.calls
                    is ChatStreamEvent.Usage -> emit(AgentEvent.Usage(ev.usage))
                    is ChatStreamEvent.Error -> streamError = ev.message
                    else -> Unit
                }
            }

            if (streamError != null) {
                emit(AgentEvent.Error(streamError!!))
                return@flow
            }

            if (requestedCalls.isEmpty()) {
                val msg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = MessageRole.ASSISTANT,
                    content = textBuffer.toString(),
                )
                messages += msg
                emit(AgentEvent.AssistantMessage(msg))
                emit(AgentEvent.Finished)
                return@flow
            }

            emit(AgentEvent.Status("Executing ${requestedCalls.size} tool call${if (requestedCalls.size > 1) "s" else ""}…"))
            val resolvedCalls = mutableListOf<ToolCallInfo>()

            for (call in requestedCalls) {
                emit(AgentEvent.ToolStarted(call))
                val tool = tools.firstOrNull {
                    it.name == call.name || it.name.endsWith("__${call.name}") || call.name.endsWith("__${it.name}")
                }
                if (tool == null) {
                    val err = "Error: unknown tool \"${call.name}\"."
                    resolvedCalls += call.copy(result = err, isError = true)
                    emit(AgentEvent.ToolCompleted(call, err, true))
                    messages += ChatMessage(
                        id = UUID.randomUUID().toString(),
                        role = MessageRole.TOOL,
                        content = err,
                        toolCallId = call.id,
                        toolName = call.name,
                    )
                    continue
                }

                val needsConfirm = tool.name !in sessionApproved && when (policy) {
                    ConfirmationPolicy.ALWAYS_ASK -> true
                    ConfirmationPolicy.DESTRUCTIVE_ONLY -> tool.risk != ToolRisk.SAFE
                    ConfirmationPolicy.AUTONOMOUS -> false
                }
                if (needsConfirm) {
                    when (requestConfirmation(tool, call)) {
                        ConfirmResult.ALLOW_ALWAYS -> sessionApproved += tool.name
                        ConfirmResult.ALLOW -> Unit
                        ConfirmResult.DENY -> {
                            val deniedMsg = "The user denied permission to run \"${tool.name}\"."
                            resolvedCalls += call.copy(result = deniedMsg, isError = true)
                            emit(AgentEvent.ToolDenied(call))
                            messages += ChatMessage(
                                id = UUID.randomUUID().toString(),
                                role = MessageRole.TOOL,
                                content = deniedMsg,
                                toolCallId = call.id,
                                toolName = call.name,
                            )
                            continue
                        }
                    }
                }

                val (observation, isError) = try {
                    val args = runCatching { JSONObject(call.argumentsJson) }.getOrDefault(JSONObject())
                    tool.run(args) to false
                } catch (e: Exception) {
                    "Error running ${tool.name}: ${e.message}" to true
                }
                resolvedCalls += call.copy(result = observation, isError = isError)
                emit(AgentEvent.ToolCompleted(call, observation, isError))
                messages += ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = MessageRole.TOOL,
                    content = observation,
                    toolCallId = call.id,
                    toolName = call.name,
                )
            }

            messages += ChatMessage(
                id = UUID.randomUUID().toString(),
                role = MessageRole.ASSISTANT,
                content = textBuffer.toString(),
                toolCalls = resolvedCalls,
            )
            // Keep assistant message with tool calls persisted in history order:
            // Swap the last assistant message right before the tool responses for provider compliance.
            val lastIdx = messages.lastIndex
            val toolStart = lastIdx - resolvedCalls.size
            if (toolStart >= 0) {
                val assistantMsg = messages.removeAt(lastIdx)
                messages.add(toolStart, assistantMsg)
            }
        }

        emit(AgentEvent.Status("Summarizing actions…"))
        val finalBuf = StringBuilder()
        provider.streamMessage(ChatRequest(messages, model, params, emptyList())).collect { ev ->
            if (ev is ChatStreamEvent.TextDelta) {
                finalBuf.append(ev.text)
                emit(AgentEvent.TextDelta(ev.text))
            }
        }
        if (finalBuf.isNotEmpty()) {
            emit(
                AgentEvent.AssistantMessage(
                    ChatMessage(UUID.randomUUID().toString(), MessageRole.ASSISTANT, finalBuf.toString()),
                ),
            )
        }
        emit(AgentEvent.Finished)
    }
}
