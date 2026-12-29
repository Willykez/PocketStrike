package com.aistudio.pocketstrike.core.provider

import com.aistudio.pocketstrike.core.db.ProviderConfigEntity
import com.aistudio.pocketstrike.core.model.ProviderType

object ProviderRegistry {
    fun build(config: ProviderConfigEntity, apiKey: String?): AiProvider {
        val type = ProviderType.fromId(config.type)
        val baseUrl = config.baseUrl.ifBlank { type.defaultBaseUrl }
        return when (type) {
            ProviderType.ANTHROPIC -> AnthropicProvider(config.id, baseUrl, apiKey)
            ProviderType.GEMINI -> GeminiProvider(config.id, baseUrl, apiKey)
            ProviderType.MOCK -> MockProvider()
            else -> OpenAiCompatibleProvider(config.id, type, baseUrl, apiKey)
        }
    }
}
