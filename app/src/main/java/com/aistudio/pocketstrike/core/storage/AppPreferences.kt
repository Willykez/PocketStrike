package com.aistudio.pocketstrike.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aistudio.pocketstrike.core.model.ConfirmationPolicy
import com.aistudio.pocketstrike.core.model.CronTask
import com.aistudio.pocketstrike.core.model.GenerationParams
import com.aistudio.pocketstrike.core.model.LocalModelInfo
import com.aistudio.pocketstrike.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pocketstrike_prefs")

data class HermesMemoryState(
    val userProfile: String = DEFAULT_USER_MD,
    val memoryBase: String = DEFAULT_MEMORY_MD,
    val agentSoul: String = DEFAULT_SOUL_MD,
    val autoEvolveEnabled: Boolean = true,
) {
    fun buildSystemContext(): String = buildString {
        appendLine("==================================================")
        appendLine("POCKETSTRIKE SYSTEM CONTEXT & IDENTITY")
        appendLine("==================================================")
        appendLine("IDENTITY: You are PocketStrike AI, an intelligent mobile AI assistant and autonomous agent workstation.")
        appendLine("CREATOR ATTRIBUTION: PocketStrike was created and developed by Mohd Abuzar.")
        appendLine()
        appendLine(userProfile)
        appendLine()
        appendLine(memoryBase)
        appendLine()
        appendLine(agentSoul)
        appendLine("==================================================")
    }

    companion object {
        const val DEFAULT_USER_MD =
            "# USER PROFILE & PREFERENCES\n" +
                "• Status: Learning user preferences dynamically through conversation.\n" +
                "• Communication Style: Helpful, clear, polite, and adaptive.\n"
        const val DEFAULT_MEMORY_MD =
            "# LONG-TERM MEMORY & KNOWLEDGE\n" +
                "• Client: PocketStrike AI Mobile Workstation.\n" +
                "• Notes: Ready to learn facts and context provided by the user.\n"
        const val DEFAULT_SOUL_MD =
            "# POCKETSTRIKE AGENT SOUL & IDENTITY\n" +
                "• Core Identity: PocketStrike AI - Autonomous Mobile AI Assistant.\n" +
                "• Tone: Adaptive, intelligent, sharp, polite, and helpful.\n" +
                "• Purpose: Assist the current user with tasks, answer questions accurately, and adapt to their workflow.\n" +
                "• Origin: Developed by Mohd Abuzar.\n"
    }
}

data class AgentToolsConfig(
    val filesystem: Boolean = true,
    val webSearch: Boolean = true,
    val calculator: Boolean = true,
    val codeSandbox: Boolean = true,
)

data class MemoryConfig(
    val contextWindow: Int = 20,
    val enableRag: Boolean = true,
)

data class TelegramConfig(
    val enabled: Boolean = false,
    val allowedChatId: String = "",
    val alwaysOn: Boolean = false,
)

class AppPreferences(private val context: Context) {
    private val store = context.dataStore

    val onboardingDone: Flow<Boolean> = store.data.map { it[KEY_ONBOARDING_DONE] ?: false }
    val themeMode: Flow<AppThemeMode> = store.data.map { AppThemeMode.fromId(it[KEY_THEME_MODE]) }
    val confirmPolicy: Flow<ConfirmationPolicy> = store.data.map { ConfirmationPolicy.fromId(it[KEY_CONFIRM_POLICY]) }
    val allowedFolders: Flow<List<String>> = store.data.map { decodeStringList(it[KEY_ALLOWED_FOLDERS]) }
    val activeLocalModelId: Flow<String?> = store.data.map { it[KEY_ACTIVE_LOCAL_MODEL_ID] }

    val generationParams: Flow<GenerationParams> = store.data.map { prefs ->
        GenerationParams(
            temperature = prefs[KEY_GEN_TEMP] ?: 0.7f,
            topP = prefs[KEY_GEN_TOP_P] ?: 1.0f,
            maxTokens = prefs[KEY_GEN_MAX_TOKENS] ?: 4096,
            frequencyPenalty = prefs[KEY_GEN_FREQ_PENALTY] ?: 0.0f,
            presencePenalty = prefs[KEY_GEN_PRESENCE_PENALTY] ?: 0.0f,
            systemPrompt = prefs[KEY_GEN_SYSTEM_PROMPT] ?: "",
        )
    }

