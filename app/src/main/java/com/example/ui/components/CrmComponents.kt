package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountType
import com.example.model.ActivityType
import com.example.model.AiTaskState
import com.example.model.BusinessProfile
import com.example.model.Client
import com.example.model.GeneratedMessageDraft
import com.example.model.OutreachChannel
import com.example.model.OutreachSequence
import com.example.model.PipelineStage
import com.example.ui.theme.AmberSoftContainer
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoSoftContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoseSoftContainer
import com.example.util.IntentDispatchHelper
import com.example.util.TemplatePersonalizer

@Composable
fun StageBadge(stage: PipelineStage, modifier: Modifier = Modifier) {
    val (bg, fg) = when (stage) {
        PipelineStage.LEAD -> IndigoSoftContainer to IndigoAccent
        PipelineStage.CONTACTED -> AmberSoftContainer to AmberWarm
        PipelineStage.PROPOSAL -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
        PipelineStage.WON -> EmeraldSoftContainer to EmeraldPrimary
        PipelineStage.LOST -> RoseSoftContainer to RoseError
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = stage.label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ChannelBadge(channel: OutreachChannel, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = channel.label,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ClientAvatar(name: String, stage: PipelineStage, modifier: Modifier = Modifier) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "C" }
    val bg = when (stage) {
        PipelineStage.WON -> MaterialTheme.colorScheme.primaryContainer
        PipelineStage.PROPOSAL -> MaterialTheme.colorScheme.secondaryContainer
        PipelineStage.CONTACTED -> MaterialTheme.colorScheme.tertiaryContainer
        PipelineStage.LOST -> MaterialTheme.colorScheme.errorContainer
        PipelineStage.LEAD -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when (stage) {
        PipelineStage.WON -> MaterialTheme.colorScheme.onPrimaryContainer
        PipelineStage.PROPOSAL -> MaterialTheme.colorScheme.onSecondaryContainer
        PipelineStage.CONTACTED -> MaterialTheme.colorScheme.onTertiaryContainer
        PipelineStage.LOST -> MaterialTheme.colorScheme.onErrorContainer
        PipelineStage.LEAD -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg)
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessProfileSheet(
    profile: BusinessProfile?,
    fallbackWorkspaceCode: String,
    onDismiss: () -> Unit,
    onSave: (
        accountType: AccountType,
        businessName: String,
        serviceOffering: String,
        targetAudience: String,
        defaultSignature: String,
        publishWorkspace: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var accountType by remember(profile) {
        mutableStateOf(profile?.resolvedAccountType() ?: AccountType.OWNER)
    }
    var businessName by remember(profile) { mutableStateOf(profile?.businessName ?: "") }
    var serviceOffering by remember(profile) { mutableStateOf(profile?.serviceOffering ?: "") }
    var targetAudience by remember(profile) { mutableStateOf(profile?.targetAudience ?: "") }
    var defaultSignature by remember(profile) { mutableStateOf(profile?.defaultSignature ?: "") }
    var publishWorkspace by remember(profile) { mutableStateOf(true) }
    val workspaceCode = profile?.workspaceCode?.takeIf { it.isNotBlank() } ?: fallbackWorkspaceCode

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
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
            Text("Account & Workspace Profile", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Switch between Owner CRM and Client Portal anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AccountType.entries.forEachIndexed { index, role ->
                    SegmentedButton(
                        selected = accountType == role,
                        onClick = { accountType = role },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = AccountType.entries.size
                        ),
                        modifier = Modifier.testTag("profile_role_${role.name.lowercase()}")
                    ) {
                        Text(role.shortLabel)
                    }
                }
            }

            if (accountType == AccountType.OWNER) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "SHAREABLE CLIENT WORKSPACE CODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    workspaceCode,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        IntentDispatchHelper.copyToClipboard(context, "Workspace code", workspaceCode)
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy workspace code")
                                }
                                IconButton(
                                    onClick = {
                                        IntentDispatchHelper.shareMessage(
                                            context,
                                            "Connect with ${businessName.ifBlank { "my studio" }} on ClientPulse",
                                            "Use my ClientPulse Workspace Code $workspaceCode to send a project brief (₹5,000 - ₹15,000) and chat directly!"
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share workspace code")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "List my studio in Client Directory",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Switch(
                                checked = publishWorkspace,
                                onCheckedChange = { publishWorkspace = it },
                                modifier = Modifier.testTag("profile_publish_workspace_switch")
                            )
                        }
                    }
                }
            }

            val isOwner = accountType == AccountType.OWNER
            OutlinedTextField(
                value = businessName,
                onValueChange = { businessName = it.take(80) },
                label = { Text(if (isOwner) "Your Business / Studio Name" else "Your Name or Company") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("profile_business_name_input")
            )
            OutlinedTextField(
                value = serviceOffering,
                onValueChange = { serviceOffering = it.take(250) },
                label = { Text(if (isOwner) "Core Service / Offer (₹5k–₹15k)" else "What service are you looking for?") },
                placeholder = {
                    Text(
                        if (isOwner) "e.g., High-converting landing pages & SEO"
                        else "e.g., E-commerce website & WhatsApp catalog"
                    )
                },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("profile_service_input")
            )
            OutlinedTextField(
                value = targetAudience,
                onValueChange = { targetAudience = it.take(200) },
                label = { Text(if (isOwner) "Ideal Clients / City" else "Your City / Industry") },
                placeholder = { Text(if (isOwner) "e.g., Boutique clinics in India" else "e.g., Retail bakery in Pune") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("profile_audience_input")
            )
            if (isOwner) {
                OutlinedTextField(
                    value = defaultSignature,
                    onValueChange = { defaultSignature = it.take(120) },
                    label = { Text("Default Message Signature") },
                    placeholder = { Text("e.g., Best, Aarav — Studio Aarav") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("profile_signature_input")
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    onSave(accountType, businessName, serviceOffering, targetAudience, defaultSignature, publishWorkspace)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_profile_button")
            ) {
                Text(if (isOwner) "Save Owner Profile" else "Save Client Profile")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditClientSheet(
    existingClient: Client?,
    initialNiche: String = "",
    sequences: List<OutreachSequence>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        company: String,
        email: String,
        phone: String,
        niche: String,
        stage: PipelineStage,
        dealValue: Long,
        notes: String,
        sequence: OutreachSequence?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existingClient) { mutableStateOf(existingClient?.name ?: "") }
    var company by remember(existingClient) { mutableStateOf(existingClient?.company ?: "") }
    var email by remember(existingClient) { mutableStateOf(existingClient?.email ?: "") }
    var phone by remember(existingClient) { mutableStateOf(existingClient?.phone ?: "") }
    var niche by remember(existingClient, initialNiche) {
        mutableStateOf(existingClient?.niche ?: initialNiche)
    }
    var stage by remember(existingClient) {
        mutableStateOf(existingClient?.pipelineStage() ?: PipelineStage.LEAD)
    }
    var dealValueText by remember(existingClient) {
        mutableStateOf(if ((existingClient?.dealValue ?: 0L) > 0L) existingClient!!.dealValue.toString() else "10000")
    }
    var notes by remember(existingClient) { mutableStateOf(existingClient?.notes ?: "") }
    var selectedSeq by remember(existingClient, sequences) {
        mutableStateOf(sequences.firstOrNull { it.id == existingClient?.sequenceId })
    }
    var seqDropdownExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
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
                text = if (existingClient == null) "Add New Client Lead" else "Edit Client",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(100) },
                label = { Text("Contact Name *") },
                singleLine = true,
                isError = name.isBlank(),
                modifier = Modifier.fillMaxWidth().testTag("client_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it.take(100) },
                    label = { Text("Company") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("client_company_input")
                )
                OutlinedTextField(
                    value = dealValueText,
                    onValueChange = { raw -> dealValueText = raw.filter { it.isDigit() }.take(8) },
                    label = { Text("Deal (₹)") },
                    placeholder = { Text("10000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.75f).testTag("client_value_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(120) },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.weight(1f).testTag("client_email_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(40) },
                    label = { Text("Phone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f).testTag("client_phone_input")
                )
            }
            OutlinedTextField(
                value = niche,
                onValueChange = { niche = it.take(80) },
                label = { Text("Industry / Niche") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("client_niche_input")
            )

            Text("Pipeline Stage", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PipelineStage.entries.forEach { option ->
                    FilterChip(
                        selected = stage == option,
                        onClick = { stage = option },
                        label = { Text(option.label) }
                    )
                }
            }

            ExposedDropdownMenuBox(
                expanded = seqDropdownExpanded,
                onExpandedChange = { seqDropdownExpanded = !seqDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = selectedSeq?.title ?: "None (Manual follow-up)",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Automated Outreach Sequence") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = seqDropdownExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = seqDropdownExpanded,
                    onDismissRequest = { seqDropdownExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("None (Manual follow-up)") },
                        onClick = {
                            selectedSeq = null
                            seqDropdownExpanded = false
                        }
                    )
                    sequences.filter { it.active }.forEach { seq ->
                        DropdownMenuItem(
                            text = { Text("${seq.title} (${seq.steps.size} steps)") },
                            onClick = {
                                selectedSeq = seq
                                seqDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(1000) },
                label = { Text("Context & Discovery Notes") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("client_notes_input")
            )

            Button(
                onClick = {
                    val value = dealValueText.toLongOrNull() ?: 0L
                    onSave(name, company, email, phone, niche, stage, value, notes, selectedSeq)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_client_button")
            ) {
                Text(if (existingClient == null) "Save Client" else "Update Client")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutreachDispatchSheet(
    client: Client,
    sequence: OutreachSequence?,
    profile: BusinessProfile?,
    aiState: AiTaskState<GeneratedMessageDraft>,
    onPolishWithAi: (String, OutreachChannel) -> Unit,
    onResetAiState: () -> Unit,
    onDispatchCompleted: (ActivityType, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val stepIndex = client.sequenceStep.toInt().coerceAtLeast(0)
    val currentStep = sequence?.steps?.getOrNull(stepIndex)
    val initialSubject = remember(client.id, currentStep, profile) {
        if (currentStep != null) {
            TemplatePersonalizer.personalize(currentStep.subject, client, profile)
        } else {
            "Quick note for ${client.company.ifBlank { client.name }}"
        }
    }
    val initialBody = remember(client.id, currentStep, profile) {
        if (currentStep != null) {
            TemplatePersonalizer.personalize(currentStep.bodyTemplate, client, profile)
        } else {
            TemplatePersonalizer.personalize(
                "Hi {firstName}, wanted to follow up regarding {company}. Would love to share a quick idea around {myService}.",
                client,
                profile
            )
        }
    }

    var subject by remember { mutableStateOf(initialSubject) }
    var body by remember { mutableStateOf(initialBody) }

    LaunchedEffect(aiState) {
        if (aiState is AiTaskState.Success) {
            subject = aiState.data.subject.ifBlank { subject }
            body = aiState.data.body
            onResetAiState()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (sequence != null) "Step ${stepIndex + 1} of ${sequence.steps.size} · ${sequence.title}" else "Personalized Outreach",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "To: ${client.name}" + if (client.company.isNotBlank()) " (${client.company})" else "",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                IconButton(
                    onClick = { IntentDispatchHelper.copyToClipboard(context, "Message", "$subject\n\n$body") }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy message")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (aiState is AiTaskState.Loading) "Polishing with Gemini..." else "Tailor tone & hook with Gemini AI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    TextButton(
                        enabled = aiState !is AiTaskState.Loading,
                        onClick = {
                            val ch = currentStep?.outreachChannel() ?: OutreachChannel.EMAIL
                            onPolishWithAi(
                                "Write step ${stepIndex + 1} follow-up message based on: $body",
                                ch
                            )
                        },
                        modifier = Modifier.testTag("ai_polish_message_button")
                    ) {
                        if (aiState is AiTaskState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Polish")
                        }
                    }
                }
            }

            if (aiState is AiTaskState.Error) {
                Text(
                    text = aiState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject / Opening Line") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("dispatch_subject_input")
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Message Body") },
                minLines = 5,
                maxLines = 9,
                modifier = Modifier.fillMaxWidth().testTag("dispatch_body_input")
            )

            HorizontalDivider()
            Text("Send via Channel", style = MaterialTheme.typography.labelLarge)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        IntentDispatchHelper.openEmailComposer(context, client.email, subject, body)
                    },
                    enabled = client.email.isNotBlank(),
                    modifier = Modifier.weight(1f).testTag("dispatch_email_button")
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Email")
                }
                OutlinedButton(
                    onClick = {
                        IntentDispatchHelper.openSmsComposer(context, client.phone, body)
                    },
                    enabled = client.phone.isNotBlank(),
                    modifier = Modifier.weight(1f).testTag("dispatch_sms_button")
                ) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SMS")
                }
                OutlinedButton(
                    onClick = {
                        IntentDispatchHelper.shareMessage(context, subject, body)
                    },
                    modifier = Modifier.weight(1f).testTag("dispatch_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }

            Button(
                onClick = {
                    val type = when (currentStep?.outreachChannel()) {
                        OutreachChannel.SMS -> ActivityType.SMS
                        else -> ActivityType.EMAIL
                    }
                    val label = if (sequence != null) {
                        "Sent ${sequence.title} (Step ${stepIndex + 1}): ${subject.ifBlank { body.take(60) }}"
                    } else {
                        "Sent outreach: ${subject.ifBlank { body.take(60) }}"
                    }
                    onDispatchCompleted(type, label)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("mark_sent_advance_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (sequence != null) "Mark Sent & Schedule Next Step" else "Log Outreach Sent")
            }
        }
    }
}
