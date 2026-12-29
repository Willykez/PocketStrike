package com.aistudio.pocketstrike.core.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String = "New chat",
    val personaId: String? = null,
    val providerId: String? = null,
    val model: String? = null,
    val pinned: Boolean = false,
    val branchedFromId: String? = null,
    val source: String = "app",
    val mcpServerIds: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("conversationId")],
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val content: String = "",
    val toolCallsJson: String? = null,
    val toolCallId: String? = null,
    val toolName: String? = null,
    val attachmentsJson: String? = null,
    val promptTokens: Int? = null,
    val completionTokens: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "personas")
data class PersonaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val systemPrompt: String = "",
    val icon: String = "sparkle",
    val isBuiltIn: Boolean = false,
)

@Entity(tableName = "mcp_servers")
data class McpServerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val transport: String = "streamableHttp",
    val url: String,
    val enabled: Boolean = true,
    val lastStatus: String = "idle",
    val toolConfirmations: String = "{}",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "provider_configs")
data class ProviderConfigEntity(
    @PrimaryKey val id: String,
    val type: String,
    val name: String,
    val baseUrl: String = "",
    val defaultModel: String = "",
    val paramsJson: String = "{}",
    val isDefault: Boolean = false,
    val hasKey: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "agent_runs")
data class AgentRunEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val triggerMessageId: String? = null,
    val status: String = "running",
    val stepsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
)
