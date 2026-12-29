package com.aistudio.pocketstrike.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.pocketstrike.PocketStrikeApp
import com.aistudio.pocketstrike.core.agent.AgentEngine
import com.aistudio.pocketstrike.core.agent.AgentEvent
import com.aistudio.pocketstrike.core.agent.AgentTool
import com.aistudio.pocketstrike.core.agent.BuiltInAgentTools
import com.aistudio.pocketstrike.core.db.AgentRunEntity
import com.aistudio.pocketstrike.core.db.ConversationEntity
import com.aistudio.pocketstrike.core.db.McpServerEntity
import com.aistudio.pocketstrike.core.db.MessageEntity
import com.aistudio.pocketstrike.core.db.PersonaEntity
import com.aistudio.pocketstrike.core.db.ProviderConfigEntity
import com.aistudio.pocketstrike.core.model.AgentStepItem
import com.aistudio.pocketstrike.core.model.AgentStepKind
import com.aistudio.pocketstrike.core.model.AttachmentMeta
import com.aistudio.pocketstrike.core.model.ChatMessage
import com.aistudio.pocketstrike.core.model.ChatMode
import com.aistudio.pocketstrike.core.model.ChatStreamEvent
import com.aistudio.pocketstrike.core.model.ConfirmResult
import com.aistudio.pocketstrike.core.model.ConfirmationPolicy
import com.aistudio.pocketstrike.core.model.CronTask
import com.aistudio.pocketstrike.core.model.CronTaskType
import com.aistudio.pocketstrike.core.model.GalleryItem
import com.aistudio.pocketstrike.core.model.GenerationParams
import com.aistudio.pocketstrike.core.model.LocalModelInfo
import com.aistudio.pocketstrike.core.model.LocalModelType
import com.aistudio.pocketstrike.core.model.MessageRole
import com.aistudio.pocketstrike.core.model.ProviderType
import com.aistudio.pocketstrike.core.model.ToolCallInfo
import com.aistudio.pocketstrike.core.provider.ChatRequest
import com.aistudio.pocketstrike.core.provider.MockProvider
import com.aistudio.pocketstrike.core.provider.ProviderRegistry
import com.aistudio.pocketstrike.core.storage.AgentToolsConfig
import com.aistudio.pocketstrike.core.storage.HermesMemoryState
import com.aistudio.pocketstrike.core.storage.MemoryConfig
import com.aistudio.pocketstrike.core.storage.TelegramConfig
import com.aistudio.pocketstrike.core.telegram.TelegramBridgeStatus
import com.aistudio.pocketstrike.ui.theme.AppThemeMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PendingToolConfirmation(
    val tool: AgentTool,
    val call: ToolCallInfo,
    val deferred: CompletableDeferred<ConfirmResult>,
)

data class DownloadState(
    val progress: Float = 0f,
    val statusText: String = "",
)

