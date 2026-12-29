package com.aistudio.pocketstrike.ui.screens.settings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.pocketstrike.ui.components.EmptyState
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.components.GlassPrimaryButton
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.JetBrainsMonoFontFamily
import com.aistudio.pocketstrike.ui.theme.glassTokens
import com.aistudio.pocketstrike.ui.viewmodel.MainViewModel
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HermesEvolutionScreen(vm: MainViewModel, onBack: () -> Unit) {
    val state by vm.hermesMemory.collectAsStateWithLifecycle()
    var tabIndex by remember { mutableIntStateOf(0) }
    var userDraft by remember { mutableStateOf(state.userProfile) }
    var memoryDraft by remember { mutableStateOf(state.memoryBase) }
    var soulDraft by remember { mutableStateOf(state.agentSoul) }

    LaunchedEffect(state) {
        userDraft = state.userProfile
        memoryDraft = state.memoryBase
        soulDraft = state.agentSoul
    }

    val tabs = listOf("USER.md", "MEMORY.md", "SOUL.md")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Hermes Memory", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") } },
                actions = {
                    IconButton(onClick = { vm.resetHermesMemory() }) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset Hermes memory")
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Evolve Memory", style = MaterialTheme.typography.titleSmall)
                    Text("Allow agent tools to append learned facts.", style = MaterialTheme.typography.bodySmall, color = glassTokens.textSecondary)
                }
                Switch(checked = state.autoEvolveEnabled, onCheckedChange = vm::setHermesAutoEvolve)
            }

            TabRow(selectedTabIndex = tabIndex) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val activeText = when (tabIndex) {
                    0 -> userDraft
                    1 -> memoryDraft
                    else -> soulDraft
                }
                OutlinedTextField(
                    value = activeText,
                    onValueChange = { updated ->
                        when (tabIndex) {
                            0 -> userDraft = updated
                            1 -> memoryDraft = updated
                            else -> soulDraft = updated
                        }
                    },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                GlassPrimaryButton(
                    text = "Save ${tabs[tabIndex]}",
                    icon = Icons.Outlined.Save,
                    onClick = {
                        when (tabIndex) {
                            0 -> vm.saveHermesUser(userDraft)
                            1 -> vm.saveHermesMemory(memoryDraft)
                            else -> vm.saveHermesSoul(soulDraft)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CronTasksScreen(vm: MainViewModel, onBack: () -> Unit) {
    val tasks by vm.cronTasks.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Tasks & Reminders", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") } },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = glassTokens.accent,
                contentColor = glassTokens.onAccent,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "New task")
            }
        },
    ) { padding ->
        if (tasks.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Schedule,
                title = "No scheduled tasks",
                subtitle = "Create a reminder here or ask the Agent to schedule one for you.",
                actionLabel = "Add Reminder",
                onAction = { showCreate = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(tasks, key = { it.id }) { task ->
                    GlassCard(padding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleSmall)
                                Text(task.prompt, style = MaterialTheme.typography.bodySmall, color = glassTokens.textSecondary)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${task.type.name} • Next: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(task.nextRunAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glassTokens.accent,
                                )
                            }
                            Switch(checked = task.isActive, onCheckedChange = { vm.toggleCronTask(task.id) })
                            IconButton(onClick = { vm.deleteCronTask(task.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = AppPalette.Error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var prompt by remember { mutableStateOf("") }
        var delayText by remember { mutableStateOf("15") }
        var recurring by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Schedule Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Prompt / Note") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = delayText, onValueChange = { delayText = it.filter(Char::isDigit) }, label = { Text("Delay (minutes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Repeat daily", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = recurring, onCheckedChange = { recurring = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.addCronTask(title, prompt, delayText.toLongOrNull() ?: 15L, recurring)
                        showCreate = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Schedule") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            },
        )
    }
}
