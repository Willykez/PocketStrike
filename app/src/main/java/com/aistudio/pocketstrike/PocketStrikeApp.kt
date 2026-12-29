package com.aistudio.pocketstrike

import android.app.Application
import com.aistudio.pocketstrike.core.db.AppDatabase
import com.aistudio.pocketstrike.core.db.PocketStrikeRepository
import com.aistudio.pocketstrike.core.local.LocalModelManager
import com.aistudio.pocketstrike.core.mcp.McpClientManager
import com.aistudio.pocketstrike.core.storage.AppPreferences
import com.aistudio.pocketstrike.core.storage.SecureKeyStore
import com.aistudio.pocketstrike.core.telegram.TelegramBridge

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val repository: PocketStrikeRepository by lazy { PocketStrikeRepository(database) }
    val preferences: AppPreferences by lazy { AppPreferences(application) }
    val secureKeyStore: SecureKeyStore by lazy { SecureKeyStore(application) }
    val localModelManager: LocalModelManager by lazy { LocalModelManager(application) }
    val mcpClientManager: McpClientManager by lazy { McpClientManager() }
    val telegramBridge: TelegramBridge by lazy { TelegramBridge() }
}

class PocketStrikeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
