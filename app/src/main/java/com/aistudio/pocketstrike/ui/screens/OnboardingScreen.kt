package com.aistudio.pocketstrike.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aistudio.pocketstrike.ui.components.GlassPrimaryButton
import com.aistudio.pocketstrike.ui.components.PocketStrikeLogo
import com.aistudio.pocketstrike.ui.theme.glassTokens
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val icon: ImageVector,
    val title: String,
    val body: String,
)

private val SLIDES = listOf(
    OnboardingSlide(
        icon = Icons.Outlined.AutoAwesome,
        title = "Your AI Workstation",
        body = "Switch seamlessly between Chat, Autonomous Agent, and Offline Local mode with real-time token streaming.",
    ),
    OnboardingSlide(
        icon = Icons.Outlined.Hub,
        title = "Every Model, One Hub",
        body = "Connect OpenAI, Anthropic, Google Gemini, Groq, OpenRouter, Ollama, NVIDIA NIM, or any custom endpoint.",
    ),
    OnboardingSlide(
        icon = Icons.Outlined.Memory,
        title = "Agent Tools & Hermes Memory",
        body = "Equip the ReAct agent with 17 built-in tools, MCP servers, scheduled reminders, and evolving long-term memory.",
    ),
    OnboardingSlide(
        icon = Icons.Outlined.Shield,
        title = "Private & On-Device",
        body = "API keys are sealed with Android Keystore AES-256-GCM. Chats stay strictly local in your device database.",
    ),
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { SLIDES.size })
    val scope = rememberCoroutineScope()
    val tokens = glassTokens
    val isLast = pagerState.currentPage == SLIDES.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PocketStrikeLogo(size = 32.dp)
                Spacer(Modifier.width(10.dp))
                Text("PocketStrike", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(
                onClick = onFinish,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_skip_button"),
            ) {
                Text("Skip", color = tokens.textSecondary)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            val slide = SLIDES[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(tokens.glassColor)
                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = slide.icon,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(44.dp),
                    )
                }
                Spacer(Modifier.height(32.dp))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = slide.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(SLIDES.size) { index ->
                val active = index == pagerState.currentPage
                val color by animateColorAsState(
                    targetValue = if (active) tokens.accent else tokens.glassBorder,
                    label = "indicator_color",
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (active) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        GlassPrimaryButton(
            text = if (isLast) "Get Started" else "Next",
            onClick = {
                if (isLast) {
                    onFinish()
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "onboarding_next_button",
        )
        Spacer(Modifier.height(8.dp))
    }
}
