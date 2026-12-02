package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ActivityLog
import com.example.model.ActivityType
import com.example.model.Client
import com.example.model.OutreachSequence
import com.example.model.PipelineStage
import com.example.ui.components.ClientAvatar
import com.example.ui.components.StageBadge
import com.example.util.IntentDispatchHelper
import com.example.util.TemplatePersonalizer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailScreen(
    client: Client?,
    sequences: List<OutreachSequence>,
    activities: List<ActivityLog>,
    onBack: () -> Unit,
    onEditClient: (Client) -> Unit,
    onDeleteClient: (Client) -> Unit,
    onStageChange: (Client, PipelineStage) -> Unit,
    onEnrollSequence: (Client, OutreachSequence?) -> Unit,
    onLaunchOutreach: (Client) -> Unit,
    onLogActivity: (Client, ActivityType, String) -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }
    var seqExpanded by remember { mutableStateOf(false) }

    if (client == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Client") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Client record not found.", style = MaterialTheme.typography.bodyLarge)
            }
        }
        return
    }

    val clientActivities = remember(activities, client.id) {
        activities.filter { it.clientId == client.id }
    }
    val activeSequence = remember(sequences, client.sequenceId) {
        sequences.firstOrNull { it.id == client.sequenceId }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove ${client.name}?") },
            text = { Text("This deletes the client from your CRM pipeline.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteClient(client)
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Client Dossier") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onEditClient(client) },
                        modifier = Modifier.testTag("detail_edit_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit client")
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("detail_delete_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete client")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Identity Header Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClientAvatar(name = client.name, stage = client.pipelineStage())
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(client.name, style = MaterialTheme.typography.headlineSmall)
                                val sub = listOf(client.company, client.niche)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        sub,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StageBadge(stage = client.pipelineStage())
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("ESTIMATED VALUE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = TemplatePersonalizer.formatCurrency(client.dealValue),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("LAST CONTACTED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = TemplatePersonalizer.formatTimestamp(client.lastContactedEpochMs),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        if (client.email.isNotBlank() || client.phone.isNotBlank()) {
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (client.email.isNotBlank()) {
                                    Text("Email: ${client.email}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (client.phone.isNotBlank()) {
                                    Text("Phone: ${client.phone}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        if (client.notes.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = client.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // 1-Tap Quick Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (IntentDispatchHelper.openDialer(context, client.phone)) {
                                        onLogActivity(client, ActivityType.CALL, "Initiated phone call")
                                    }
                                },
                                enabled = client.phone.isNotBlank(),
                                modifier = Modifier.weight(1f).testTag("detail_call_button")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call")
                            }
                            OutlinedButton(
                                onClick = {
                                    IntentDispatchHelper.openEmailComposer(
                                        context,
                                        client.email,
                                        "Quick note for ${client.company.ifBlank { client.name }}",
                                        "Hi ${client.name.substringBefore(" ")},\n\n"
                                    )
                                },
                                enabled = client.email.isNotBlank(),
                                modifier = Modifier.weight(1f).testTag("detail_email_button")
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Email")
                            }
                            Button(
                                onClick = { onLaunchOutreach(client) },
                                modifier = Modifier.weight(1.25f).testTag("detail_ai_compose_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Engage")
                            }
                        }
                    }
                }
            }

            // Pipeline Stage Switcher
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pipeline Stage", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PipelineStage.entries.forEach { stage ->
                            FilterChip(
                                selected = client.pipelineStage() == stage,
                                onClick = { onStageChange(client, stage) },
                                label = { Text(stage.label) },
                                modifier = Modifier.testTag("detail_stage_${stage.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Automated Sequence Enrollment & Cadence Card
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.AutoMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Automated Follow-Up Sequence", style = MaterialTheme.typography.titleMedium)
                        }

                        ExposedDropdownMenuBox(
                            expanded = seqExpanded,
                            onExpandedChange = { seqExpanded = !seqExpanded }
                        ) {
                            OutlinedTextField(
                                value = activeSequence?.title ?: "Not enrolled (Pause automation)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Assigned Sequence") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = seqExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = seqExpanded,
                                onDismissRequest = { seqExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("None (Pause automation)") },
                                    onClick = {
                                        seqExpanded = false
                                        onEnrollSequence(client, null)
                                    }
                                )
                                sequences.filter { it.active }.forEach { seq ->
                                    DropdownMenuItem(
                                        text = { Text("${seq.title} (${seq.steps.size} steps)") },
                                        onClick = {
                                            seqExpanded = false
                                            onEnrollSequence(client, seq)
                                        }
                                    )
                                }
                            }
                        }

                        if (client.automationActive && activeSequence != null) {
                            val currentIdx = client.sequenceStep.toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Next: Step ${currentIdx + 1} of ${activeSequence.steps.size}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = TemplatePersonalizer.formatRelativeDue(client.nextFollowUpEpochMs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Button(
                                    onClick = { onLaunchOutreach(client) },
                                    modifier = Modifier.testTag("detail_send_next_step_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Send Step ${currentIdx + 1}")
                                }
                            }
                        }
                    }
                }
            }

            // Log Quick Note / Activity
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Touchpoint Timeline", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it.take(500) },
                            placeholder = { Text("Add call summary or discovery note...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("detail_note_input")
                        )
                        Button(
                            onClick = {
                                if (noteText.isNotBlank()) {
                                    onLogActivity(client, ActivityType.NOTE, noteText)
                                    noteText = ""
                                }
                            },
                            enabled = noteText.isNotBlank(),
                            modifier = Modifier.height(52.dp).testTag("detail_add_note_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = "Add note")
                        }
                    }
                }
            }

            if (clientActivities.isEmpty()) {
                item {
                    Text(
                        text = "No touchpoints logged yet. Send a sequence message or add a note above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(clientActivities, key = { it.id }) { act ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = act.activityType().label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                val tsMillis = (act.createdAt?.seconds ?: 0L) * 1000L
                                Text(
                                    text = if (tsMillis > 0L) TemplatePersonalizer.formatTimestamp(tsMillis) else "Just now",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = act.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
