package com.aistudio.pocketstrike.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.aistudio.pocketstrike.core.db.AgentRunEntity
import com.aistudio.pocketstrike.core.model.AgentStepItem
import com.aistudio.pocketstrike.core.model.AgentStepKind
import com.aistudio.pocketstrike.ui.components.AgentTimeline
import com.aistudio.pocketstrike.ui.components.EmptyState
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.components.StatusDot
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentRunScreen(
    runId: String,
    vm: MainViewModel,
    onBack: () -> Unit,
) {
    var entity by remember { mutableStateOf<AgentRunEntity?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(runId) {
        loading = true
        entity = vm.loadAgentRun(runId)
        loading = false
    }

    val steps = remember(entity) {
        val raw = entity?.stepsJson ?: return@remember emptyList()
        runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AgentStepItem(
                    id = o.optString("id", "$i"),
                    kind = runCatching { AgentStepKind.valueOf(o.optString("kind", "STATUS")) }
                        .getOrDefault(AgentStepKind.STATUS),
                    label = o.optString("label", "Step"),
                    detail = if (o.has("detail") && !o.isNull("detail")) o.optString("detail") else null,
                    isError = o.optBoolean("isError", false),
                    timestamp = o.optLong("timestamp", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Agent Run Log", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        when {
            loading -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator() }

            entity == null -> EmptyState(
                icon = Icons.Outlined.Terminal,
                title = "Run not found",
                subtitle = "No stored trace was found for this agent run ID.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val run = entity!!
                GlassCard(padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(
                            color = if (run.status == "completed") AppPalette.Emerald else AppPalette.Error,
                            size = 10.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Status: ${run.status.uppercase()}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Run ID: ${run.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = glassTokens.textSecondary,
                    )
                    Text(
                        text = "${steps.size} recorded step(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = glassTokens.textSecondary,
                    )
                }
                AgentTimeline(steps = steps)
            }
        }
    }
}
