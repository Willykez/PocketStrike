package com.aistudio.pocketstrike.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.pocketstrike.core.model.ProviderType
import com.aistudio.pocketstrike.ui.components.EmptyState
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersSettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onAddProvider: () -> Unit,
    onEditProvider: (String) -> Unit,
) {
    val configs by vm.providerConfigs.collectAsStateWithLifecycle()
    val tokens = glassTokens

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Providers & API Keys", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddProvider,
                containerColor = tokens.accent,
                contentColor = tokens.onAccent,
                modifier = Modifier.testTag("add_provider_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add provider")
            }
        },
    ) { padding ->
        if (configs.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Hub,
                title = "Using offline Demo mock",
                subtitle = "Add OpenAI, Anthropic, Google Gemini, Groq, OpenRouter, Ollama, NVIDIA NIM, or any custom endpoint.",
                actionLabel = "Add Provider",
                onAction = onAddProvider,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(configs, key = { it.id }) { cfg ->
                    val type = ProviderType.fromId(cfg.type)
                    GlassCard(
                        padding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        onClick = { onEditProvider(cfg.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = cfg.isDefault,
                                onClick = { vm.setDefaultProvider(cfg.id) },
                            )
                            Spacer(Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cfg.name, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${type.displayName} • ${cfg.defaultModel.ifBlank { "no model" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                )
                                Text(
                                    if (cfg.hasKey) "Key encrypted in Android Keystore" else if (type.keyOptional) "No key required" else "Missing API key",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (cfg.hasKey || type.keyOptional) AppPalette.Emerald else AppPalette.Warning,
                                )
                            }
                            IconButton(onClick = { onEditProvider(cfg.id) }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit provider")
                            }
                            IconButton(onClick = { vm.deleteProvider(cfg.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete provider", tint = AppPalette.Error)
                            }
                        }
                    }
                }
            }
        }
    }
}
