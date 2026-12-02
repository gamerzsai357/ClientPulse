package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivityLog
import com.example.model.BusinessProfile
import com.example.model.Client
import com.example.model.Engagement
import com.example.model.OutreachSequence
import com.example.model.PipelineStage
import com.example.model.UiState
import com.example.ui.components.ClientAvatar
import com.example.ui.components.StageBadge
import com.example.util.IntentDispatchHelper
import com.example.util.TemplatePersonalizer

@Composable
fun PulseDashboardScreen(
    profileState: UiState<BusinessProfile?>,
    fallbackWorkspaceCode: String,
    clientsState: UiState<List<Client>>,
    engagementsState: UiState<List<Engagement>>,
    sequencesState: UiState<List<OutreachSequence>>,
    activitiesState: UiState<List<ActivityLog>>,
    onEditProfile: () -> Unit,
    onOpenFinder: () -> Unit,
    onAddClient: () -> Unit,
    onOpenClient: (String) -> Unit,
    onOpenEngagement: (String) -> Unit,
    onLaunchOutreach: (Client) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val nowMs = System.currentTimeMillis()
    val profile = (profileState as? UiState.Success)?.data
    val sequences = (sequencesState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()
    val engagements = (engagementsState as? UiState.Success)?.data.orEmpty()
    val workspaceCode = profile?.workspaceCode?.takeIf { it.isNotBlank() } ?: fallbackWorkspaceCode

    when (clientsState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = clientsState.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        is UiState.Success -> {
            val clients = clientsState.data
            val activePipelineValue = clients
                .filter { it.pipelineStage() !in setOf(PipelineStage.WON, PipelineStage.LOST) }
                .sumOf { it.dealValue } +
                engagements
                    .filter { it.pipelineStage() !in setOf(PipelineStage.WON, PipelineStage.LOST) }
                    .sumOf { it.dealValue }
            val wonValue = clients
                .filter { it.pipelineStage() == PipelineStage.WON }
                .sumOf { it.dealValue } +
                engagements
                    .filter { it.pipelineStage() == PipelineStage.WON }
                    .sumOf { it.dealValue }
            val activeLeadsCount = clients.count {
                it.pipelineStage() in setOf(PipelineStage.LEAD, PipelineStage.CONTACTED, PipelineStage.PROPOSAL)
            } + engagements.count {
                it.pipelineStage() in setOf(PipelineStage.LEAD, PipelineStage.CONTACTED, PipelineStage.PROPOSAL)
            }
            val queuedFollowUps = clients
                .filter { it.automationActive && it.sequenceId.isNotBlank() }
                .sortedBy { it.nextFollowUpEpochMs }
            val dueNowCount = queuedFollowUps.count { it.nextFollowUpEpochMs <= nowMs + 86_400_000L }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.businessName?.takeIf { it.isNotBlank() } ?: "ClientPulse",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Owner CRM, Automated Outreach & Client Portal",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onEditProfile,
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BusinessCenter,
                                    contentDescription = "Business Profile & Role"
                                )
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out"
                                )
                            }
                        }
                    }
                }

                // Business Profile Setup Prompt if incomplete
                if (profile == null || profile.serviceOffering.isBlank()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Publish your studio & outreach profile",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Set up your offer so AI tailors pitches and Clients can find your Workspace Code ($workspaceCode).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = onEditProfile,
                                    modifier = Modifier.testTag("setup_profile_cta")
                                ) {
                                    Text("Set Up")
                                }
                            }
                        }
                    }
                }

                // Shareable Client Portal Code Banner
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CLIENT PORTAL CODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "$workspaceCode · Share with clients to receive briefs & chat",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        IntentDispatchHelper.copyToClipboard(context, "Workspace code", workspaceCode)
                                    },
                                    modifier = Modifier.testTag("copy_workspace_code_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy workspace code")
                                }
                                IconButton(
                                    onClick = {
                                        IntentDispatchHelper.shareMessage(
                                            context,
                                            "Connect with ${profile?.businessName?.ifBlank { "me" } ?: "me"} on ClientPulse",
                                            "Use Workspace Code $workspaceCode in ClientPulse to send a project brief (₹5,000–₹15,000) and chat directly."
                                        )
                                    },
                                    modifier = Modifier.testTag("share_workspace_code_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share workspace code")
                                }
                            }
                        }
                    }
                }

                // 2x2 KPI Strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard(
                                label = "ACTIVE PIPELINE",
                                value = TemplatePersonalizer.formatCurrency(activePipelineValue),
                                sublabel = "$activeLeadsCount open deals",
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                label = "DUE OUTREACH",
                                value = dueNowCount.toString(),
                                sublabel = "${queuedFollowUps.size} enrolled",
                                highlight = dueNowCount > 0,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard(
                                label = "WON REVENUE",
                                value = TemplatePersonalizer.formatCurrency(wonValue),
                                sublabel = "${clients.count { it.pipelineStage() == PipelineStage.WON } + engagements.count { it.pipelineStage() == PipelineStage.WON }} closed won",
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                label = "CLIENT INQUIRIES",
                                value = engagements.size.toString(),
                                sublabel = "${sequences.count { it.active }} active cadences",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Shared Client Portal Inquiries
                if (engagements.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Chat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Client Portal Inquiries & Chats",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                    items(engagements, key = { "eng_${it.id}" }) { eng ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEngagement(eng.id) }
                                .testTag("owner_engagement_card_${eng.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClientAvatar(name = eng.clientName, stage = eng.pipelineStage())
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = eng.projectTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${eng.clientName} · ${TemplatePersonalizer.formatCurrency(eng.dealValue)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StageBadge(stage = eng.pipelineStage())
                            }
                        }
                    }
                }

                // Automated Outreach Queue Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Automated Outreach Queue",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        TextButton(
                            onClick = onOpenFinder,
                            modifier = Modifier.testTag("dashboard_find_clients_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Find Leads")
                        }
                    }
                }

                if (clients.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_pipeline),
                                    contentDescription = "Organized empty CRM pipeline desk",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                )
                                Text(
                                    text = "Your client pipeline is ready",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Use AI Prospect Discovery to uncover target niches & cold scripts, or add your first client manually.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onOpenFinder,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Find Clients")
                                    }
                                    Button(
                                        onClick = onAddClient,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add Client")
                                    }
                                }
                            }
                        }
                    }
                } else if (queuedFollowUps.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No follow-ups queued yet",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Open any client and enroll them in an automated sequence so follow-up steps appear here right on time.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(queuedFollowUps, key = { it.id }) { client ->
                        val seq = sequences.firstOrNull { it.id == client.sequenceId }
                        val stepNumber = (client.sequenceStep + 1).toInt()
                        val totalSteps = seq?.steps?.size ?: stepNumber
                        val dueLabel = TemplatePersonalizer.formatRelativeDue(client.nextFollowUpEpochMs, nowMs)
                        val isDue = client.nextFollowUpEpochMs <= nowMs + 86_400_000L

                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isDue) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenClient(client.id) }
                                .testTag("queue_client_card_${client.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClientAvatar(name = client.name, stage = client.pipelineStage())
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = client.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${client.sequenceName.ifBlank { "Sequence" }} · Step $stepNumber/$totalSteps",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = if (isDue) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = dueLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isDue) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        StageBadge(stage = client.pipelineStage())
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { onLaunchOutreach(client) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("queue_send_button_${client.id}")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send outreach",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Send")
                                }
                            }
                        }
                    }
                }

                // Recent Activity Strip
                if (activities.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Recent Touchpoints",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                    items(activities.take(5), key = { it.id }) { act ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenClient(act.clientId) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = act.activityType().label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = act.clientName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = act.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    sublabel: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
