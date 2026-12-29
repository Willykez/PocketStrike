package com.aistudio.pocketstrike.ui.screens.settings

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.pocketstrike.core.mcp.McpPresets
import com.aistudio.pocketstrike.ui.components.EmptyState
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.components.GlassPrimaryButton
import com.aistudio.pocketstrike.ui.components.StatusDot
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun McpSettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
) {
    val servers by vm.mcpServers.collectAsStateWithLifecycle()
    val tokens = glassTokens
    var showConnectDialog by remember { mutableStateOf(false) }
    var showMarketplace by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("MCP Servers", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showMarketplace = true }) {
                        Icon(Icons.Outlined.Storefront, contentDescription = "MCP Marketplace")
                    }
                    IconButton(onClick = { showConnectDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add custom MCP server")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassPrimaryButton(
                    text = "Marketplace (11)",
                    icon = Icons.Outlined.Storefront,
                    onClick = { showMarketplace = true },
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = { showConnectDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Custom")
                }
            }

            if (servers.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Storage,
                    title = "No MCP servers connected",
                    subtitle = "Browse the 11-preset marketplace or connect any Streamable HTTP / SSE MCP server.",
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(servers, key = { it.id }) { srv ->
                        val statusColor = when {
                            srv.lastStatus.startsWith("connected") -> AppPalette.Emerald
                            srv.lastStatus.startsWith("error") -> AppPalette.Error
                            srv.lastStatus == "connecting" -> AppPalette.Warning
                            else -> tokens.textSecondary
                        }
                        GlassCard(padding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusDot(statusColor, size = 9.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(srv.name, style = MaterialTheme.typography.titleSmall)
                                    Text(srv.url, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1)
                                    Text("${srv.transport} • ${srv.lastStatus}", style = MaterialTheme.typography.labelSmall, color = statusColor)
                                }
                                Switch(
                                    checked = srv.enabled,
                                    onCheckedChange = { vm.setMcpEnabled(srv.id, it) },
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { vm.probeMcpServer(srv) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Probe Tools")
                                }
                                IconButton(onClick = { vm.deleteMcpServer(srv.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete MCP server", tint = AppPalette.Error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConnectDialog) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("https://") }
        var transport by remember { mutableStateOf("streamableHttp") }
        AlertDialog(
            onDismissRequest = { showConnectDialog = false },
            title = { Text("Connect MCP Server") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Server Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Endpoint URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = transport == "streamableHttp",
                            onClick = { transport = "streamableHttp" },
                            label = { Text("HTTP") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                        FilterChip(
                            selected = transport == "sse",
                            onClick = { transport = "sse" },
                            label = { Text("SSE") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank() && url.isNotBlank()) {
                            vm.saveMcpServer(name = name, url = url, transport = transport)
                            showConnectDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Connect") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConnectDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Cancel") }
            },
        )
    }

    if (showMarketplace) {
        val filtered = remember(selectedCategory) {
            if (selectedCategory == "All") McpPresets.ALL
            else McpPresets.ALL.filter { it.category == selectedCategory }
        }
        ModalBottomSheet(onDismissRequest = { showMarketplace = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("MCP Marketplace", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    McpPresets.CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(filtered, key = { it.id }) { preset ->
                        GlassCard(padding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.name, style = MaterialTheme.typography.titleSmall)
                                    Text(preset.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                    Spacer(Modifier.height(2.dp))
                                    Text("${preset.category} • ${preset.toolCountHint}", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                                }
                                Spacer(Modifier.width(8.dp))
                                TextButton(
                                    onClick = {
                                        vm.saveMcpServer(name = preset.name, url = preset.url, transport = preset.transport)
                                        showMarketplace = false
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { Text("Add") }
                            }
                        }
                    }
                }
            }
        }
    }
}
