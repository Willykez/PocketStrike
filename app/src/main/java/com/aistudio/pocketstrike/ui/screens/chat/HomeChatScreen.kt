package com.aistudio.pocketstrike.ui.screens.chat

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.pocketstrike.core.model.ChatMessage
import com.aistudio.pocketstrike.core.model.ChatMode
import com.aistudio.pocketstrike.core.model.LocalModelType
import com.aistudio.pocketstrike.core.model.MessageRole
import com.aistudio.pocketstrike.core.model.ToolCallInfo
import com.aistudio.pocketstrike.ui.components.AgentTimeline
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.components.MarkdownMessage
import com.aistudio.pocketstrike.ui.components.PocketStrikeLogo
import com.aistudio.pocketstrike.ui.components.StatusDot
import com.aistudio.pocketstrike.ui.components.ToolConfirmDialog
import com.aistudio.pocketstrike.ui.screens.settings.PersonasModalSheet
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.JetBrainsMonoFontFamily
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeChatScreen(
    vm: MainViewModel,
    onOpenGallery: () -> Unit,
    onOpenAgentRun: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenMcp: () -> Unit,
    onOpenLocalModels: () -> Unit,
    onOpenTasks: () -> Unit,
) {
    val chatState by vm.chatState.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val activeConv by vm.activeConversation.collectAsStateWithLifecycle()
    val messages by vm.activeMessages.collectAsStateWithLifecycle()
    val personas by vm.personas.collectAsStateWithLifecycle()
    val providers by vm.providerConfigs.collectAsStateWithLifecycle()
    val mcpServers by vm.mcpServers.collectAsStateWithLifecycle()
    val activeLocal by vm.activeLocalModel.collectAsStateWithLifecycle()
    val cronTasks by vm.cronTasks.collectAsStateWithLifecycle()
    val galleryItems by vm.galleryItems.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val tokens = glassTokens

    var inputText by remember { mutableStateOf("") }
    var topMenuOpen by remember { mutableStateOf(false) }
    var showPersonasSheet by remember { mutableStateOf(false) }
    var inspectedCalls by remember { mutableStateOf<List<ToolCallInfo>?>(null) }
    var editTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editText by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.attachDocument(uri)
    }

    val activeProvider = remember(providers) {
        providers.firstOrNull { it.isDefault } ?: providers.firstOrNull()
    }
    val isLocalImageMode = chatState.mode == ChatMode.LOCAL && activeLocal?.type == LocalModelType.IMAGE_MODEL
    val showScrollFab by remember {
        derivedStateOf {
            listState.canScrollForward
        }
    }

    LaunchedEffect(messages.size, chatState.streamingText.length) {
        if (messages.isNotEmpty() || chatState.isStreaming) {
            listState.animateScrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                conversations = conversations,
                activeConversationId = chatState.activeConversationId,
                searchQuery = chatState.searchQuery,
                activeTasksCount = cronTasks.count { it.isActive },
                galleryCount = galleryItems.size,
                connectedMcpCount = mcpServers.count { it.enabled },
                activeProviderLabel = activeProvider?.name ?: "Demo Mock",
                onSearchChange = vm::setSearchQuery,
                onNewChat = {
                    vm.newChat()
                    scope.launch { drawerState.close() }
                },
                onSelectConversation = { id ->
                    vm.openConversation(id)
                    scope.launch { drawerState.close() }
                },
                onPinConversation = vm::togglePinConversation,
                onRenameConversation = vm::renameConversation,
                onDeleteConversation = vm::deleteConversation,
                onOpenTasks = {
                    scope.launch { drawerState.close() }
                    onOpenTasks()
                },
                onOpenGallery = {
                    scope.launch { drawerState.close() }
                    onOpenGallery()
                },
                onOpenMcp = {
                    scope.launch { drawerState.close() }
                    onOpenMcp()
                },
                onOpenProviders = {
                    scope.launch { drawerState.close() }
                    onOpenProviders()
                },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    onOpenSettings()
                },
            )
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_drawer_button"),
                        ) {
                            Icon(Icons.Outlined.Menu, contentDescription = "Open menu")
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = activeConv?.title ?: "PocketStrike",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when (chatState.mode) {
                                    ChatMode.LOCAL -> activeLocal?.name?.take(28) ?: "Local Engine"
                                    else -> activeProvider?.defaultModel?.ifBlank { activeProvider.name } ?: "Demo (offline mock)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showPersonasSheet = true },
                            modifier = Modifier.testTag("personas_button"),
                        ) {
                            Icon(Icons.Outlined.PersonOutline, contentDescription = "Personas")
                        }
                        Box {
                            IconButton(onClick = { topMenuOpen = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Chat options")
                            }
                            DropdownMenu(expanded = topMenuOpen, onDismissRequest = { topMenuOpen = false }) {
                                if (chatState.activeConversationId != null) {
                                    DropdownMenuItem(
                                        text = { Text("Branch chat") },
                                        leadingIcon = { Icon(Icons.Outlined.CallSplit, contentDescription = null) },
                                        onClick = {
                                            topMenuOpen = false
                                            vm.branchConversation(chatState.activeConversationId!!)
                                        },
                                    )
                                }
                                if (chatState.lastAgentRunId != null) {
                                    DropdownMenuItem(
                                        text = { Text("View last agent trace") },
                                        leadingIcon = { Icon(Icons.Outlined.Terminal, contentDescription = null) },
                                        onClick = {
                                            topMenuOpen = false
                                            onOpenAgentRun(chatState.lastAgentRunId!!)
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Local & offline models") },
                                    leadingIcon = { Icon(Icons.Outlined.Memory, contentDescription = null) },
                                    onClick = {
                                        topMenuOpen = false
                                        onOpenLocalModels()
                                    },
                                )
                            }
                        }
                    },
                )
            },
            floatingActionButton = {
                if (showScrollFab) {
                    FloatingActionButton(
                        onClick = {
                            scope.launch {
                                listState.animateScrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
                            }
                        },
                        containerColor = tokens.glassColor,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = CircleShape,
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Scroll to bottom")
                    }
                }
            },
            bottomBar = {
                ChatInputBar(
                    text = inputText,
                    onTextChange = { inputText = it },
                    isStreaming = chatState.isStreaming,
                    isLocalImageMode = isLocalImageMode,
                    isVoiceListening = chatState.isVoiceListening,
                    attachments = chatState.pendingAttachments,
                    imageSteps = chatState.imageSteps,
                    imageAspectRatio = chatState.imageAspectRatio,
                    imageSampler = chatState.imageSampler,
                    onAttachClick = { filePicker.launch(arrayOf("*/*")) },
                    onRemoveAttachment = vm::removeAttachment,
                    onVoiceClick = vm::toggleVoiceListening,
                    onSendClick = {
                        val toSend = inputText
                        inputText = ""
                        vm.sendMessage(toSend)
                    },
                    onStopClick = vm::stopStreaming,
                    onImageParamsChange = vm::updateImageParams,
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                // 3-way Mode Switcher: Chat | Agent | Local
                Surface(
                    shape = RoundedCornerShape(tokens.radiusMd),
                    color = tokens.glassColor,
                    border = BorderStroke(1.dp, tokens.glassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        ChatMode.entries.forEach { mode ->
                            val selected = chatState.mode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) tokens.accent else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                                    .clickable { vm.setChatMode(mode) }
                                    .testTag("mode_${mode.name.lowercase()}_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) tokens.onAccent else tokens.textSecondary,
                                )
                            }
                        }
                    }
                }

                // Local model status banner
                if (chatState.mode == ChatMode.LOCAL) {
                    val downloaded = activeLocal?.let { vm.isModelDownloaded(it) } == true
                    GlassCard(
                        padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        onClick = onOpenLocalModels,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(
                                if (isLocalImageMode) AppPalette.Emerald else if (downloaded) AppPalette.Warning else tokens.textSecondary,
                                size = 8.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isLocalImageMode -> "Image Studio active • FLUX + offline synthesis"
                                    downloaded -> "${activeLocal?.name} ready (native llama.cpp bridge pending)"
                                    else -> "Tap to download or import an offline GGUF model"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Error banner
                chatState.errorMessage?.let { err ->
                    Surface(
                        color = AppPalette.Error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AppPalette.Error.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .clickable { vm.clearError() },
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppPalette.Error,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                // Messages or Welcome hero
                if (messages.isEmpty() && !chatState.isStreaming) {
                    WelcomeHero(
                        mode = chatState.mode,
                        onPickPrompt = { prompt ->
                            inputText = ""
                            vm.sendMessage(prompt)
                        },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    val lastAssistantIdx = messages.indexOfLast { it.role == MessageRole.ASSISTANT }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        itemsIndexed(messages, key = { _, m -> m.id }) { idx, msg ->
                            MessageBubble(
                                message = msg,
                                isLastAssistant = idx == lastAssistantIdx,
                                onCopy = { vm.copyToClipboard("PocketStrike", it) },
                                onEdit = {
                                    editTarget = msg
                                    editText = msg.content
                                },
                                onRegenerate = { vm.regenerateLast() },
                                onInspectToolCalls = { inspectedCalls = it },
                            )
                        }

                        if (chatState.agentSteps.isNotEmpty()) {
                            item(key = "agent_timeline") {
                                AgentTimeline(
                                    steps = chatState.agentSteps,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }

                        if (chatState.isGeneratingImage) {
                            item(key = "img_loading") {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Text("Synthesizing image…", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        } else if (chatState.isStreaming) {
                            item(key = "streaming_bubble") {
                                Surface(
                                    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                                    color = tokens.glassColor,
                                    border = BorderStroke(1.dp, tokens.glassBorder),
                                    modifier = Modifier
                                        .fillMaxWidth(0.95f)
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        if (chatState.streamingText.isEmpty()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    chatState.agentStatus.ifBlank { "Thinking…" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.textSecondary,
                                                )
                                            }
                                        } else {
                                            MarkdownMessage(
                                                content = chatState.streamingText,
                                                onCopyCode = { vm.copyToClipboard("Code", it) },
                                            )
                                        }
                                        chatState.tokensPerSecond?.let { tps ->
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "%.1f tok/s".format(tps),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = AppPalette.Emerald,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    chatState.pendingConfirmation?.let { pending ->
        ToolConfirmDialog(pending = pending, onRespond = vm::respondToolConfirmation)
    }

    if (showPersonasSheet) {
        PersonasModalSheet(
            personas = personas,
            activePersonaId = activeConv?.personaId,
            onSelect = {
                vm.setActiveConversationPersona(it.id)
                showPersonasSheet = false
            },
            onSave = vm::savePersona,
            onDelete = vm::deletePersona,
            onDismiss = { showPersonasSheet = false },
        )
    }

    inspectedCalls?.let { calls ->
        ModalBottomSheet(onDismissRequest = { inspectedCalls = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Tool Call Inspector", style = MaterialTheme.typography.titleLarge)
                calls.forEach { call ->
                    GlassCard(padding = PaddingValues(12.dp)) {
                        Text(call.name, style = MaterialTheme.typography.titleSmall, color = tokens.accent)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            call.argumentsJson,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = tokens.textSecondary,
                        )
                        if (!call.result.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                call.result.take(400),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (call.isError) AppPalette.Error else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    editTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("Edit & resend") },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.editAndResend(target, editText)
                        editTarget = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Resend") }
            },
            dismissButton = {
                TextButton(
                    onClick = { editTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun WelcomeHero(
    mode: ChatMode,
    onPickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = glassTokens
    val suggestions = when (mode) {
        ChatMode.CHAT -> listOf(
            "Compare Kotlin Coroutines vs RxJava cleanly",
            "Draft a concise architecture memo for offline-first apps",
            "Explain transformer attention with an analogy",
        )
        ChatMode.AGENT -> listOf(
            "What time is it and what are my device specs?",
            "Calculate (144 * 32) / 16 + 7^2",
            "Schedule a reminder to review PRs in 30 minutes",
        )
        ChatMode.LOCAL -> listOf(
            "/image minimalist glass monolith in snowy mountains",
            "What local models are best for 4GB RAM phones?",
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PocketStrikeLogo(size = 64.dp)
        Spacer(Modifier.height(16.dp))
        Text("PocketStrike", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            text = when (mode) {
                ChatMode.CHAT -> "Multi-provider AI workstation"
                ChatMode.AGENT -> "Autonomous ReAct agent with 17 tools"
                ChatMode.LOCAL -> "Offline GGUF catalog & image studio"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
        )
        Spacer(Modifier.height(24.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            suggestions.forEach { prompt ->
                GlassCard(
                    padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = { onPickPrompt(prompt) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(prompt, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
