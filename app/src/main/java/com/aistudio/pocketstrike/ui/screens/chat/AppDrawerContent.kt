package com.aistudio.pocketstrike.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.pocketstrike.core.db.ConversationEntity
import com.aistudio.pocketstrike.ui.components.PocketStrikeLogo
import com.aistudio.pocketstrike.ui.components.StatusDot
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.glassTokens

@Composable
fun AppDrawerContent(
    conversations: List<ConversationEntity>,
    activeConversationId: String?,
    searchQuery: String,
    activeTasksCount: Int,
    galleryCount: Int,
    connectedMcpCount: Int,
    activeProviderLabel: String,
    onSearchChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onPinConversation: (String, Boolean) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onOpenTasks: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenMcp: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val tokens = glassTokens
    val filtered = remember(conversations, searchQuery) {
        if (searchQuery.isBlank()) conversations
        else conversations.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }
    val pinned = remember(filtered) { filtered.filter { it.pinned } }
    val recent = remember(filtered) { filtered.filterNot { it.pinned } }

    var renameTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(308.dp)
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        // Header: logo + New pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PocketStrikeLogo(size = 32.dp)
                Spacer(Modifier.width(10.dp))
                Text("PocketStrike", style = MaterialTheme.typography.titleMedium)
            }
            Surface(
                shape = CircleShape,
                color = tokens.accent,
                contentColor = tokens.onAccent,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNewChat)
                    .testTag("drawer_new_chat_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Quick shortcut bars: Tasks & Gallery
        DrawerBadgeRow(
            icon = Icons.Outlined.Schedule,
            title = "Tasks & Reminders",
            badgeCount = activeTasksCount,
            onClick = onOpenTasks,
            testTag = "drawer_tasks_button",
        )
        Spacer(Modifier.height(6.dp))
        DrawerBadgeRow(
            icon = Icons.Outlined.PhotoLibrary,
            title = "AI Image Gallery",
            badgeCount = galleryCount,
            onClick = onOpenGallery,
            testTag = "drawer_gallery_button",
        )

        Spacer(Modifier.height(10.dp))

        // Search field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search chats…", style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(tokens.radiusMd),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("drawer_search_input"),
        )

        Spacer(Modifier.height(10.dp))

        // Conversation list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (pinned.isNotEmpty()) {
                item {
                    Text(
                        "PINNED",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 4.dp),
                    )
                }
                items(pinned, key = { "pin_${it.id}" }) { conv ->
                    ConversationRow(
                        conv = conv,
                        active = conv.id == activeConversationId,
                        onSelect = { onSelectConversation(conv.id) },
                        onPin = { onPinConversation(conv.id, !conv.pinned) },
                        onRename = {
                            renameTarget = conv
                            renameText = conv.title
                        },
                        onDelete = { onDeleteConversation(conv.id) },
                    )
                }
            }
            if (recent.isNotEmpty()) {
                item {
                    Text(
                        "HISTORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp),
                    )
                }
                items(recent, key = { it.id }) { conv ->
                    ConversationRow(
                        conv = conv,
                        active = conv.id == activeConversationId,
                        onSelect = { onSelectConversation(conv.id) },
                        onPin = { onPinConversation(conv.id, !conv.pinned) },
                        onRename = {
                            renameTarget = conv
                            renameText = conv.title
                        },
                        onDelete = { onDeleteConversation(conv.id) },
                    )
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Text(
                        if (searchQuery.isBlank()) "No conversations yet." else "No chats match \"$searchQuery\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }

        HorizontalDivider(color = tokens.glassBorder)
        Spacer(Modifier.height(8.dp))

        // Active provider + MCP bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(tokens.radiusSm),
                color = tokens.glassColor,
                border = BorderStroke(1.dp, tokens.glassBorder),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(tokens.radiusSm))
                    .clickable(onClick = onOpenMcp)
                    .testTag("drawer_mcp_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusDot(if (connectedMcpCount > 0) AppPalette.Emerald else tokens.textSecondary, size = 7.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "MCP ($connectedMcpCount)",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(tokens.radiusSm),
                color = tokens.glassColor,
                border = BorderStroke(1.dp, tokens.glassBorder),
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(tokens.radiusSm))
                    .clickable(onClick = onOpenProviders)
                    .testTag("drawer_providers_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.accent)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        activeProviderLabel,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(tokens.radiusMd),
            color = tokens.glassColor,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(tokens.radiusMd))
                .clickable(onClick = onOpenSettings)
                .testTag("drawer_settings_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Settings & Engines", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.textSecondary)
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename chat") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameConversation(target.id, renameText)
                        renameTarget = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = { renameTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun DrawerBadgeRow(
    icon: ImageVector,
    title: String,
    badgeCount: Int,
    onClick: () -> Unit,
    testTag: String,
) {
    val tokens = glassTokens
    Surface(
        shape = RoundedCornerShape(tokens.radiusSm),
        color = tokens.glassColor,
        border = BorderStroke(1.dp, tokens.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(tokens.radiusSm))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.accent)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.onAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(
    conv: ConversationEntity,
    active: Boolean,
    onSelect: () -> Unit,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val tokens = glassTokens
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(tokens.radiusSm),
        color = if (active) tokens.glassColor else MaterialTheme.colorScheme.surface,
        border = if (active) BorderStroke(1.dp, tokens.glassBorder) else null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(tokens.radiusSm))
            .clickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (conv.pinned) {
                Icon(
                    Icons.Outlined.PushPin,
                    contentDescription = "Pinned",
                    tint = tokens.accent,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = conv.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        Icons.Outlined.MoreVert,
                        contentDescription = "Conversation actions",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (conv.pinned) "Unpin" else "Pin") },
                        leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        onClick = { menuOpen = false; onPin() },
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = { menuOpen = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = AppPalette.Error) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = AppPalette.Error) },
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
    }
}
