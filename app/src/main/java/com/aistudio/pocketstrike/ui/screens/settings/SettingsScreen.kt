package com.aistudio.pocketstrike.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.components.SectionHeader
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.AppThemeMode
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val providers by vm.providerConfigs.collectAsStateWithLifecycle()
    val mcpServers by vm.mcpServers.collectAsStateWithLifecycle()
    val cronTasks by vm.cronTasks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tokens = glassTokens

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionHeader("AI & Engine")
            SettingsRow(
                icon = Icons.Outlined.Hub,
                title = "Providers & API Keys",
                subtitle = "${providers.size} configured • Keystore AES-256-GCM",
                onClick = { onNavigate("settings/providers") },
                testTag = "settings_providers_row",
            )
            SettingsRow(
                icon = Icons.Outlined.Memory,
                title = "Local & Offline Models",
                subtitle = "GGUF catalog, downloader & SD-Turbo studio",
                onClick = { onNavigate("settings/local_models") },
                testTag = "settings_local_models_row",
            )
            SettingsRow(
                icon = Icons.Outlined.Tune,
                title = "Model & Parameters",
                subtitle = "Temperature, top-p, max tokens & system prompt",
                onClick = { onNavigate("settings/models") },
            )
            SettingsRow(
                icon = Icons.Outlined.AutoAwesome,
                title = "Hermes Self-Evolving Memory",
                subtitle = "Edit USER.md, MEMORY.md, and SOUL.md",
                onClick = { onNavigate("settings/hermes") },
            )

            SectionHeader("Integrations & Storage")
            SettingsRow(
                icon = Icons.Outlined.Storage,
                title = "MCP Servers & Marketplace",
                subtitle = "${mcpServers.count { it.enabled }} active • 11 marketplace presets",
                onClick = { onNavigate("settings/mcp") },
            )
            SettingsRow(
                icon = Icons.Outlined.Build,
                title = "Agent Tools",
                subtitle = "Toggle filesystem, web search, calculator & sandbox",
                onClick = { onNavigate("settings/tools") },
            )
            SettingsRow(
                icon = Icons.Outlined.FolderOpen,
                title = "Storage & Safety Policy",
                subtitle = "Tool confirmation rules & allowed directories",
                onClick = { onNavigate("settings/storage") },
            )
            SettingsRow(
                icon = Icons.Outlined.Psychology,
                title = "Memory & Context Window",
                subtitle = "History length & RAG injection",
                onClick = { onNavigate("settings/memory") },
            )
            SettingsRow(
                icon = Icons.Outlined.Schedule,
                title = "Scheduled Tasks & Cron",
                subtitle = "${cronTasks.count { it.isActive }} active reminders",
                onClick = { onNavigate("settings/tasks") },
            )
            SettingsRow(
                icon = Icons.Outlined.Send,
                title = "Telegram Bridge",
                subtitle = "Remote Bot API configuration & verification",
                onClick = { onNavigate("settings/telegram") },
            )

            SectionHeader("Appearance")
            GlassCard(padding = PaddingValues(12.dp)) {
                Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = themeMode == mode
                        Surface(
                            shape = RoundedCornerShape(tokens.radiusSm),
                            color = if (selected) tokens.accent else tokens.glassColor,
                            border = BorderStroke(1.dp, if (selected) tokens.accent else tokens.glassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(tokens.radiusSm))
                                .clickable { vm.setThemeMode(mode) }
                                .testTag("theme_${mode.id}_button"),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) tokens.onAccent else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            SectionHeader("Community & System")
            SettingsRow(
                icon = Icons.Outlined.Code,
                title = "Developer GitHub",
                subtitle = "github.com/AbuZar-Ansarii",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/AbuZar-Ansarii")))
                    }
                },
            )
            SettingsRow(
                icon = Icons.Outlined.PlayCircleOutline,
                iconTint = AppPalette.YouTubeRed,
                title = "YouTube Channel",
                subtitle = "@thevoidkernel",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/@thevoidkernel")))
                    }
                },
            )
            SettingsRow(
                icon = Icons.Outlined.Info,
                title = "About & Export Data",
                subtitle = "Credits, JSON export & wipe chats",
                onClick = { onNavigate("settings/about") },
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    iconTint: Color? = null,
    testTag: String? = null,
) {
    val tokens = glassTokens
    GlassCard(
        padding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = iconTint ?: tokens.accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = tokens.textSecondary,
            )
        }
    }
}
