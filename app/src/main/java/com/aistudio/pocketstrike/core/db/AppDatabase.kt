package com.aistudio.pocketstrike.core.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        PersonaEntity::class,
        McpServerEntity::class,
        ProviderConfigEntity::class,
        AgentRunEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun conversationsDao(): ConversationsDao
    abstract fun messagesDao(): MessagesDao
    abstract fun personasDao(): PersonasDao
    abstract fun mcpServersDao(): McpServersDao
    abstract fun providerConfigsDao(): ProviderConfigsDao
    abstract fun agentRunsDao(): AgentRunsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val DEFAULT_PERSONAS = listOf(
            PersonaEntity(
                id = "persona_general",
                name = "General Assistant",
                systemPrompt = "You are PocketStrike, a precise, friendly AI assistant. Answer concisely and use markdown when it helps.",
                icon = "sparkle",
                isBuiltIn = true,
            ),
            PersonaEntity(
                id = "persona_coding",
                name = "Coding Agent",
                systemPrompt = "You are PocketStrike, an expert software engineer. Write correct, idiomatic code with brief explanations. Prefer complete, runnable snippets.",
                icon = "code",
                isBuiltIn = true,
            ),
            PersonaEntity(
                id = "persona_research",
                name = "Research Agent",
                systemPrompt = "You are PocketStrike, a thorough research assistant. Cite reasoning steps, compare options, and flag uncertainty.",
                icon = "magnifyingGlass",
                isBuiltIn = true,
            ),
        )

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "pocketstrike.db",
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            INSTANCE?.personasDao()?.insertAllIgnore(DEFAULT_PERSONAS)
                        }
                    }
                })
                .build()
        }
    }
}
