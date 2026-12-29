package com.aistudio.pocketstrike.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.aistudio.pocketstrike.core.model.AttachmentMeta
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.glassTokens

private val INSPIRE_PROMPTS = listOf(
    "Neon cyberpunk skyline in rain, reflections, 8k",
    "Minimalist obsidian smartwatch on dark stone studio lighting",
    "Bioluminescent glass terrarium floating in deep space",
    "Architectural brutalist library bathed in golden morning light",
)

private val ASPECT_RATIOS = listOf("1:1", "16:9", "9:16", "4:3", "3:4")
private val STEP_OPTIONS = listOf(12, 20, 30)
private val SAMPLERS = listOf("Euler A", "DPM++ 2M", "DDIM")

@Composable
fun ChatInputBar(
    text: String,
    onTextChange: (String) -> Unit,
    isStreaming: Boolean,
    isLocalImageMode: Boolean,
    isVoiceListening: Boolean,
    attachments: List<AttachmentMeta>,
    imageSteps: Int,
    imageAspectRatio: String,
    imageSampler: String,
    onAttachClick: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onSendClick: () -> Unit,
    onStopClick: () -> Unit,
    onImageParamsChange: (Int?, String?, String?) -> Unit,
) {
    val tokens = glassTokens

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (isLocalImageMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = true,
                    onClick = {
                        val next = STEP_OPTIONS[(STEP_OPTIONS.indexOf(imageSteps) + 1) % STEP_OPTIONS.size]
                        onImageParamsChange(next, null, null)
                    },
                    label = { Text("Steps: $imageSteps") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = true,
                    onClick = {
                        val next = ASPECT_RATIOS[(ASPECT_RATIOS.indexOf(imageAspectRatio) + 1) % ASPECT_RATIOS.size]
                        onImageParamsChange(null, next, null)
                    },
                    label = { Text(imageAspectRatio) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = true,
                    onClick = {
                        val next = SAMPLERS[(SAMPLERS.indexOf(imageSampler) + 1) % SAMPLERS.size]
                        onImageParamsChange(null, null, next)
                    },
                    label = { Text(imageSampler) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = false,
                    onClick = { onTextChange(INSPIRE_PROMPTS.random()) },
                    label = { Text("Inspire") },
                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        if (attachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                attachments.forEach { att ->
                    InputChip(
                        selected = true,
                        onClick = { onRemoveAttachment(att.path) },
                        label = { Text(att.name.take(20)) },
                        trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Remove attachment", modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = tokens.glassColor,
            border = BorderStroke(1.dp, tokens.glassBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(
                    onClick = onAttachClick,
                    modifier = Modifier.testTag("chat_attach_button"),
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = "Attach file", tint = tokens.textSecondary)
                }
                TextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = {
                        Text(
                            if (isLocalImageMode) "Describe image to generate…" else "Message PocketStrike…",
                            color = tokens.textSecondary,
                        )
                    },
                    maxLines = 5,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { if (!isStreaming) onSendClick() },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                )
                IconButton(
                    onClick = onVoiceClick,
                    modifier = Modifier.testTag("chat_voice_button"),
                ) {
                    Icon(
                        Icons.Outlined.Mic,
                        contentDescription = "Voice input",
                        tint = if (isVoiceListening) AppPalette.Error else tokens.textSecondary,
                    )
                }
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = if (isStreaming) onStopClick else onSendClick,
                    enabled = isStreaming || text.isNotBlank() || attachments.isNotEmpty(),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (isStreaming) AppPalette.Error else tokens.accent,
                        contentColor = if (isStreaming) Color.White else tokens.onAccent,
                        disabledContainerColor = tokens.glassColor,
                        disabledContentColor = tokens.textSecondary,
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(if (isStreaming) "chat_stop_button" else "chat_send_button"),
                ) {
                    Icon(
                        imageVector = if (isStreaming) Icons.Outlined.Stop else Icons.AutoMirrored.Filled.Send,
                        contentDescription = if (isStreaming) "Stop generating" else "Send message",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
