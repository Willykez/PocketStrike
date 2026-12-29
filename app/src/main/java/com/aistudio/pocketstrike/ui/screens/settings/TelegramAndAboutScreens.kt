package com.aistudio.pocketstrike.ui.screens.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.pocketstrike.core.telegram.TelegramBridgeStatus
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.components.GlassPrimaryButton
import com.aistudio.pocketstrike.ui.components.PocketStrikeLogo
import com.aistudio.pocketstrike.ui.components.StatusDot
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelegramSettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val cfg by vm.telegramConfig.collectAsStateWithLifecycle()
    val status by vm.telegramStatus.collectAsStateWithLifecycle()
    val botHandle by vm.telegramBotHandle.collectAsStateWithLifecycle()

    var token by remember { mutableStateOf("") }
    var chatId by remember { mutableStateOf(cfg.allowedChatId) }
    var enabled by remember { mutableStateOf(cfg.enabled) }
    var alwaysOn by remember { mutableStateOf(cfg.alwaysOn) }

    LaunchedEffect(Unit) {
        token = vm.getTelegramToken()
    }
    LaunchedEffect(cfg) {
        chatId = cfg.allowedChatId
        enabled = cfg.enabled
        alwaysOn = cfg.alwaysOn
    }

    val statusColor = when (status) {
        TelegramBridgeStatus.POLLING -> AppPalette.Emerald
        TelegramBridgeStatus.ERROR -> AppPalette.Error
        TelegramBridgeStatus.DISABLED -> glassTokens.textSecondary
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Telegram Bridge", style = MaterialTheme.typography.titleLarge) },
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
            GlassCard(padding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(statusColor, size = 10.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Status: ${status.name}${if (botHandle != null) " ($botHandle)" else ""}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Bot token is stored encrypted in Android Keystore. Note: always-on background polling foreground service is not yet bundled in this build.",
                    style = MaterialTheme.typography.bodySmall,
                    color = glassTokens.textSecondary,
                )
            }

            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("BotFather Token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = chatId,
                onValueChange = { chatId = it },
                label = { Text("Allowed Chat ID (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Bridge", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Always-on preference", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = alwaysOn, onCheckedChange = { alwaysOn = it })
            }

            GlassPrimaryButton(
                text = "Save & Verify Bot",
                icon = Icons.Outlined.Send,
                onClick = { vm.saveAndVerifyTelegram(token, chatId, enabled, alwaysOn) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutExportScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var showWipeDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("About & Data", style = MaterialTheme.typography.titleLarge) },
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            PocketStrikeLogo(size = 72.dp)
            Text("PocketStrike", style = MaterialTheme.typography.headlineSmall)
            Text("Built by Mohd Abuzar", style = MaterialTheme.typography.bodyMedium, color = glassTokens.textSecondary)
            Text("v1.0.0 • Native Android (Kotlin + Jetpack Compose)", style = MaterialTheme.typography.labelSmall, color = glassTokens.textSecondary)

            Spacer(Modifier.height(8.dp))
            GlassCard(padding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "PocketStrike is an executive multi-provider and offline AI agent workstation featuring Room SQLite persistence, Keystore AES-256-GCM key storage, MCP marketplace, Hermes self-evolving memory, and FLUX image synthesis.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassTokens.textSecondary,
                )
            }

            SettingsRow(
                icon = Icons.Outlined.Code,
                title = "GitHub",
                subtitle = "github.com/AbuZar-Ansarii",
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/AbuZar-Ansarii"))) }
                },
            )
            SettingsRow(
                icon = Icons.Outlined.PlayCircleOutline,
                iconTint = AppPalette.YouTubeRed,
                title = "YouTube",
                subtitle = "@thevoidkernel",
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/@thevoidkernel"))) }
                },
            )

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { vm.exportChatsToClipboard() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null)
                Text("  Export All Chats (JSON to Clipboard)")
            }

            Button(
                onClick = { showWipeDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = AppPalette.Error, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null)
                Text("  Wipe All Chats")
            }
        }
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Wipe all chats?") },
            text = { Text("This permanently deletes every conversation and message from local storage.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.wipeAllChats()
                        showWipeDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Wipe", color = AppPalette.Error) }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            },
        )
    }
}
