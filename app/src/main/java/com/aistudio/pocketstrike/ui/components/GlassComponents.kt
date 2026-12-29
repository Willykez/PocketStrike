package com.aistudio.pocketstrike.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aistudio.pocketstrike.R
import com.aistudio.pocketstrike.core.model.AgentStepItem
import com.aistudio.pocketstrike.core.model.AgentStepKind
import com.aistudio.pocketstrike.core.model.ConfirmResult
import com.aistudio.pocketstrike.core.model.ToolRisk
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.JetBrainsMonoFontFamily
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.PendingToolConfirmation

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    borderRadius: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = glassTokens
    val shape = RoundedCornerShape(borderRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = tokens.glassColor,
        border = BorderStroke(1.dp, tokens.glassBorder),
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String? = null,
) {
    val tokens = glassTokens
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(tokens.radiusMd),
        colors = ButtonDefaults.buttonColors(
            containerColor = tokens.accent,
            contentColor = tokens.onAccent,
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun StatusDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun PocketStrikeLogo(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = R.drawable.pocketstrike_logo),
        contentDescription = "PocketStrike logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.25f)),
    )
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(glassTokens.glassColor)
                .border(1.dp, glassTokens.glassBorder, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = glassTokens.textSecondary, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = glassTokens.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            GlassPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = glassTokens.textSecondary,
        modifier = modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
    )
}

@Composable
fun AgentTimeline(
    steps: List<AgentStepItem>,
    modifier: Modifier = Modifier,
) {
    if (steps.isEmpty()) return
    val tokens = glassTokens
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.radiusMd),
        color = tokens.terminalSurface,
        border = BorderStroke(1.dp, tokens.glassBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            steps.forEach { step ->
                val dotColor = when (step.kind) {
                    AgentStepKind.STATUS -> tokens.accent
                    AgentStepKind.TOOL_CALL -> AppPalette.Warning
                    AgentStepKind.TOOL_RESULT -> if (step.isError) AppPalette.Error else AppPalette.Emerald
                    AgentStepKind.DENIED -> AppPalette.Error
                    AgentStepKind.ERROR -> AppPalette.Error
                }
                Row(verticalAlignment = Alignment.Top) {
                    StatusDot(dotColor, size = 7.dp, modifier = Modifier.padding(top = 6.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (step.isError) AppPalette.Error else MaterialTheme.colorScheme.onSurface,
                        )
                        if (!step.detail.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = step.detail.take(280),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = tokens.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToolConfirmDialog(
    pending: PendingToolConfirmation,
    onRespond: (ConfirmResult) -> Unit,
) {
    val riskColor = when (pending.tool.risk) {
        ToolRisk.SAFE -> AppPalette.Emerald
        ToolRisk.EXTERNAL -> AppPalette.Warning
        ToolRisk.DESTRUCTIVE -> AppPalette.Error
    }
    AlertDialog(
        onDismissRequest = { onRespond(ConfirmResult.DENY) },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(riskColor, size = 10.dp)
                Spacer(Modifier.width(8.dp))
                Text("Allow ${pending.tool.name}?", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pending.tool.description, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Risk level: ${pending.tool.risk.name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = riskColor,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = glassTokens.terminalSurface,
                    border = BorderStroke(1.dp, glassTokens.glassBorder),
                ) {
                    Text(
                        text = pending.call.argumentsJson,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onRespond(ConfirmResult.ALLOW_ALWAYS) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Always") }
                Button(
                    onClick = { onRespond(ConfirmResult.ALLOW) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Allow") }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onRespond(ConfirmResult.DENY) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Deny", color = AppPalette.Error) }
        },
    )
}
