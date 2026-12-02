package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.model.BusinessProfile
import com.example.model.Engagement
import com.example.model.PipelineStage
import com.example.model.UiState
import com.example.model.WorkspaceListing
import com.example.ui.components.ClientAvatar
import com.example.ui.components.StageBadge
import com.example.util.TemplatePersonalizer

@Composable
fun ClientPortalHomeScreen(
    profile: BusinessProfile?,
    engagementsState: UiState<List<Engagement>>,
    onEditProfile: () -> Unit,
    onOpenFindPros: () -> Unit,
    onOpenResearch: () -> Unit,
    onOpenEngagement: (String) -> Unit,
    onSignOut: () -> Unit
) {
    when (engagementsState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(engagementsState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val engagements = engagementsState.data
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.businessName?.takeIf { it.isNotBlank() } ?: "Client Portal",
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Active Projects, Proposals & Owner Chats",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onEditProfile,
                                modifier = Modifier.testTag("client_edit_profile_button")
                            ) {
                                Icon(Icons.Rounded.BusinessCenter, contentDescription = "Account & Role Profile")
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("client_sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out")
                            }
                        }
                    }
                }

                if (engagements.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Start your first ₹5,000–₹15,000 project", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Browse listed service owners or enter an Owner's Workspace Code to send a brief, receive a proposal, and chat directly.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onOpenResearch,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Scope Brief")
                                    }
                                    Button(
                                        onClick = onOpenFindPros,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("client_portal_find_pros_cta")
                                    ) {
                                        Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Find Pros")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(engagements, key = { it.id }) { eng ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (eng.pipelineStage() == PipelineStage.PROPOSAL) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEngagement(eng.id) }
                                .testTag("client_engagement_card_${eng.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ClientAvatar(name = eng.ownerBusinessName, stage = eng.pipelineStage())
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = eng.projectTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "With ${eng.ownerBusinessName} · Code ${eng.workspaceCode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = TemplatePersonalizer.formatCurrency(eng.dealValue),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StageBadge(stage = eng.pipelineStage())
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Chat,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (eng.pipelineStage() == PipelineStage.PROPOSAL) "Review Proposal" else "Open Chat",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientFindProsScreen(
    profile: BusinessProfile?,
    workspacesState: UiState<List<WorkspaceListing>>,
    prefilledBrief: String = "",
    onConnectByCode: (
        code: String,
        clientName: String,
        clientCompany: String,
        projectTitle: String,
        dealValue: Long,
        notes: String
    ) -> Unit,
    onCreateEngagement: (
        workspace: WorkspaceListing,
        clientName: String,
        clientCompany: String,
        projectTitle: String,
        dealValue: Long,
        notes: String
    ) -> Unit
) {
    var workspaceCodeInput by remember { mutableStateOf("") }
    var selectedWorkspace by remember { mutableStateOf<WorkspaceListing?>(null) }
    var showCodeRequestSheet by remember { mutableStateOf(false) }

    if (selectedWorkspace != null || showCodeRequestSheet) {
        val targetWorkspace = selectedWorkspace
        NewProjectRequestSheet(
            workspace = targetWorkspace,
            initialCode = workspaceCodeInput,
            profile = profile,
            prefilledBrief = prefilledBrief,
            onDismiss = {
                selectedWorkspace = null
                showCodeRequestSheet = false
            },
            onSubmit = { code, clientName, company, title, budget, notes ->
                if (targetWorkspace != null) {
                    onCreateEngagement(targetWorkspace, clientName, company, title, budget, notes)
                } else {
                    onConnectByCode(code, clientName, company, title, budget, notes)
                }
                selectedWorkspace = null
                showCodeRequestSheet = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Find Service Owners", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Enter an Owner's Workspace Code or pick a studio below to send a ₹5,000–₹15,000 project brief.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Connect via Workspace Code", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = workspaceCodeInput,
                            onValueChange = { workspaceCodeInput = it.uppercase().take(16) },
                            placeholder = { Text("e.g., CP4829") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("client_workspace_code_input")
                        )
                        Button(
                            onClick = { showCodeRequestSheet = true },
                            enabled = workspaceCodeInput.trim().length >= 4,
                            modifier = Modifier.height(52.dp).testTag("client_connect_code_button")
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Connect")
                        }
                    }
                }
            }
        }

        item {
            Text("Listed Business Owners & Studios", style = MaterialTheme.typography.titleLarge)
        }

        when (workspacesState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(workspacesState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val list = workspacesState.data
                if (list.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No public studios listed yet. Ask an Owner for their Workspace Code (e.g. CP4829) above to connect directly.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(list, key = { it.workspaceCode }) { ws ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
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
                                    Text(
                                        text = ws.businessName,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = ws.budgetRange,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (ws.serviceOffering.isNotBlank()) {
                                    Text(
                                        text = ws.serviceOffering,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Code: ${ws.workspaceCode}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Button(
                                        onClick = { selectedWorkspace = ws },
                                        modifier = Modifier.testTag("request_project_${ws.workspaceCode}")
                                    ) {
                                        Text("Send Project Brief")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewProjectRequestSheet(
    workspace: WorkspaceListing?,
    initialCode: String,
    profile: BusinessProfile?,
    prefilledBrief: String,
    onDismiss: () -> Unit,
    onSubmit: (
        code: String,
        clientName: String,
        company: String,
        projectTitle: String,
        dealValue: Long,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var code by remember(workspace, initialCode) { mutableStateOf(workspace?.workspaceCode ?: initialCode) }
    var clientName by remember(profile) { mutableStateOf(profile?.businessName ?: "") }
    var company by remember(profile) { mutableStateOf(profile?.targetAudience ?: "") }
    var projectTitle by remember(profile) {
        mutableStateOf(profile?.serviceOffering?.take(80) ?: "")
    }
    var budgetText by remember { mutableStateOf("10000") }
    var notes by remember(prefilledBrief) { mutableStateOf(prefilledBrief) }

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
            Text(
                text = if (workspace != null) "Request Project with ${workspace.businessName}" else "Connect to Owner Studio",
                style = MaterialTheme.typography.headlineSmall
            )
            if (workspace == null) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(16) },
                    label = { Text("Owner Workspace Code *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it.take(100) },
                    label = { Text("Your Name *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("request_client_name_input")
                )
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it.take(100) },
                    label = { Text("Business / City") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = projectTitle,
                    onValueChange = { projectTitle = it.take(120) },
                    label = { Text("Project Title *") },
                    placeholder = { Text("e.g., Landing Page + Booking") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f).testTag("request_project_title_input")
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { raw -> budgetText = raw.filter { it.isDigit() }.take(7) },
                    label = { Text("Budget (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.75f).testTag("request_budget_input")
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1000) },
                label = { Text("Project Brief & Goals") },
                placeholder = { Text("Share what you need, timeline, and goals...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("request_notes_input")
            )
            Button(
                onClick = {
                    val value = budgetText.toLongOrNull() ?: 10000L
                    onSubmit(code, clientName, company, projectTitle, value, notes)
                },
                enabled = projectTitle.isNotBlank() && clientName.isNotBlank() && code.trim().length >= 4,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_project_request_button")
            ) {
                Text("Send Project Request & Start Chat")
            }
        }
    }
}
