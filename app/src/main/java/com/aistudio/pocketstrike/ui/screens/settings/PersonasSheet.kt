package com.aistudio.pocketstrike.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aistudio.pocketstrike.core.db.PersonaEntity
import com.aistudio.pocketstrike.ui.components.GlassCard
import com.aistudio.pocketstrike.ui.components.GlassPrimaryButton
import com.aistudio.pocketstrike.ui.theme.AppPalette
import com.aistudio.pocketstrike.ui.theme.glassTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonasModalSheet(
    personas: List<PersonaEntity>,
    activePersonaId: String?,
    onSelect: (PersonaEntity) -> Unit,
    onSave: (id: String?, name: String, prompt: String, icon: String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var editing by remember { mutableStateOf<PersonaEntity?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("System Personas", style = MaterialTheme.typography.titleLarge)
                GlassPrimaryButton(
                    text = "New",
                    icon = Icons.Outlined.Add,
                    onClick = { showCreate = true },
                )
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(personas, key = { it.id }) { persona ->
                    val selected = persona.id == activePersonaId
                    GlassCard(
                        padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        onClick = { onSelect(persona) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(persona.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    persona.systemPrompt.ifBlank { "Default behavior" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glassTokens.textSecondary,
                                    maxLines = 2,
                                )
                            }
                            if (selected) {
                                Icon(Icons.Outlined.Check, contentDescription = "Active persona", tint = glassTokens.accent)
                            }
                            if (!persona.isBuiltIn) {
                                IconButton(onClick = { editing = persona }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit persona")
                                }
                                IconButton(onClick = { onDelete(persona.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete persona", tint = AppPalette.Error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate || editing != null) {
        val target = editing
        var name by remember(target) { mutableStateOf(target?.name.orEmpty()) }
        var prompt by remember(target) { mutableStateOf(target?.systemPrompt.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showCreate = false; editing = null },
            title = { Text(if (target == null) "Create Persona" else "Edit Persona") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Persona Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("System Instructions") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSave(target?.id, name, prompt, target?.icon ?: "sparkle")
                            showCreate = false
                            editing = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreate = false; editing = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Cancel") }
            },
        )
    }
}
