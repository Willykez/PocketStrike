package com.aistudio.pocketstrike.core.provider

import com.aistudio.pocketstrike.core.model.ChatMessage
import com.aistudio.pocketstrike.core.model.ChatStreamEvent
import com.aistudio.pocketstrike.core.model.GenerationParams
import com.aistudio.pocketstrike.core.model.ProviderToolSpec
import kotlinx.coroutines.flow.Flow

data class ChatRequest(
    val messages: List<ChatMessage>,
    val model: String,
    val params: GenerationParams,
    val tools: List<ProviderToolSpec> = emptyList(),
)

interface AiProvider {
    val configId: String
    val displayName: String
    val supportsTools: Boolean get() = true

    fun streamMessage(request: ChatRequest): Flow<ChatStreamEvent>
    suspend fun listModels(): List<String>
}
