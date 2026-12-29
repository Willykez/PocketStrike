package com.aistudio.pocketstrike.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aistudio.pocketstrike.core.model.ChatMessage
import com.aistudio.pocketstrike.core.model.MessageRole
import com.aistudio.pocketstrike.core.model.ToolCallInfo
import com.aistudio.pocketstrike.ui.components.MarkdownMessage
import com.aistudio.pocketstrike.ui.theme.glassTokens

@Composable
fun MessageBubble(
    message: ChatMessage,
    isLastAssistant: Boolean,
    onCopy: (String) -> Unit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onInspectToolCalls: (List<ToolCallInfo>) -> Unit,
) {
    val tokens = glassTokens
    val isUser = message.role == MessageRole.USER

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        if (isUser) {
            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp),
                color = tokens.accent,
                contentColor = tokens.onAccent,
                modifier = Modifier.widthIn(max = 310.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (message.attachments.isNotEmpty()) {
                        Text(
                            text = message.attachments.joinToString(", ") { "📎 ${it.name}" },
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.onAccent.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.onAccent,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { onCopy(message.content) }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy message", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit and resend", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                color = tokens.glassColor,
                border = BorderStroke(1.dp, tokens.glassBorder),
                modifier = Modifier.fillMaxWidth(0.95f),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    if (message.toolCalls.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.terminalSurface,
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .clickable { onInspectToolCalls(message.toolCalls) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Build, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "${message.toolCalls.size} tool call${if (message.toolCalls.size > 1) "s" else ""} — tap to inspect",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textSecondary,
                                )
                            }
                        }
                    }
                    MarkdownMessage(content = message.content, onCopyCode = onCopy)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onCopy(message.content) }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy response", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                }
                if (isLastAssistant) {
                    IconButton(onClick = onRegenerate) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Regenerate response", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
