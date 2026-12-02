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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountType
import com.example.model.Engagement
import com.example.model.EngagementMessage
import com.example.model.PipelineStage
import com.example.model.UiState
import com.example.ui.components.StageBadge
import com.example.util.TemplatePersonalizer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngagementChatScreen(
    engagement: Engagement?,
    currentUserId: String,
    activeRole: AccountType,
    messagesState: UiState<List<EngagementMessage>>,
    onBack: () -> Unit,
    onOwnerUpdateTerms: (PipelineStage, Long, String, String) -> Unit,
    onClientAcceptProposal: () -> Unit,
    onClientUpdateBrief: (String, String) -> Unit,
    onSendMessage: (AccountType, String) -> Unit
) {
    var messageDraft by remember { mutableStateOf("") }
    var showEditTermsDialog by remember { mutableStateOf(false) }

    if (engagement == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Project Collaboration") },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("engagement_back_button")) {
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
                Text("Project engagement not found.", style = MaterialTheme.typography.bodyLarge)
            }
        }
        return
    }

    val isOwner = engagement.ownerId == currentUserId
    val isClient = engagement.clientUid == currentUserId
    val effectiveSenderRole = when {
        isOwner && !isClient -> AccountType.OWNER
        isClient && !isOwner -> AccountType.CLIENT
        else -> activeRole
    }
    val counterpartName = if (effectiveSenderRole == AccountType.OWNER) {
        engagement.clientName + if (engagement.clientCompany.isNotBlank()) " (${engagement.clientCompany})" else ""
    } else {
        engagement.ownerBusinessName
    }

    if (showEditTermsDialog) {
        var titleText by remember(engagement) { mutableStateOf(engagement.projectTitle) }
        var dealText by remember(engagement) { mutableStateOf(engagement.dealValue.toString()) }
        var notesText by remember(engagement) { mutableStateOf(engagement.notes) }

        AlertDialog(
            onDismissRequest = { showEditTermsDialog = false },
            title = { Text(if (isOwner) "Update Deal Terms (₹)" else "Update Project Brief") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it.take(120) },
                        label = { Text("Project Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isOwner) {
                        OutlinedTextField(
                            value = dealText,
                            onValueChange = { raw -> dealText = raw.filter { it.isDigit() }.take(8) },
                            label = { Text("Proposal Amount (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it.take(1000) },
                        label = { Text("Scope & Notes") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isOwner) {
                            onOwnerUpdateTerms(
                                engagement.pipelineStage(),
                                dealText.toLongOrNull() ?: engagement.dealValue,
                                titleText,
                                notesText
                            )
                        } else {
                            onClientUpdateBrief(titleText, notesText)
                        }
                        showEditTermsDialog = false
                    },
                    enabled = titleText.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditTermsDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = engagement.projectTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "With $counterpartName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("engagement_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showEditTermsDialog = true },
                        modifier = Modifier.testTag("engagement_edit_terms_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit project terms")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = { messageDraft = it.take(1000) },
                        placeholder = { Text("Write a message to $counterpartName...") },
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("engagement_message_input")
                    )
                    FilledIconButton(
                        onClick = {
                            if (messageDraft.isNotBlank()) {
                                onSendMessage(effectiveSenderRole, messageDraft)
                                messageDraft = ""
                            }
                        },
                        enabled = messageDraft.isNotBlank(),
                        modifier = Modifier.size(48.dp).testTag("engagement_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Deal Summary & Controls Card
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "AGREED / TARGET VALUE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TemplatePersonalizer.formatCurrency(engagement.dealValue),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        StageBadge(stage = engagement.pipelineStage())
                    }

                    if (engagement.notes.isNotBlank()) {
                        Text(
                            text = engagement.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isOwner) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PipelineStage.entries.forEach { st ->
                                FilterChip(
                                    selected = engagement.pipelineStage() == st,
                                    onClick = {
                                        onOwnerUpdateTerms(
                                            st,
                                            engagement.dealValue,
                                            engagement.projectTitle,
                                            engagement.notes
                                        )
                                    },
                                    label = { Text(st.label) },
                                    modifier = Modifier.testTag("engagement_stage_${st.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (isClient && engagement.pipelineStage() == PipelineStage.PROPOSAL) {
                        Button(
                            onClick = onClientAcceptProposal,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("accept_proposal_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Accept Proposal (${TemplatePersonalizer.formatCurrency(engagement.dealValue)})")
                        }
                    } else if (!isOwner && isClient) {
                        OutlinedButton(
                            onClick = { showEditTermsDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Edit Project Brief")
                        }
                    }
                }
            }

            HorizontalDivider()

            when (messagesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(messagesState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val messages = messagesState.data
                    if (messages.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No messages yet. Say hello to start collaborating!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                val isMine = msg.senderId == currentUserId
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                                ) {
                                    Text(
                                        text = "${msg.senderName} · ${msg.role().shortLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                    Surface(
                                        color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isMine) 16.dp else 4.dp,
                                            bottomEnd = if (isMine) 4.dp else 16.dp
                                        ),
                                        modifier = Modifier.widthIn(max = 320.dp)
                                    ) {
                                        Text(
                                            text = msg.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isMine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