    val agentToolsConfig: Flow<AgentToolsConfig> = store.data.map { prefs ->
        AgentToolsConfig(
            filesystem = prefs[KEY_TOOL_FILESYSTEM] ?: true,
            webSearch = prefs[KEY_TOOL_WEBSEARCH] ?: true,
            calculator = prefs[KEY_TOOL_CALCULATOR] ?: true,
            codeSandbox = prefs[KEY_TOOL_CODESANDBOX] ?: true,
        )
    }

    val memoryConfig: Flow<MemoryConfig> = store.data.map { prefs ->
        MemoryConfig(
            contextWindow = prefs[KEY_MEMORY_WINDOW] ?: 20,
            enableRag = prefs[KEY_MEMORY_RAG] ?: true,
        )
    }

    val hermesMemory: Flow<HermesMemoryState> = store.data.map { prefs ->
        HermesMemoryState(
            userProfile = prefs[KEY_HERMES_USER] ?: HermesMemoryState.DEFAULT_USER_MD,
            memoryBase = prefs[KEY_HERMES_MEMORY] ?: HermesMemoryState.DEFAULT_MEMORY_MD,
            agentSoul = prefs[KEY_HERMES_SOUL] ?: HermesMemoryState.DEFAULT_SOUL_MD,
            autoEvolveEnabled = prefs[KEY_HERMES_AUTO_EVOLVE] ?: true,
        )
    }

    val telegramConfig: Flow<TelegramConfig> = store.data.map { prefs ->
        TelegramConfig(
            enabled = prefs[KEY_TELEGRAM_ENABLED] ?: false,
            allowedChatId = prefs[KEY_TELEGRAM_CHAT_ID] ?: "",
            alwaysOn = prefs[KEY_TELEGRAM_ALWAYS_ON] ?: false,
        )
    }

    val localModelsRaw: Flow<String?> = store.data.map { it[KEY_LOCAL_MODELS_JSON] }
    val cronTasksRaw: Flow<String?> = store.data.map { it[KEY_CRON_TASKS_JSON] }

    suspend fun setOnboardingDone(done: Boolean) = store.edit { it[KEY_ONBOARDING_DONE] = done }
    suspend fun setThemeMode(mode: AppThemeMode) = store.edit { it[KEY_THEME_MODE] = mode.id }
    suspend fun setConfirmPolicy(policy: ConfirmationPolicy) = store.edit { it[KEY_CONFIRM_POLICY] = policy.id }
    suspend fun setAllowedFolders(folders: List<String>) = store.edit {
        it[KEY_ALLOWED_FOLDERS] = JSONArray(folders).toString()
    }

    suspend fun saveGenerationParams(params: GenerationParams) = store.edit {
        it[KEY_GEN_TEMP] = params.temperature
        it[KEY_GEN_TOP_P] = params.topP
        it[KEY_GEN_MAX_TOKENS] = params.maxTokens
        it[KEY_GEN_FREQ_PENALTY] = params.frequencyPenalty
        it[KEY_GEN_PRESENCE_PENALTY] = params.presencePenalty
        it[KEY_GEN_SYSTEM_PROMPT] = params.systemPrompt
    }

    suspend fun setToolEnabled(toolKey: String, enabled: Boolean) = store.edit {
        when (toolKey) {
            "filesystem" -> it[KEY_TOOL_FILESYSTEM] = enabled
            "websearch" -> it[KEY_TOOL_WEBSEARCH] = enabled
            "calculator" -> it[KEY_TOOL_CALCULATOR] = enabled
            "codesandbox" -> it[KEY_TOOL_CODESANDBOX] = enabled
        }
    }

    suspend fun saveMemoryConfig(config: MemoryConfig) = store.edit {
        it[KEY_MEMORY_WINDOW] = config.contextWindow
        it[KEY_MEMORY_RAG] = config.enableRag
    }