data class ChatUiState(
    val activeConversationId: String? = null,
    val mode: ChatMode = ChatMode.CHAT,
    val isStreaming: Boolean = false,
    val isGeneratingImage: Boolean = false,
    val streamingText: String = "",
    val tokensPerSecond: Double? = null,
    val agentStatus: String = "",
    val agentSteps: List<AgentStepItem> = emptyList(),
    val lastAgentRunId: String? = null,
    val pendingAttachments: List<AttachmentMeta> = emptyList(),
    val pendingConfirmation: PendingToolConfirmation? = null,
    val errorMessage: String? = null,
    val imageSteps: Int = 20,
    val imageAspectRatio: String = "1:1",
    val imageSampler: String = "Euler A",
    val isVoiceListening: Boolean = false,
    val searchQuery: String = "",
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as PocketStrikeApp).container
    private val repo = container.repository
    private val prefs = container.preferences
    private val keyStore = container.secureKeyStore
    private val localManager = container.localModelManager
    private val mcpManager = container.mcpClientManager
    private val telegramBridge = container.telegramBridge
    private val agentEngine = AgentEngine()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbar = _snackbar.asSharedFlow()

    val onboardingDone: StateFlow<Boolean?> = prefs.onboardingDone
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val themeMode: StateFlow<AppThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppThemeMode.DARK)

    val confirmPolicy: StateFlow<ConfirmationPolicy> = prefs.confirmPolicy
        .stateIn(viewModelScope, SharingStarted.Eagerly, ConfirmationPolicy.DESTRUCTIVE_ONLY)

    val allowedFolders: StateFlow<List<String>> = prefs.allowedFolders
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val generationParams: StateFlow<GenerationParams> = prefs.generationParams
        .stateIn(viewModelScope, SharingStarted.Eagerly, GenerationParams())

    val agentToolsConfig: StateFlow<AgentToolsConfig> = prefs.agentToolsConfig
        .stateIn(viewModelScope, SharingStarted.Eagerly, AgentToolsConfig())

    val memoryConfig: StateFlow<MemoryConfig> = prefs.memoryConfig
        .stateIn(viewModelScope, SharingStarted.Eagerly, MemoryConfig())

    val hermesMemory: StateFlow<HermesMemoryState> = prefs.hermesMemory
        .stateIn(viewModelScope, SharingStarted.Eagerly, HermesMemoryState())

    val telegramConfig: StateFlow<TelegramConfig> = prefs.telegramConfig
        .stateIn(viewModelScope, SharingStarted.Eagerly, TelegramConfig())

    val conversations: StateFlow<List<ConversationEntity>> = repo.conversations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val personas: StateFlow<List<PersonaEntity>> = repo.personas
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val mcpServers: StateFlow<List<McpServerEntity>> = repo.mcpServers
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val providerConfigs: StateFlow<List<ProviderConfigEntity>> = repo.providerConfigs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _chatState = MutableStateFlow(ChatUiState())
    val chatState: StateFlow<ChatUiState> = _chatState.asStateFlow()

    val activeConversation: StateFlow<ConversationEntity?> = _chatState
        .map { it.activeConversationId }
        .flatMapLatest { id -> if (id == null) flowOf(null) else repo.watchConversation(id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activeMessages: StateFlow<List<ChatMessage>> = _chatState
        .map { it.activeConversationId }
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repo.watchMessages(id).map { list -> list.map { it.toDomain() } }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _localModels = MutableStateFlow<List<LocalModelInfo>>(emptyList())
    val localModels: StateFlow<List<LocalModelInfo>> = _localModels.asStateFlow()

    val activeLocalModelId: StateFlow<String?> = prefs.activeLocalModelId
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activeLocalModel: StateFlow<LocalModelInfo?> = combine(
        _localModels,
        activeLocalModelId,
    ) { models, id ->
        models.firstOrNull { it.id == id } ?: models.firstOrNull { it.isDefault } ?: models.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _downloads = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadState>> = _downloads.asStateFlow()

    private val _cronTasks = MutableStateFlow<List<CronTask>>(emptyList())
    val cronTasks: StateFlow<List<CronTask>> = _cronTasks.asStateFlow()

    private val _galleryItems = MutableStateFlow<List<GalleryItem>>(emptyList())
    val galleryItems: StateFlow<List<GalleryItem>> = _galleryItems.asStateFlow()

    private val _telegramStatus = MutableStateFlow(TelegramBridgeStatus.DISABLED)
    val telegramStatus: StateFlow<TelegramBridgeStatus> = _telegramStatus.asStateFlow()

    private val _telegramBotHandle = MutableStateFlow<String?>(null)
    val telegramBotHandle: StateFlow<String?> = _telegramBotHandle.asStateFlow()

    private val _mcpToolsCache = MutableStateFlow<Map<String, List<AgentTool>>>(emptyMap())
    val mcpToolsCache: StateFlow<Map<String, List<AgentTool>>> = _mcpToolsCache.asStateFlow()

    private var streamingJob: Job? = null
    private var downloadJobs = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch {
            repo.ensureDefaultPersonas()
            loadLocalModels()
            loadCronTasks()
            refreshGallery()
            startCronTicker()
            val tc = prefs.telegramConfig.first()
            if (tc.enabled && !keyStore.readTelegramToken().isNullOrBlank()) {
                _telegramStatus.value = TelegramBridgeStatus.POLLING
            }
        }
    }

    private suspend fun loadLocalModels() {
        val raw = prefs.localModelsRaw.first()
        val presets = localManager.defaultPresetModels()
        val saved = if (raw.isNullOrBlank()) {
            presets
        } else {
            runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { LocalModelInfo.fromJsonObject(arr.getJSONObject(it)) }
            }.getOrDefault(presets)
        }
        val mergedIds = saved.map { it.id }.toSet()
        val combined = saved + presets.filter { it.id !in mergedIds }
        _localModels.value = combined
        if (prefs.activeLocalModelId.first() == null) {
            combined.firstOrNull { it.isDefault }?.let { prefs.setActiveLocalModelId(it.id) }
        }
    }

    private suspend fun loadCronTasks() {
        val raw = prefs.cronTasksRaw.first()
        if (!raw.isNullOrBlank()) {
            _cronTasks.value = runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { CronTask.fromJsonObject(arr.getJSONObject(it)) }
            }.getOrDefault(emptyList())
        }
    }

    private fun startCronTicker() {
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                val now = System.currentTimeMillis()
                var changed = false
                val updated = _cronTasks.value.map { task ->
                    if (task.isActive && task.nextRunAt <= now) {
                        changed = true
                        _snackbar.tryEmit("Reminder: ${task.title}")
                        if (task.type == CronTaskType.ONE_SHOT) {
                            task.copy(isActive = false, lastRunAt = now)
                        } else {
                            task.copy(nextRunAt = now + 24L * 60L * 60L * 1000L, lastRunAt = now)
                        }
                    } else task
                }
                if (changed) {
                    _cronTasks.value = updated
                    prefs.saveCronTasks(updated)
                }
            }
        }
    }

    fun emitMessage(text: String) {
        _snackbar.tryEmit(text)
    }

    fun completeOnboarding() = viewModelScope.launch {
        prefs.setOnboardingDone(true)
    }

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch {
        prefs.setThemeMode(mode)
    }

    fun setChatMode(mode: ChatMode) {
        _chatState.value = _chatState.value.copy(mode = mode, errorMessage = null)
    }

    fun setSearchQuery(query: String) {
        _chatState.value = _chatState.value.copy(searchQuery = query)
    }

    fun toggleVoiceListening() {
        val next = !_chatState.value.isVoiceListening
        _chatState.value = _chatState.value.copy(isVoiceListening = next)
        if (next) _snackbar.tryEmit("Voice input toggle enabled — connect system recognizer to dictate.")
    }

    fun updateImageParams(steps: Int? = null, aspectRatio: String? = null, sampler: String? = null) {
        val cur = _chatState.value
        _chatState.value = cur.copy(
            imageSteps = steps ?: cur.imageSteps,
            imageAspectRatio = aspectRatio ?: cur.imageAspectRatio,
            imageSampler = sampler ?: cur.imageSampler,
        )
    }

    fun openConversation(id: String?) {
        stopStreaming()
        _chatState.value = _chatState.value.copy(
            activeConversationId = id,
            streamingText = "",
            agentSteps = emptyList(),
            agentStatus = "",
            errorMessage = null,
            tokensPerSecond = null,
        )
    }

    fun newChat() {
        openConversation(null)
    }

    fun renameConversation(id: String, title: String) = viewModelScope.launch {
        repo.renameConversation(id, title)
    }

    fun togglePinConversation(id: String, pinned: Boolean) = viewModelScope.launch {
        repo.setConversationPinned(id, pinned)
    }

    fun deleteConversation(id: String) = viewModelScope.launch {
        repo.deleteConversation(id)
        if (_chatState.value.activeConversationId == id) openConversation(null)
    }

    fun branchConversation(id: String) = viewModelScope.launch {
        val branched = repo.branchConversation(id)
        if (branched != null) {
            openConversation(branched)
            _snackbar.tryEmit("Conversation branched")
        }
    }

    fun attachDocument(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val cr = getApplication<Application>().contentResolver
        var displayName = "attachment"
        var size: Long? = null
        cr.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        val mime = cr.getType(uri) ?: "application/octet-stream"
        val dir = File(getApplication<Application>().filesDir, "attachments").apply { mkdirs() }
        val safeName = "${System.currentTimeMillis()}_${displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
        val outFile = File(dir, safeName)
        runCatching {
            cr.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
        }.onSuccess {
            val meta = AttachmentMeta(displayName, outFile.absolutePath, mime, size ?: outFile.length())
            _chatState.value = _chatState.value.copy(
                pendingAttachments = _chatState.value.pendingAttachments + meta,
            )
        }.onFailure {
            _snackbar.tryEmit("Could not attach file: ${it.message}")
        }
    }

    fun removeAttachment(path: String) {
        _chatState.value = _chatState.value.copy(
            pendingAttachments = _chatState.value.pendingAttachments.filterNot { it.path == path },
        )
    }

    fun stopStreaming() {
        streamingJob?.cancel()
        streamingJob = null
        _chatState.value.pendingConfirmation?.deferred?.complete(ConfirmResult.DENY)
        _chatState.value = _chatState.value.copy(
            isStreaming = false,
            isGeneratingImage = false,
            agentStatus = "",
            pendingConfirmation = null,
        )
    }

    fun respondToolConfirmation(result: ConfirmResult) {
        val pending = _chatState.value.pendingConfirmation ?: return
        _chatState.value = _chatState.value.copy(pendingConfirmation = null)
        pending.deferred.complete(result)
    }

    fun clearError() {
        _chatState.value = _chatState.value.copy(errorMessage = null)
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        val attachments = _chatState.value.pendingAttachments
        if (text.isEmpty() && attachments.isEmpty()) return
        if (_chatState.value.isStreaming) return

        streamingJob = viewModelScope.launch {
            val providerCfg = resolveDefaultProvider()
            val convId = _chatState.value.activeConversationId ?: run {
                val created = repo.createConversation(
                    title = text.take(48).ifBlank { attachments.firstOrNull()?.name ?: "New chat" },
                    personaId = "persona_general",
                    providerId = providerCfg?.id,
                    model = providerCfg?.defaultModel,
                )
                _chatState.value = _chatState.value.copy(activeConversationId = created)
                created
            }

            val userMsg = MessageEntity(
                id = UUID.randomUUID().toString(),
                conversationId = convId,
                role = MessageRole.USER.value,
                content = text,
                attachmentsJson = if (attachments.isNotEmpty()) AttachmentMeta.listToJson(attachments) else null,
                createdAt = System.currentTimeMillis(),
            )
            repo.insertMessage(userMsg)
            _chatState.value = _chatState.value.copy(
                pendingAttachments = emptyList(),
                streamingText = "",
                agentSteps = emptyList(),
                errorMessage = null,
                tokensPerSecond = null,
                isStreaming = true,
            )

            // Handle /image command or Local image model
            val lower = text.lowercase()
            val activeLocal = activeLocalModel.value
            val isImageCommand = lower.startsWith("/image ") || lower.startsWith("/img ") ||
                lower.startsWith("generate image:") || lower.startsWith("draw:") ||
                (_chatState.value.mode == ChatMode.LOCAL && activeLocal?.type == LocalModelType.IMAGE_MODEL)

            if (isImageCommand) {
                handleImageGeneration(convId, text)
                return@launch
            }

            // Local GGUF chat model honesty guard (native llama.cpp .so bridge not bundled)
            if (_chatState.value.mode == ChatMode.LOCAL && activeLocal != null) {
                val isDownloaded = localManager.isModelFilePresent(activeLocal)
                val notice = buildString {
                    appendLine("Local mode is configured with **${activeLocal.name}** (${activeLocal.quantization}).")
                    appendLine()
                    if (!isDownloaded) {
                        appendLine("The model weights are not downloaded yet. Open **Settings → Local & Offline Models** to download or import a `.gguf` file.")
                    } else {
                        appendLine("Model file is stored on device, however the native **llama.cpp NDK runtime bridge** (`.so` inference library) is not bundled in this Android build yet.")
                    }
                    appendLine()
                    appendLine("Tip: Switch to **Chat** or **Agent** mode for live cloud/demo streaming responses, or select **SD-Turbo-Image-Gen.gguf** in Local mode for AI image generation.")
                }
                repo.insertMessage(
                    MessageEntity(
                        id = UUID.randomUUID().toString(),
                        conversationId = convId,
                        role = MessageRole.ASSISTANT.value,
                        content = notice.trim(),
                        createdAt = System.currentTimeMillis(),
                    ),
                )
                _chatState.value = _chatState.value.copy(isStreaming = false)
                return@launch
            }

            // Build system prompt combining Persona + Hermes Memory + custom prompt
            val baseParams = generationParams.value
            val conv = repo.getConversation(convId)
            val personaPrompt = personas.value.firstOrNull { it.id == conv?.personaId }?.systemPrompt.orEmpty()
            val hermesCtx = if (memoryConfig.value.enableRag) hermesMemory.value.buildSystemContext() else ""
            val combinedSystem = listOf(baseParams.systemPrompt, personaPrompt, hermesCtx)
                .filter { it.isNotBlank() }
                .joinToString("\n\n")
            val params = baseParams.copy(systemPrompt = combinedSystem)

            val history = repo.getMessages(convId)
                .takeLast(memoryConfig.value.contextWindow.coerceAtLeast(4))
                .map { it.toDomain() }

            val provider = if (providerCfg != null) {
                ProviderRegistry.build(providerCfg, keyStore.readProviderKey(providerCfg.id))
            } else {
                MockProvider()
            }
            val model = providerCfg?.defaultModel?.ifBlank { "pocketstrike-demo-1" } ?: "pocketstrike-demo-1"

            if (_chatState.value.mode == ChatMode.AGENT) {
                runAgentLoop(convId, provider, model, params, history)
            } else {
                runStandardChat(convId, provider, model, params, history)
            }
        }
    }

    private suspend fun handleImageGeneration(convId: String, rawText: String) {
        val prompt = rawText
            .removePrefix("/image ").removePrefix("/img ")
            .removePrefix("generate image:").removePrefix("draw:")
            .trim()
            .ifBlank { "Abstract futuristic geometric neon orb, 8k cinematic" }
        _chatState.value = _chatState.value.copy(isGeneratingImage = true, agentStatus = "Synthesizing image…")
        try {
            val file = localManager.synthesizeImage(prompt, _chatState.value.imageAspectRatio)
            val md = "Generated image for *\"$prompt\"*\n\n![Generated Image](file://${file.absolutePath})"
            repo.insertMessage(
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = convId,
                    role = MessageRole.ASSISTANT.value,
                    content = md,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            refreshGallery()
        } catch (e: Exception) {
            _chatState.value = _chatState.value.copy(errorMessage = "Image generation failed: ${e.message}")
        } finally {
            _chatState.value = _chatState.value.copy(isStreaming = false, isGeneratingImage = false, agentStatus = "")
        }
    }

    private suspend fun runStandardChat(
        convId: String,
        provider: com.aistudio.pocketstrike.core.provider.AiProvider,
        model: String,
        params: GenerationParams,
        history: List<ChatMessage>,
    ) {
        val buffer = StringBuilder()
        var lastTps: Double? = null
        var tokenCount: Int? = null
        try {
            provider.streamMessage(ChatRequest(history, model, params)).collect { ev ->
                when (ev) {
                    is ChatStreamEvent.TextDelta -> {
                        buffer.append(ev.text)
                        _chatState.value = _chatState.value.copy(streamingText = buffer.toString())
                    }
                    is ChatStreamEvent.SpeedMetrics -> {
                        lastTps = ev.tokensPerSecond
                        tokenCount = ev.tokenCount
                        _chatState.value = _chatState.value.copy(tokensPerSecond = ev.tokensPerSecond)
                    }
                    is ChatStreamEvent.Error -> {
                        _chatState.value = _chatState.value.copy(errorMessage = ev.message)
                    }
                    else -> Unit
                }
            }
            if (buffer.isNotEmpty()) {
                repo.insertMessage(
                    MessageEntity(
                        id = UUID.randomUUID().toString(),
                        conversationId = convId,
                        role = MessageRole.ASSISTANT.value,
                        content = buffer.toString(),
                        completionTokens = tokenCount,
                        createdAt = System.currentTimeMillis(),
                    ),
                )
            }
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                _chatState.value = _chatState.value.copy(errorMessage = e.message ?: "Stream error")
            }
        } finally {
            _chatState.value = _chatState.value.copy(
                isStreaming = false,
                streamingText = "",
                tokensPerSecond = lastTps,
            )
        }
    }

    private suspend fun runAgentLoop(
        convId: String,
        provider: com.aistudio.pocketstrike.core.provider.AiProvider,
        model: String,
        params: GenerationParams,
        history: List<ChatMessage>,
    ) {
        val builtIn = BuiltInAgentTools.buildAll(
            context = getApplication(),
            config = agentToolsConfig.value,
            allowedRoots = allowedFolders.value,
            localModelManager = localManager,
            onLearnPreference = { pref ->
                val cur = hermesMemory.value.userProfile
                if (!cur.contains(pref, ignoreCase = true)) {
                    prefs.saveHermesUser("$cur• $pref\n")
                }
            },
            onRememberFact = { fact ->
                val cur = hermesMemory.value.memoryBase
                if (!cur.contains(fact, ignoreCase = true)) {
                    prefs.saveHermesMemory("$cur• $fact\n")
                }
            },
            onUpdateSoul = { trait ->
                val cur = hermesMemory.value.agentSoul
                prefs.saveHermesSoul("$cur• $trait\n")
            },
            onScheduleTask = { task ->
                val updated = _cronTasks.value + task
                _cronTasks.value = updated
                prefs.saveCronTasks(updated)
            },
            onListTasks = { _cronTasks.value },
            onCancelTaskByKeyword = { kw ->
                val updated = _cronTasks.value.filterNot {
                    it.title.contains(kw, ignoreCase = true) || it.prompt.contains(kw, ignoreCase = true)
                }
                _cronTasks.value = updated
                prefs.saveCronTasks(updated)
            },
        )
        val conv = repo.getConversation(convId)
        val enabledMcpIds = parseStringArray(conv?.mcpServerIds)
        val mcpTools = mcpServers.value
            .filter { it.enabled && (enabledMcpIds.isEmpty() || it.id in enabledMcpIds) }
            .flatMap { _mcpToolsCache.value[it.id].orEmpty() }
        val allTools = builtIn + mcpTools

        val runId = UUID.randomUUID().toString()
        val steps = mutableListOf<AgentStepItem>()
        val buffer = StringBuilder()

        try {
            agentEngine.run(
                provider = provider,
                history = history,
                model = model,
                params = params,
                tools = allTools,
                policy = confirmPolicy.value,
                requestConfirmation = { tool, call ->
                    val deferred = CompletableDeferred<ConfirmResult>()
                    _chatState.value = _chatState.value.copy(
                        pendingConfirmation = PendingToolConfirmation(tool, call, deferred),
                    )
                    deferred.await()
                },
            ).collect { ev ->
                when (ev) {
                    is AgentEvent.Status -> {
                        val step = AgentStepItem(UUID.randomUUID().toString(), AgentStepKind.STATUS, ev.text)
                        steps += step
                        _chatState.value = _chatState.value.copy(agentStatus = ev.text, agentSteps = steps.toList())
                    }
                    is AgentEvent.TextDelta -> {
                        buffer.append(ev.text)
                        _chatState.value = _chatState.value.copy(streamingText = buffer.toString())
                    }
                    is AgentEvent.ToolStarted -> {
                        steps += AgentStepItem(UUID.randomUUID().toString(), AgentStepKind.TOOL_CALL, ev.call.name, ev.call.argumentsJson)
                        _chatState.value = _chatState.value.copy(agentSteps = steps.toList())
                    }
                    is AgentEvent.ToolCompleted -> {
                        steps += AgentStepItem(UUID.randomUUID().toString(), AgentStepKind.TOOL_RESULT, ev.call.name, ev.result, ev.isError)
                        _chatState.value = _chatState.value.copy(agentSteps = steps.toList())
                        if (ev.call.name == "generate_image") refreshGallery()
                    }
                    is AgentEvent.ToolDenied -> {
                        steps += AgentStepItem(UUID.randomUUID().toString(), AgentStepKind.DENIED, "Denied: ${ev.call.name}")
                        _chatState.value = _chatState.value.copy(agentSteps = steps.toList())
                    }
                    is AgentEvent.AssistantMessage -> {
                        repo.insertMessage(
                            MessageEntity(
                                id = ev.message.id,
                                conversationId = convId,
                                role = MessageRole.ASSISTANT.value,
                                content = ev.message.content,
                                toolCallsJson = if (ev.message.toolCalls.isNotEmpty()) ToolCallInfo.listToJson(ev.message.toolCalls) else null,
                                createdAt = System.currentTimeMillis(),
                            ),
                        )
                    }
                    is AgentEvent.Error -> {
                        steps += AgentStepItem(UUID.randomUUID().toString(), AgentStepKind.ERROR, "Error", ev.message, true)
                        _chatState.value = _chatState.value.copy(errorMessage = ev.message, agentSteps = steps.toList())
                    }
                    is AgentEvent.Usage -> Unit
                    AgentEvent.Finished -> Unit
                }
            }
            val stepsJson = JSONArray().apply {
                steps.forEach { s ->
                    put(
                        JSONObject().apply {
                            put("id", s.id)
                            put("kind", s.kind.name)
                            put("label", s.label)
                            if (s.detail != null) put("detail", s.detail)
                            put("isError", s.isError)
                            put("timestamp", s.timestamp)
                        },
                    )
                }
            }.toString()
            repo.saveAgentRun(
                AgentRunEntity(
                    id = runId,
                    conversationId = convId,
                    status = if (_chatState.value.errorMessage == null) "completed" else "error",
                    stepsJson = stepsJson,
                ),
            )
            _chatState.value = _chatState.value.copy(lastAgentRunId = runId)
        } finally {
            _chatState.value = _chatState.value.copy(isStreaming = false, streamingText = "", agentStatus = "")
        }
    }

    fun editAndResend(message: ChatMessage, newText: String) = viewModelScope.launch {
        val convId = _chatState.value.activeConversationId ?: return@launch
        repo.deleteMessagesFrom(convId, message.createdAt)
        sendMessage(newText)
    }

    fun regenerateLast() = viewModelScope.launch {
        val convId = _chatState.value.activeConversationId ?: return@launch
        val msgs = repo.getMessages(convId)
        val lastUser = msgs.lastOrNull { it.role == MessageRole.USER.value } ?: return@launch
        val lastAssistant = msgs.lastOrNull { it.role == MessageRole.ASSISTANT.value }
        if (lastAssistant != null && lastAssistant.createdAt >= lastUser.createdAt) {
            repo.deleteMessagesFrom(convId, lastAssistant.createdAt)
        }
        val prompt = lastUser.content
        repo.deleteMessagesFrom(convId, lastUser.createdAt)
        sendMessage(prompt)
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        _snackbar.tryEmit("Copied to clipboard")
    }

    // Personas
    fun setActiveConversationPersona(personaId: String) = viewModelScope.launch {
        val convId = _chatState.value.activeConversationId
        if (convId != null) {
            repo.setConversationPersona(convId, personaId)
        }
        _snackbar.tryEmit("Persona updated")
    }

    fun savePersona(id: String?, name: String, prompt: String, icon: String) = viewModelScope.launch {
        repo.savePersona(id, name, prompt, icon)
        _snackbar.tryEmit("Persona saved")
    }

    fun deletePersona(id: String) = viewModelScope.launch {
        repo.deletePersona(id)
    }

    // Providers
    private suspend fun resolveDefaultProvider(): ProviderConfigEntity? {
        val all = repo.getProviderConfigs()
        return all.firstOrNull { it.isDefault } ?: all.firstOrNull()
    }

    fun getProviderKey(id: String): String = keyStore.readProviderKey(id).orEmpty()

    fun saveProvider(
        id: String?,
        type: ProviderType,
        name: String,
        baseUrl: String,
        defaultModel: String,
        apiKey: String,
        makeDefault: Boolean,
    ) = viewModelScope.launch {
        val cfgId = id ?: "prov_${UUID.randomUUID()}"
        if (apiKey.isNotBlank()) keyStore.writeProviderKey(cfgId, apiKey)
        else if (id == null) keyStore.deleteProviderKey(cfgId)
        val hasKey = apiKey.isNotBlank() || !keyStore.readProviderKey(cfgId).isNullOrBlank()
        repo.saveProviderConfig(
            ProviderConfigEntity(
                id = cfgId,
                type = type.id,
                name = name.trim().ifBlank { type.displayName },
                baseUrl = baseUrl.trim().ifBlank { type.defaultBaseUrl },
                defaultModel = defaultModel.trim().ifBlank { type.suggestedModels.firstOrNull().orEmpty() },
                isDefault = makeDefault,
                hasKey = hasKey,
            ),
            makeDefault = makeDefault,
        )
        _snackbar.tryEmit("Provider saved")
    }

    fun setDefaultProvider(id: String) = viewModelScope.launch {
        repo.setDefaultProvider(id)
    }

    fun deleteProvider(id: String) = viewModelScope.launch {
        keyStore.deleteProviderKey(id)
        repo.deleteProviderConfig(id)
    }

    suspend fun fetchProviderModels(type: ProviderType, baseUrl: String, apiKey: String): List<String> {
        val tempCfg = ProviderConfigEntity("tmp", type.id, type.displayName, baseUrl.ifBlank { type.defaultBaseUrl })
        val provider = ProviderRegistry.build(tempCfg, apiKey.ifBlank { null })
        return runCatching { provider.listModels() }.getOrDefault(type.suggestedModels)
    }

    // MCP Servers
    fun saveMcpServer(id: String? = null, name: String, url: String, transport: String) = viewModelScope.launch {
        val entity = repo.saveMcpServer(id, name, url, transport)
        probeMcpServer(entity)
    }

    fun setMcpEnabled(id: String, enabled: Boolean) = viewModelScope.launch {
        repo.setMcpEnabled(id, enabled)
    }

    fun toggleConversationMcp(serverId: String) = viewModelScope.launch {
        val convId = _chatState.value.activeConversationId ?: return@launch
        val conv = repo.getConversation(convId) ?: return@launch
        val set = parseStringArray(conv.mcpServerIds).toMutableSet()
        if (!set.add(serverId)) set.remove(serverId)
        repo.setConversationMcpIds(convId, set)
    }

    fun probeMcpServer(server: McpServerEntity) = viewModelScope.launch {
        repo.updateMcpStatus(server.id, "connecting")
        val result = mcpManager.probeTools(server)
        result.onSuccess { tools ->
            _mcpToolsCache.value = _mcpToolsCache.value + (server.id to tools)
            repo.updateMcpStatus(server.id, "connected (${tools.size} tools)")
            _snackbar.tryEmit("${server.name}: ${tools.size} tools ready")
        }.onFailure { err ->
            repo.updateMcpStatus(server.id, "error: ${err.message?.take(48)}")
            _snackbar.tryEmit("MCP probe failed: ${err.message}")
        }
    }

    fun deleteMcpServer(id: String) = viewModelScope.launch {
        _mcpToolsCache.value = _mcpToolsCache.value - id
        repo.deleteMcpServer(id)
    }

    // Local models
    fun isModelDownloaded(model: LocalModelInfo): Boolean = localManager.isModelFilePresent(model)

    fun downloadLocalModel(model: LocalModelInfo) {
        if (downloadJobs.containsKey(model.id)) return
        val job = viewModelScope.launch {
            _downloads.value = _downloads.value + (model.id to DownloadState(0f, "Starting…"))
            val res = localManager.downloadModel(model) { progress, status ->
                _downloads.value = _downloads.value + (model.id to DownloadState(progress, status))
            }
            _downloads.value = _downloads.value - model.id
            downloadJobs.remove(model.id)
            res.onSuccess { file ->
                val updated = _localModels.value.map {
                    if (it.id == model.id) it.copy(filePath = file.absolutePath, fileSizeBytes = file.length()) else it
                }
                _localModels.value = updated
                prefs.saveLocalModels(updated)
                _snackbar.tryEmit("Downloaded ${model.name}")
            }.onFailure { err ->
                _snackbar.tryEmit("Download stopped: ${err.message}")
            }
        }
        downloadJobs[model.id] = job
    }

    fun cancelLocalDownload(modelId: String) {
        localManager.cancelDownload(modelId)
        downloadJobs.remove(modelId)?.cancel()
        _downloads.value = _downloads.value - modelId
    }

    fun importLocalModel(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val cr = getApplication<Application>().contentResolver
        var fileName = "imported_model.gguf"
        cr.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) fileName = cursor.getString(idx) ?: fileName
            }
        }
        val target = File(localManager.modelsDir, fileName)
        runCatching {
            cr.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { out -> input.copyTo(out) }
            }
        }.onSuccess {
            val info = LocalModelInfo(
                id = "custom_${System.currentTimeMillis()}",
                name = fileName,
                filePath = target.absolutePath,
                fileSizeBytes = target.length(),
                type = if (fileName.contains("heretic", true) || fileName.contains("abliterated", true) || fileName.contains("uncensored", true)) {
                    LocalModelType.UNCENSORED_GGUF
                } else LocalModelType.CHAT_GGUF,
                quantization = "GGUF",
                ramUsageMb = (target.length() / (1024.0 * 1024.0) * 1.2).coerceAtLeast(128.0),
                description = "Imported local model file.",
            )
            val updated = listOf(info) + _localModels.value
            _localModels.value = updated
            prefs.saveLocalModels(updated)
            prefs.setActiveLocalModelId(info.id)
            _snackbar.tryEmit("Imported $fileName")
        }.onFailure {
            _snackbar.tryEmit("Import failed: ${it.message}")
        }
    }

    fun toggleLoadLocalModel(model: LocalModelInfo) = viewModelScope.launch {
        val updated = _localModels.value.map {
            if (it.id == model.id) it.copy(isLoadedInRam = !it.isLoadedInRam)
            else if (!model.isLoadedInRam) it.copy(isLoadedInRam = false)
            else it
        }
        _localModels.value = updated
        prefs.saveLocalModels(updated)
        if (!model.isLoadedInRam) prefs.setActiveLocalModelId(model.id)
    }

    fun selectActiveLocalModel(modelId: String) = viewModelScope.launch {
        prefs.setActiveLocalModelId(modelId)
    }

    fun updateLocalModelConfig(modelId: String, contextSize: Int, threads: Int, gpuLayers: Int) = viewModelScope.launch {
        val updated = _localModels.value.map {
            if (it.id == modelId) it.copy(contextSize = contextSize, threads = threads, gpuLayers = gpuLayers) else it
        }
        _localModels.value = updated
        prefs.saveLocalModels(updated)
    }

    // Gallery
    fun refreshGallery() = viewModelScope.launch(Dispatchers.IO) {
        _galleryItems.value = localManager.scanGalleryImages()
    }

    fun deleteGalleryItem(path: String) = viewModelScope.launch(Dispatchers.IO) {
        localManager.deleteGalleryImage(path)
        _galleryItems.value = localManager.scanGalleryImages()
    }

    // Settings
    fun saveGenerationParams(params: GenerationParams) = viewModelScope.launch {
        prefs.saveGenerationParams(params)
        _snackbar.tryEmit("Model parameters saved")
    }

    fun setToolEnabled(key: String, enabled: Boolean) = viewModelScope.launch {
        prefs.setToolEnabled(key, enabled)
    }

    fun saveMemoryConfig(config: MemoryConfig) = viewModelScope.launch {
        prefs.saveMemoryConfig(config)
    }

    fun setConfirmPolicy(policy: ConfirmationPolicy) = viewModelScope.launch {
        prefs.setConfirmPolicy(policy)
    }

    fun addAllowedFolder(path: String) = viewModelScope.launch {
        if (path.isBlank()) return@launch
        val next = (allowedFolders.value + path.trim()).distinct()
        prefs.setAllowedFolders(next)
    }

    fun removeAllowedFolder(path: String) = viewModelScope.launch {
        prefs.setAllowedFolders(allowedFolders.value - path)
    }

    // Hermes Memory
    fun saveHermesUser(text: String) = viewModelScope.launch { prefs.saveHermesUser(text); _snackbar.tryEmit("USER.md saved") }
    fun saveHermesMemory(text: String) = viewModelScope.launch { prefs.saveHermesMemory(text); _snackbar.tryEmit("MEMORY.md saved") }
    fun saveHermesSoul(text: String) = viewModelScope.launch { prefs.saveHermesSoul(text); _snackbar.tryEmit("SOUL.md saved") }
    fun setHermesAutoEvolve(enabled: Boolean) = viewModelScope.launch { prefs.setHermesAutoEvolve(enabled) }
    fun resetHermesMemory() = viewModelScope.launch { prefs.resetHermesMemory(); _snackbar.tryEmit("Hermes memory reset") }

    // Cron Tasks
    fun addCronTask(title: String, prompt: String, delayMinutes: Long, recurring: Boolean) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        val task = CronTask(
            id = "task_$now",
            title = title.trim().ifBlank { "Reminder" },
            prompt = prompt.trim().ifBlank { title.trim() },
            type = if (recurring) CronTaskType.RECURRING else CronTaskType.ONE_SHOT,
            nextRunAt = now + delayMinutes.coerceAtLeast(1L) * 60_000L,
            recurringSchedule = if (recurring) "Daily" else null,
            createdAt = now,
        )
        val updated = listOf(task) + _cronTasks.value
        _cronTasks.value = updated
        prefs.saveCronTasks(updated)
    }

    fun toggleCronTask(id: String) = viewModelScope.launch {
        val updated = _cronTasks.value.map { if (it.id == id) it.copy(isActive = !it.isActive) else it }
        _cronTasks.value = updated
        prefs.saveCronTasks(updated)
    }

    fun deleteCronTask(id: String) = viewModelScope.launch {
        val updated = _cronTasks.value.filterNot { it.id == id }
        _cronTasks.value = updated
        prefs.saveCronTasks(updated)
    }

    // Telegram
    fun getTelegramToken(): String = keyStore.readTelegramToken().orEmpty()

    fun saveAndVerifyTelegram(token: String, chatId: String, enabled: Boolean, alwaysOn: Boolean) = viewModelScope.launch {
        keyStore.writeTelegramToken(token)
        prefs.saveTelegramConfig(enabled, chatId.trim(), alwaysOn)
        if (!enabled) {
            _telegramStatus.value = TelegramBridgeStatus.DISABLED
            _telegramBotHandle.value = null
            _snackbar.tryEmit("Telegram Bridge disabled")
            return@launch
        }
        if (token.isBlank()) {
            _telegramStatus.value = TelegramBridgeStatus.ERROR
            _snackbar.tryEmit("Enter a valid BotFather token")
            return@launch
        }
        telegramBridge.verifyBotToken(token).onSuccess { handle ->
            _telegramBotHandle.value = handle
            _telegramStatus.value = TelegramBridgeStatus.POLLING
            _snackbar.tryEmit("Connected to Telegram bot $handle")
        }.onFailure { err ->
            _telegramStatus.value = TelegramBridgeStatus.ERROR
            _snackbar.tryEmit("Telegram error: ${err.message}")
        }
    }

    // Agent run inspection
    suspend fun loadAgentRun(runId: String): AgentRunEntity? = withContext(Dispatchers.IO) {
        repo.getAgentRun(runId)
    }

    // Export / Wipe
    fun exportChatsToClipboard() = viewModelScope.launch {
        val (count, json) = repo.exportAllChatsJson()
        copyToClipboard("PocketStrike Export", json)
        _snackbar.tryEmit("Exported $count conversations as JSON")
    }

    fun wipeAllChats() = viewModelScope.launch {
        repo.wipeAllChats()
        openConversation(null)
        _snackbar.tryEmit("All conversations wiped")
    }

    private fun parseStringArray(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
        id = id,
        role = MessageRole.fromValue(role),
        content = content,
        toolCalls = ToolCallInfo.listFromJson(toolCallsJson),
        toolCallId = toolCallId,
        toolName = toolName,
        attachments = AttachmentMeta.listFromJson(attachmentsJson),
        tokenCount = completionTokens,
        createdAt = createdAt,
    )
}
