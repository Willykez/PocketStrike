package com.aistudio.pocketstrike.core.db

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

class PocketStrikeRepository(private val db: AppDatabase) {
    val conversations: Flow<List<ConversationEntity>> = db.conversationsDao().watchAll()
    val personas: Flow<List<PersonaEntity>> = db.personasDao().watchAll()
    val mcpServers: Flow<List<McpServerEntity>> = db.mcpServersDao().watchAll()
    val providerConfigs: Flow<List<ProviderConfigEntity>> = db.providerConfigsDao().watchAll()

    fun watchConversation(id: String): Flow<ConversationEntity?> = db.conversationsDao().watchById(id)
    fun watchMessages(conversationId: String): Flow<List<MessageEntity>> =
        db.messagesDao().watchForConversation(conversationId)

    suspend fun ensureDefaultPersonas() {
        if (db.personasDao().getAll().isEmpty()) {
            db.personasDao().insertAllIgnore(AppDatabase.DEFAULT_PERSONAS)
        }
    }

    suspend fun getConversation(id: String): ConversationEntity? = db.conversationsDao().getById(id)
    suspend fun getMessages(conversationId: String): List<MessageEntity> =
        db.messagesDao().getForConversation(conversationId)

    suspend fun createConversation(
        title: String,
        personaId: String? = null,
        providerId: String? = null,
        model: String? = null,
        source: String = "app",
    ): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        db.conversationsDao().upsert(
            ConversationEntity(
                id = id,
                title = title.take(60).ifBlank { "New chat" },
                personaId = personaId,
                providerId = providerId,
                model = model,
                source = source,
                createdAt = now,
                updatedAt = now,
            ),
        )
        return id
    }

    suspend fun renameConversation(id: String, title: String) =
        db.conversationsDao().rename(id, title.trim().ifBlank { "Untitled" })

    suspend fun setConversationPinned(id: String, pinned: Boolean) =
        db.conversationsDao().setPinned(id, pinned)

    suspend fun setConversationMcpIds(id: String, ids: Set<String>) {
        val json = JSONArray().apply { ids.forEach { put(it) } }.toString()
        db.conversationsDao().setMcpServerIds(id, json)
    }

    suspend fun setConversationPersona(id: String, personaId: String) {
        val conv = db.conversationsDao().getById(id) ?: return
        db.conversationsDao().upsert(conv.copy(personaId = personaId))
    }

    suspend fun deleteConversation(id: String) = db.conversationsDao().deleteById(id)

    suspend fun branchConversation(sourceId: String): String? {
        val source = db.conversationsDao().getById(sourceId) ?: return null
        val sourceMessages = db.messagesDao().getForConversation(sourceId)
        val newId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        db.conversationsDao().upsert(
            source.copy(
                id = newId,
                title = "${source.title} (branch)",
                pinned = false,
                branchedFromId = sourceId,
                createdAt = now,
                updatedAt = now,
            ),
        )
        val cloned = sourceMessages.map {
            it.copy(id = UUID.randomUUID().toString(), conversationId = newId)
        }
        if (cloned.isNotEmpty()) db.messagesDao().insertAll(cloned)
        return newId
    }

    suspend fun insertMessage(message: MessageEntity) {
        db.messagesDao().insert(message)
        db.conversationsDao().touch(message.conversationId)
    }

    suspend fun deleteMessagesFrom(conversationId: String, timestamp: Long) =
        db.messagesDao().deleteFrom(conversationId, timestamp)

    suspend fun savePersona(id: String?, name: String, prompt: String, icon: String) {
        db.personasDao().upsert(
            PersonaEntity(
                id = id ?: "persona_${UUID.randomUUID()}",
                name = name.trim(),
                systemPrompt = prompt.trim(),
                icon = icon.ifBlank { "sparkle" },
                isBuiltIn = false,
            ),
        )
    }

    suspend fun deletePersona(id: String) = db.personasDao().deleteCustom(id)

    suspend fun saveMcpServer(
        id: String? = null,
        name: String,
        url: String,
        transport: String,
        enabled: Boolean = true,
    ): McpServerEntity {
        val entity = McpServerEntity(
            id = id ?: "mcp_${UUID.randomUUID()}",
            name = name.trim(),
            url = url.trim(),
            transport = transport,
            enabled = enabled,
            lastStatus = "idle",
            createdAt = System.currentTimeMillis(),
        )
        db.mcpServersDao().upsert(entity)
        return entity
    }

    suspend fun setMcpEnabled(id: String, enabled: Boolean) = db.mcpServersDao().setEnabled(id, enabled)
    suspend fun updateMcpStatus(id: String, status: String) = db.mcpServersDao().updateStatus(id, status)
    suspend fun deleteMcpServer(id: String) = db.mcpServersDao().deleteById(id)

    suspend fun getProviderConfigs(): List<ProviderConfigEntity> = db.providerConfigsDao().getAll()
    suspend fun getProviderConfig(id: String): ProviderConfigEntity? = db.providerConfigsDao().getById(id)

    suspend fun saveProviderConfig(config: ProviderConfigEntity, makeDefault: Boolean) {
        if (makeDefault) db.providerConfigsDao().clearDefaults()
        db.providerConfigsDao().upsert(config.copy(isDefault = makeDefault || config.isDefault))
    }

    suspend fun setDefaultProvider(id: String) {
        db.providerConfigsDao().clearDefaults()
        db.providerConfigsDao().markDefault(id)
    }

    suspend fun deleteProviderConfig(id: String) = db.providerConfigsDao().deleteById(id)

    suspend fun saveAgentRun(run: AgentRunEntity) = db.agentRunsDao().upsert(run)
    suspend fun getAgentRun(id: String): AgentRunEntity? = db.agentRunsDao().getById(id)

    suspend fun exportAllChatsJson(): Pair<Int, String> {
        val convs = db.conversationsDao().getAll()
        val root = JSONArray()
        for (conv in convs) {
            val msgs = db.messagesDao().getForConversation(conv.id)
            val msgsArr = JSONArray()
            for (m in msgs) {
                msgsArr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("role", m.role)
                        put("content", m.content)
                        if (m.toolName != null) put("toolName", m.toolName)
                        put("createdAt", Instant.ofEpochMilli(m.createdAt).toString())
                    },
                )
            }
            root.put(
                JSONObject().apply {
                    put(
                        "conversation",
                        JSONObject().apply {
                            put("id", conv.id)
                            put("title", conv.title)
                            put("personaId", conv.personaId ?: JSONObject.NULL)
                            put("createdAt", Instant.ofEpochMilli(conv.createdAt).toString())
                            put("updatedAt", Instant.ofEpochMilli(conv.updatedAt).toString())
                        },
                    )
                    put("messages", msgsArr)
                },
            )
        }
        return convs.size to root.toString(2)
    }

    suspend fun wipeAllChats() {
        db.messagesDao().deleteAll()
        db.conversationsDao().deleteAll()
    }
}