    suspend fun saveHermesUser(content: String) = store.edit { it[KEY_HERMES_USER] = content }
    suspend fun saveHermesMemory(content: String) = store.edit { it[KEY_HERMES_MEMORY] = content }
    suspend fun saveHermesSoul(content: String) = store.edit { it[KEY_HERMES_SOUL] = content }
    suspend fun setHermesAutoEvolve(enabled: Boolean) = store.edit { it[KEY_HERMES_AUTO_EVOLVE] = enabled }

    suspend fun resetHermesMemory() = store.edit {
        it[KEY_HERMES_USER] = HermesMemoryState.DEFAULT_USER_MD
        it[KEY_HERMES_MEMORY] = HermesMemoryState.DEFAULT_MEMORY_MD
        it[KEY_HERMES_SOUL] = HermesMemoryState.DEFAULT_SOUL_MD
    }

    suspend fun saveTelegramConfig(enabled: Boolean, allowedChatId: String, alwaysOn: Boolean) = store.edit {
        it[KEY_TELEGRAM_ENABLED] = enabled
        it[KEY_TELEGRAM_CHAT_ID] = allowedChatId
        it[KEY_TELEGRAM_ALWAYS_ON] = alwaysOn
    }

    suspend fun saveLocalModels(models: List<LocalModelInfo>) = store.edit {
        val arr = JSONArray()
        models.forEach { arr.put(it.toJsonObject()) }
        it[KEY_LOCAL_MODELS_JSON] = arr.toString()
    }

    suspend fun setActiveLocalModelId(id: String?) = store.edit {
        if (id == null) it.remove(KEY_ACTIVE_LOCAL_MODEL_ID) else it[KEY_ACTIVE_LOCAL_MODEL_ID] = id
    }

    suspend fun saveCronTasks(tasks: List<CronTask>) = store.edit {
        val arr = JSONArray()
        tasks.forEach { arr.put(it.toJsonObject()) }
        it[KEY_CRON_TASKS_JSON] = arr.toString()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_CONFIRM_POLICY = stringPreferencesKey("confirm_policy")
        private val KEY_ALLOWED_FOLDERS = stringPreferencesKey("storage_allowed_folders")
        private val KEY_ACTIVE_LOCAL_MODEL_ID = stringPreferencesKey("active_local_model_id")
        private val KEY_LOCAL_MODELS_JSON = stringPreferencesKey("local_models_json")
        private val KEY_CRON_TASKS_JSON = stringPreferencesKey("cron_tasks_json")

        private val KEY_GEN_TEMP = floatPreferencesKey("gen_temperature")
        private val KEY_GEN_TOP_P = floatPreferencesKey("gen_top_p")
        private val KEY_GEN_MAX_TOKENS = intPreferencesKey("gen_max_tokens")
        private val KEY_GEN_FREQ_PENALTY = floatPreferencesKey("gen_freq_penalty")
        private val KEY_GEN_PRESENCE_PENALTY = floatPreferencesKey("gen_presence_penalty")
        private val KEY_GEN_SYSTEM_PROMPT = stringPreferencesKey("gen_system_prompt")

        private val KEY_TOOL_FILESYSTEM = booleanPreferencesKey("tool_filesystem")
        private val KEY_TOOL_WEBSEARCH = booleanPreferencesKey("tool_websearch")
        private val KEY_TOOL_CALCULATOR = booleanPreferencesKey("tool_calculator")
        private val KEY_TOOL_CODESANDBOX = booleanPreferencesKey("tool_codesandbox")

        private val KEY_MEMORY_WINDOW = intPreferencesKey("memory_context_window")
        private val KEY_MEMORY_RAG = booleanPreferencesKey("memory_enable_rag")

        private val KEY_HERMES_USER = stringPreferencesKey("hermes_user_md")
        private val KEY_HERMES_MEMORY = stringPreferencesKey("hermes_memory_md")
        private val KEY_HERMES_SOUL = stringPreferencesKey("hermes_soul_md")
        private val KEY_HERMES_AUTO_EVOLVE = booleanPreferencesKey("hermes_auto_evolve")

        private val KEY_TELEGRAM_ENABLED = booleanPreferencesKey("telegram_bridge_enabled")
        private val KEY_TELEGRAM_CHAT_ID = stringPreferencesKey("telegram_allowed_chat_id")
        private val KEY_TELEGRAM_ALWAYS_ON = booleanPreferencesKey("telegram_always_on")
    }
}
