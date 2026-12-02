package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AiTaskState
import com.example.model.BusinessProfile
import com.example.model.Client
import com.example.model.GeneratedSequenceDraft
import com.example.model.OutreachChannel
import com.example.model.OutreachSequence
import com.example.model.SequenceStep
import com.example.model.UiState
import com.example.ui.components.ChannelBadge

@Composable
fun SequencesScreen(
    profileState: UiState<BusinessProfile?>,
    sequencesState: UiState<List<OutreachSequence>>,
    clientsState: UiState<List<Client>>,
    sequenceAiState: AiTaskState<GeneratedSequenceDraft>,
    onGenerateAiSequence: (service: String, niche: String, channel: OutreachChannel, stepCount: Int) -> Unit,
    onResetAiSequence: () -> Unit,
    onCreateSequence: (title: String, channel: OutreachChannel, targetNiche: String, steps: List<SequenceStep>) -> Unit,
    onToggleActive: (OutreachSequence) -> Unit,
    onDeleteSequence: (String) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val clients = (clientsState as? UiState.Success)?.data.orEmpty()
    var showAiSheet by remember { mutableStateOf(false) }
    var showCustomSheet by remember { mutableStateOf(false) }

    if (showAiSheet) {
        AiSequenceSheet(
            profile = profile,
            aiState = sequenceAiState,
            onGenerate = onGenerateAiSequence,
            onSaveDraft = { draft ->
                onCreateSequence(draft.title, draft.channel, draft.targetNiche, draft.steps)
                onResetAiSequence()
                showAiSheet = false
            },
            onDismiss = {
                onResetAiSequence()
                showAiSheet = false
            }
        )
    }

    if (showCustomSheet) {
        CustomSequenceSheet(
            onSave = { title, channel, niche, steps ->
                onCreateSequence(title, channel, niche, steps)
                showCustomSheet = false
            },
            onDismiss = { showCustomSheet = false }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Automated Sequences", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Build multi-step follow-up cadences using {firstName} and {company} personalization.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showAiSheet = true },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sequences_ai_generate_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Sequence")
                }
                OutlinedButton(
                    onClick = { showCustomSheet = true },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sequences_new_custom_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Custom")
                }
            }
        }

        when (sequencesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(sequencesState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val sequences = sequencesState.data
                if (sequences.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No outreach sequences yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap 'AI Sequence' to generate a tailored 3-step cadence in seconds, or build your own custom template.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(sequences, key = { it.id }) { seq ->
                            val enrolledCount = clients.count { it.sequenceId == seq.id && it.automationActive }
                            SequenceCard(
                                sequence = seq,
                                enrolledCount = enrolledCount,
                                onToggleActive = { onToggleActive(seq) },
                                onDelete = { onDeleteSequence(seq.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SequenceCard(
    sequence: OutreachSequence,
    enrolledCount: Int,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("sequence_card_${sequence.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(sequence.title, style = MaterialTheme.typography.titleMedium)
                    val meta = buildString {
                        append("${sequence.steps.size} steps")
                        if (sequence.targetNiche.isNotBlank()) append(" · ${sequence.targetNiche}")
                        if (enrolledCount > 0) append(" · $enrolledCount active")
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = sequence.active,
                    onCheckedChange = { onToggleActive() }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelBadge(channel = sequence.outreachChannel())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete sequence",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Collapse steps" else "Expand steps"
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider()
                    sequence.steps.forEachIndexed { idx, step ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Step ${idx + 1} · ${if (step.delayDays == 0L) "Day 0 (Immediate)" else "+${step.delayDays} days"} · ${step.outreachChannel().label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (step.subject.isNotBlank()) {
                                Text(
                                    text = "Subject: ${step.subject}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = step.bodyTemplate,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiSequenceSheet(
    profile: BusinessProfile?,
    aiState: AiTaskState<GeneratedSequenceDraft>,
    onGenerate: (String, String, OutreachChannel, Int) -> Unit,
    onSaveDraft: (GeneratedSequenceDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var service by remember(profile) { mutableStateOf(profile?.serviceOffering ?: "") }
    var niche by remember(profile) { mutableStateOf(profile?.targetAudience ?: "") }
    var channel by remember { mutableStateOf(OutreachChannel.EMAIL) }
    var stepCount by remember { mutableIntStateOf(3) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Generate Automated Sequence", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = service,
                onValueChange = { service = it.take(250) },
                label = { Text("Your Service / Offer") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = niche,
                onValueChange = { niche = it.take(100) },
                label = { Text("Target Client Niche") },
                placeholder = { Text("e.g., Boutique Fitness Studios") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutreachChannel.entries.forEach { option ->
                    FilterChip(
                        selected = channel == option,
                        onClick = { channel = option },
                        label = { Text(option.label) }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Steps:", style = MaterialTheme.typography.labelLarge)
                listOf(2, 3, 4).forEach { count ->
                    FilterChip(
                        selected = stepCount == count,
                        onClick = { stepCount = count },
                        label = { Text("$count touches") }
                    )
                }
            }

            Button(
                onClick = { onGenerate(service, niche, channel, stepCount) },
                enabled = aiState !is AiTaskState.Loading,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (aiState is AiTaskState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Drafting Cadence...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate with Gemini")
                }
            }

            if (aiState is AiTaskState.Error) {
                Text(aiState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (aiState is AiTaskState.Success) {
                val draft = aiState.data
                HorizontalDivider()
                Text(draft.title, style = MaterialTheme.typography.titleMedium)
                draft.steps.forEachIndexed { idx, step ->
                    Text(
                        text = "Step ${idx + 1} (+${step.delayDays}d): ${step.subject.ifBlank { step.bodyTemplate.take(50) }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { onSaveDraft(draft) },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Save Sequence to Library")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomSequenceSheet(
    onSave: (String, OutreachChannel, String, List<SequenceStep>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var niche by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf(OutreachChannel.EMAIL) }
    val steps = remember {
        mutableStateListOf(
            SequenceStep(
                stepOrder = 0L,
                delayDays = 0L,
                channel = OutreachChannel.EMAIL.name,
                subject = "Quick idea for {company}",
                bodyTemplate = "Hi {firstName}, noticed {company} and wanted to share a quick idea around {myService}."
            ),
            SequenceStep(
                stepOrder = 1L,
                delayDays = 3L,
                channel = OutreachChannel.EMAIL.name,
                subject = "Re: Quick idea for {company}",
                bodyTemplate = "Hi {firstName}, just following up in case my earlier note got buried. Worth a 5-minute chat?"
            )
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("New Custom Sequence", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text("Sequence Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("custom_seq_title_input")
            )
            OutlinedTextField(
                value = niche,
                onValueChange = { niche = it.take(100) },
                label = { Text("Target Niche") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutreachChannel.entries.forEach { option ->
                    FilterChip(
                        selected = channel == option,
                        onClick = { channel = option },
                        label = { Text(option.label) }
                    )
                }
            }

            steps.forEachIndexed { idx, step ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (idx == 0) "Step 1 · Immediate (Day 0)" else "Step ${idx + 1} · +${step.delayDays} days",
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (steps.size > 1) {
                                TextButton(onClick = { steps.removeAt(idx) }) { Text("Remove") }
                            }
                        }
                        if (idx > 0) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(2L, 3L, 5L, 7L).forEach { d ->
                                    FilterChip(
                                        selected = step.delayDays == d,
                                        onClick = { steps[idx] = step.copy(delayDays = d) },
                                        label = { Text("+${d}d") }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = step.subject,
                            onValueChange = { steps[idx] = step.copy(subject = it.take(140)) },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = step.bodyTemplate,
                            onValueChange = { steps[idx] = step.copy(bodyTemplate = it.take(1200)) },
                            label = { Text("Message Template") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (steps.size < 6) {
                OutlinedButton(
                    onClick = {
                        steps.add(
                            SequenceStep(
                                stepOrder = steps.size.toLong(),
                                delayDays = 3L,
                                channel = channel.name,
                                subject = "Following up — {company}",
                                bodyTemplate = "Hi {firstName}, wanted to share one quick case study relevant to {company}."
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Follow-Up Step")
                }
            }

            Button(
                onClick = { onSave(title, channel, niche, steps.toList()) },
                enabled = title.isNotBlank() && steps.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_custom_sequence_button")
            ) {
                Text("Save Automated Sequence")
            }
        }
    }
}
