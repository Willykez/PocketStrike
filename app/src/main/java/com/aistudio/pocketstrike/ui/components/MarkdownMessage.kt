package com.aistudio.pocketstrike.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.pocketstrike.ui.theme.JetBrainsMonoFontFamily
import com.aistudio.pocketstrike.ui.theme.glassTokens
import java.io.File

private sealed class MdBlock {
    data class Paragraph(val text: String) : MdBlock()
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Bullet(val text: String) : MdBlock()
    data class Quote(val text: String) : MdBlock()
    data class Code(val language: String, val code: String) : MdBlock()
    data class ImageRef(val alt: String, val path: String) : MdBlock()
}

private val IMAGE_REGEX = Regex("""!\[([^\]]*)]\(([^)]+)\)""")

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val lines = raw.replace("\r\n", "\n").split("\n")
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim()
            val codeBuf = StringBuilder()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                if (codeBuf.isNotEmpty()) codeBuf.append('\n')
                codeBuf.append(lines[i])
                i++
            }
            blocks += MdBlock.Code(lang, codeBuf.toString())
            i++
            continue
        }
        val imgMatch = IMAGE_REGEX.find(trimmed)
        if (imgMatch != null && trimmed == imgMatch.value) {
            blocks += MdBlock.ImageRef(imgMatch.groupValues[1], imgMatch.groupValues[2])
            i++
            continue
        }
        when {
            trimmed.startsWith("### ") -> blocks += MdBlock.Heading(3, trimmed.removePrefix("### "))
            trimmed.startsWith("## ") -> blocks += MdBlock.Heading(2, trimmed.removePrefix("## "))
            trimmed.startsWith("# ") -> blocks += MdBlock.Heading(1, trimmed.removePrefix("# "))
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") ->
                blocks += MdBlock.Bullet(trimmed.drop(2))
            trimmed.startsWith("> ") -> blocks += MdBlock.Quote(trimmed.removePrefix("> "))
            trimmed.isNotEmpty() -> blocks += MdBlock.Paragraph(trimmed)
        }
        i++
    }
    return blocks
}

@Composable
private fun rememberInlineAnnotated(text: String): AnnotatedString {
    val tokens = glassTokens
    return remember(text, tokens.isDark) {
        buildAnnotatedString {
            var idx = 0
            while (idx < text.length) {
                when {
                    text.startsWith("**", idx) -> {
                        val end = text.indexOf("**", idx + 2)
                        if (end > idx) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append(text.substring(idx + 2, end))
                            }
                            idx = end + 2
                        } else {
                            append("**")
                            idx += 2
                        }
                    }
                    text[idx] == '`' -> {
                        val end = text.indexOf('`', idx + 1)
                        if (end > idx) {
                            withStyle(
                                SpanStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    background = tokens.glassColor,
                                ),
                            ) {
                                append(" ${text.substring(idx + 1, end)} ")
                            }
                            idx = end + 1
                        } else {
                            append('`')
                            idx++
                        }
                    }
                    text[idx] == '*' -> {
                        val end = text.indexOf('*', idx + 1)
                        if (end > idx) {
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                                append(text.substring(idx + 1, end))
                            }
                            idx = end + 1
                        } else {
                            append('*')
                            idx++
                        }
                    }
                    else -> {
                        append(text[idx])
                        idx++
                    }
                }
            }
        }
    }
}

@Composable
fun MarkdownMessage(
    content: String,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(content) { parseMarkdownBlocks(content) }
    val tokens = glassTokens

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> Text(
                    text = rememberInlineAnnotated(block.text),
                    style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                )
                is MdBlock.Paragraph -> Text(
                    text = rememberInlineAnnotated(block.text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                is MdBlock.Bullet -> Row(verticalAlignment = Alignment.Top) {
                    Text("•", style = MaterialTheme.typography.bodyLarge, color = tokens.accent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = rememberInlineAnnotated(block.text),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
                is MdBlock.Quote -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(tokens.glassColor)
                        .padding(vertical = 6.dp, horizontal = 10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(18.dp)
                            .background(tokens.accent),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = rememberInlineAnnotated(block.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                    )
                }
                is MdBlock.Code -> Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.radiusSm),
                    color = tokens.terminalSurface,
                    border = BorderStroke(1.dp, tokens.glassBorder),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = block.language.ifBlank { "code" }.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                            )
                            IconButton(onClick = { onCopyCode(block.code) }) {
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy code",
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = block.code,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        )
                    }
                }
                is MdBlock.ImageRef -> {
                    val model: Any = if (block.path.startsWith("file://")) {
                        File(block.path.removePrefix("file://"))
                    } else block.path
                    AsyncImage(
                        model = model,
                        contentDescription = block.alt.ifBlank { "Generated image" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(tokens.radiusMd)),
                    )
                }
            }
        }
    }
}
