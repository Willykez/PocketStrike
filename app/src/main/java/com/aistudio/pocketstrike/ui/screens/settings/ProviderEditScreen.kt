package com.aistudio.pocketstrike.ui.screens.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.pocketstrike.core.model.ProviderType
import com.aistudio.pocketstrike.ui.components.GlassPrimaryButton
import com.aistudio.pocketstrike.ui.components.SectionHeader
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderEditScreen(
    providerId: String?,
    vm: MainViewModel,
    onBack: () -> Unit,
) {
    val configs by vm.providerConfigs.collectAsStateWithLifecycle()
    val existing = remember(providerId, configs) { configs.firstOrNull { it.id == providerId } }

    var type by remember { mutableStateOf(existing?.let { ProviderType.fromId(it.type) } ?: ProviderType.OPENAI) }
    var name by remember { mutableStateOf(existing?.name ?: type.displayName) }
    var baseUrl by remember { mutableStateOf(existing?.baseUrl ?: type.defaultBaseUrl) }
    var model by remember { mutableStateOf(existing?.defaultModel ?: type.suggestedModels.firstOrNull().orEmpty()) }
    var apiKey by remember { mutableStateOf("") }
    var makeDefault by remember { mutableStateOf(existing?.isDefault ?: configs.isEmpty()) }
    var showKey by remember { mutableStateOf(false) }
    var fetchedModels by remember { mutableStateOf<List<String>>(type.suggestedModels) }
    var loadingModels by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    LaunchedEffect(existing?.id) {
        if (existing != null) {
            type = ProviderType.fromId(existing.type)
            name = existing.name
            baseUrl = existing.baseUrl
            model = existing.defaultModel
            apiKey = vm.getProviderKey(existing.id)
            makeDefault = existing.isDefault
            fetchedModels = type.suggestedModels
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text(if (existing == null) "Add Provider" else "Edit Provider", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader("Provider Type")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProviderType.entries.forEach { pt ->
                    FilterChip(
                        selected = type == pt,
                        onClick = {
                            type = pt
                            if (existing == null) {
                                name = pt.displayName
                                baseUrl = pt.defaultBaseUrl
                                model = pt.suggestedModels.firstOrNull().orEmpty()
                            }
                            fetchedModels = pt.suggestedModels
                        },
                        label = { Text(pt.displayName) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                placeholder = { Text(type.defaultBaseUrl) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text(if (type.keyOptional) "API Key (Optional)" else "API Key") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = "Toggle key visibility",
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("provider_api_key_input"),
            )
            Text(
                "Stored encrypted on-device using Android Keystore AES-256-GCM.",
                style = MaterialTheme.typography.bodySmall,
                color = glassTokens.textSecondary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Default Model ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            loadingModels = true
                            val list = vm.fetchProviderModels(type, baseUrl, apiKey)
                            fetchedModels = list.ifEmpty { type.suggestedModels }
                            if (model.isBlank() && fetchedModels.isNotEmpty()) model = fetchedModels.first()
                            loadingModels = false
                            vm.emitMessage("Loaded ${fetchedModels.size} models")
                        }
                    },
                    enabled = !loadingModels,
                    modifier = Modifier.heightIn(min = 56.dp),
                ) {
                    if (loadingModels) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Outlined.Refresh, contentDescription = "Fetch models", modifier = Modifier.size(18.dp))
                }
            }

            if (fetchedModels.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    fetchedModels.take(12).forEach { m ->
                        FilterChip(
                            selected = model == m,
                            onClick = { model = m },
                            label = { Text(m) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Set as default provider", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = makeDefault, onCheckedChange = { makeDefault = it })
            }

            Spacer(Modifier.height(8.dp))
            GlassPrimaryButton(
                text = "Save Provider",
                icon = Icons.Outlined.Save,
                onClick = {
                    vm.saveProvider(existing?.id, type, name, baseUrl, model, apiKey, makeDefault)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_provider_button",
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
