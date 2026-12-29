package com.aistudio.pocketstrike.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.pocketstrike.core.model.ConfirmationPolicy
import com.aistudio.pocketstrike.core.model.GenerationParams
import com.aistudio.pocketstrike.core.storage.MemoryConfig
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.components.GlassPrimaryButton
import com.aistudio.pocketstrike.ui.components.SectionHeader
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelParamsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val saved by vm.generationParams.collectAsStateWithLifecycle()
    var temp by remember { mutableFloatStateOf(saved.temperature) }
    var topP by remember { mutableFloatStateOf(saved.topP) }
    var maxTokens by remember { mutableFloatStateOf(saved.maxTokens.toFloat()) }
    var freqPenalty by remember { mutableFloatStateOf(saved.frequencyPenalty) }
    var presPenalty by remember { mutableFloatStateOf(saved.presencePenalty) }
    var sysPrompt by remember { mutableStateOf(saved.systemPrompt) }

    LaunchedEffect(saved) {
        temp = saved.temperature
        topP = saved.topP
        maxTokens = saved.maxTokens.toFloat()
        freqPenalty = saved.frequencyPenalty
        presPenalty = saved.presencePenalty
        sysPrompt = saved.systemPrompt
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Model & Parameters", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ParamSlider("Temperature", "%.2f".format(temp), temp, 0f..2f) { temp = it }
            ParamSlider("Top-P", "%.2f".format(topP), topP, 0.1f..1f) { topP = it }
            ParamSlider("Max Tokens", maxTokens.toInt().toString(), maxTokens, 256f..16384f) { maxTokens = it }
            ParamSlider("Frequency Penalty", "%.2f".format(freqPenalty), freqPenalty, 0f..2f) { freqPenalty = it }
            ParamSlider("Presence Penalty", "%.2f".format(presPenalty), presPenalty, 0f..2f) { presPenalty = it }

            OutlinedTextField(
                value = sysPrompt,
                onValueChange = { sysPrompt = it },
                label = { Text("Global System Prompt") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
            )

            GlassPrimaryButton(
                text = "Save Parameters",
                icon = Icons.Outlined.Save,
                onClick = {
                    vm.saveGenerationParams(
                        GenerationParams(
                            temperature = temp,
                            topP = topP,
                            maxTokens = maxTokens.toInt(),
                            frequencyPenalty = freqPenalty,
                            presencePenalty = presPenalty,
                            systemPrompt = sysPrompt,
                        ),
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ParamSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    GlassCard(padding = PaddingValues(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(valueText, style = MaterialTheme.typography.titleSmall, color = glassTokens.accent)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentToolsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val cfg by vm.agentToolsConfig.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Agent Tools", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ToolToggleCard("Filesystem Access", "Allow sandboxed list, read, write, and delete inside allowed roots.", cfg.filesystem) {
                vm.setToolEnabled("filesystem", it)
            }
            ToolToggleCard("Web Search", "Live DuckDuckGo instant answers lookup.", cfg.webSearch) {
                vm.setToolEnabled("websearch", it)
            }
            ToolToggleCard("Calculator", "Evaluate arithmetic expressions locally.", cfg.calculator) {
                vm.setToolEnabled("calculator", it)
            }
            ToolToggleCard("Code Sandbox", "JSON & snippet syntax checker.", cfg.codeSandbox) {
                vm.setToolEnabled("codesandbox", it)
            }
        }
    }
}

@Composable
private fun ToolToggleCard(title: String, subtitle: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    GlassCard(padding = PaddingValues(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = glassTokens.textSecondary)
            }
            Switch(checked = checked, onCheckedChange = onToggle)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageSettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val policy by vm.confirmPolicy.collectAsStateWithLifecycle()
    val folders by vm.allowedFolders.collectAsStateWithLifecycle()
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) vm.addAllowedFolder(uri.toString())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Storage & Safety Policy", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionHeader("Tool Confirmation Policy")
            ConfirmationPolicy.entries.forEach { option ->
                GlassCard(
                    padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { vm.setConfirmPolicy(option) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = policy == option, onClick = { vm.setConfirmPolicy(option) })
                        Text(option.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            SectionHeader("Allowed Root Folders")
            if (folders.isEmpty()) {
                Text(
                    "Defaults to PocketStrike app-private files directory.",
                    style = MaterialTheme.typography.bodySmall,
                    color = glassTokens.textSecondary,
                )
            } else {
                folders.forEach { path ->
                    GlassCard(padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(path, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { vm.removeAllowedFolder(path) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove folder", tint = AppPalette.Error)
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { folderPicker.launch(null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("  Add Folder")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemorySettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val cfg by vm.memoryConfig.collectAsStateWithLifecycle()
    var window by remember(cfg.contextWindow) { mutableFloatStateOf(cfg.contextWindow.toFloat()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Memory & Context", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard(padding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Context Window", style = MaterialTheme.typography.titleSmall)
                    Text("${window.toInt()} messages", style = MaterialTheme.typography.titleSmall, color = glassTokens.accent)
                }
                Slider(
                    value = window,
                    onValueChange = { window = it },
                    valueRange = 4f..60f,
                    onValueChangeFinished = {
                        vm.saveMemoryConfig(MemoryConfig(window.toInt(), cfg.enableRag))
                    },
                )
            }
            ToolToggleCard(
                title = "Inject Hermes Long-Term Memory",
                subtitle = "Attach USER.md, MEMORY.md, and SOUL.md context to prompts.",
                checked = cfg.enableRag,
            ) {
                vm.saveMemoryConfig(MemoryConfig(cfg.contextWindow, it))
            }
        }
    }
}
