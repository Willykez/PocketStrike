package com.aistudio.pocketstrike.ui.navigation

object AppRoutes {
    const val ONBOARDING = "onboarding"
    const val CHAT = "chat"
    const val GALLERY = "gallery"
    const val AGENT_RUN = "agent_run/{runId}"
    const val SETTINGS = "settings"
    const val SETTINGS_PROVIDERS = "settings/providers"
    const val SETTINGS_PROVIDER_EDIT = "settings/provider_edit?id={id}"
    const val SETTINGS_LOCAL_MODELS = "settings/local_models"
    const val SETTINGS_MODELS = "settings/models"
    const val SETTINGS_MCP = "settings/mcp"
    const val SETTINGS_TOOLS = "settings/tools"
    const val SETTINGS_STORAGE = "settings/storage"
    const val SETTINGS_MEMORY = "settings/memory"
    const val SETTINGS_HERMES = "settings/hermes"
    const val SETTINGS_TASKS = "settings/tasks"
    const val SETTINGS_TELEGRAM = "settings/telegram"
    const val SETTINGS_ABOUT = "settings/about"

    fun agentRun(runId: String) = "agent_run/$runId"
    fun providerEdit(id: String? = null) = if (id.isNullOrBlank()) "settings/provider_edit" else "settings/provider_edit?id=$id"
}
