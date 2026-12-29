package com.aistudio.pocketstrike.ui.screens.settings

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.pocketstrike.core.model.LocalModelType
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalModelsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
) {
    val models by vm.localModels.collectAsStateWithLifecycle()
    val activeId by vm.activeLocalModelId.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val tokens = glassTokens

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importLocalModel(uri)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Local & Offline Models", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { importer.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Outlined.FileOpen, contentDescription = "Import GGUF file")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(padding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Memory, contentDescription = null, tint = AppPalette.Warning, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Download curated HuggingFace GGUF weights or import your own files. Note: executing GGUF chat models requires bundling a native llama.cpp NDK library; SD-Turbo image studio works immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                        )
                    }
                }
            }

            items(models, key = { it.id }) { model ->
                val isDownloaded = vm.isModelDownloaded(model)
                val dlState = downloads[model.id]
                val isActive = model.id == activeId
                var ctxSlider by remember(model.id, model.contextSize) { mutableFloatStateOf(model.contextSize.toFloat()) }
                var threadsSlider by remember(model.id, model.threads) { mutableFloatStateOf(model.threads.toFloat()) }

                GlassCard(padding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isActive,
                            onClick = { vm.selectActiveLocalModel(model.id) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(model.name, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                val badgeColor = when (model.type) {
                                    LocalModelType.UNCENSORED_GGUF -> AppPalette.PurpleAccent
                                    LocalModelType.IMAGE_MODEL -> AppPalette.TealAccent
                                    LocalModelType.CHAT_GGUF -> AppPalette.Emerald
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeColor.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        model.type.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    "${model.formattedSize} • ${model.formattedRamUsage}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary,
                                )
                            }
                        }
                    }

                    if (!model.description.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(model.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }

                    if (dlState != null) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { dlState.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(dlState.statusText, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            OutlinedButton(
                                onClick = { vm.cancelLocalDownload(model.id) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cancel")
                            }
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (model.type != LocalModelType.IMAGE_MODEL && !isDownloaded && !model.downloadUrl.isNullOrBlank()) {
                                Button(
                                    onClick = { vm.downloadLocalModel(model) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Download")
                                }
                            } else if (isDownloaded || model.type == LocalModelType.IMAGE_MODEL) {
                                OutlinedButton(
                                    onClick = { vm.toggleLoadLocalModel(model) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(if (model.isLoadedInRam) "Unload" else "Mark Active")
                                }
                            }
                        }
                    }

                    if (isActive && model.type != LocalModelType.IMAGE_MODEL) {
                        Spacer(Modifier.height(10.dp))
                        Text("Context: ${ctxSlider.toInt()} tokens", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        Slider(
                            value = ctxSlider,
                            onValueChange = { ctxSlider = it },
                            valueRange = 512f..8192f,
                            steps = 6,
                            onValueChangeFinished = {
                                vm.updateLocalModelConfig(model.id, ctxSlider.toInt(), threadsSlider.toInt(), model.gpuLayers)
                            },
                        )
                        Text("CPU Threads: ${threadsSlider.toInt()}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        Slider(
                            value = threadsSlider,
                            onValueChange = { threadsSlider = it },
                            valueRange = 1f..8f,
                            steps = 6,
                            onValueChangeFinished = {
                                vm.updateLocalModelConfig(model.id, ctxSlider.toInt(), threadsSlider.toInt(), model.gpuLayers)
                            },
                        )
                    }
                }
            }
        }
    }
}
