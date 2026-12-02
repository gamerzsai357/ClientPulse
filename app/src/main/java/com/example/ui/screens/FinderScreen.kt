package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccountType
import com.example.model.AiTaskState
import com.example.model.BusinessProfile
import com.example.model.ClientDiscoveryPlan
import com.example.model.ClientScopeResearchPlan
import com.example.model.ColdPitchScript
import com.example.model.UiState
import com.example.ui.components.ChannelBadge
import com.example.util.IntentDispatchHelper

@Composable
fun FinderScreen(
    isSignedIn: Boolean,
    profileState: UiState<BusinessProfile?>?,
    selectedRole: AccountType,
    initialService: String = "",
    initialMarket: String = "",
    initialClientNeed: String = "",
    initialClientCity: String = "",
    discoveryState: AiTaskState<ClientDiscoveryPlan>,
    clientScopeState: AiTaskState<ClientScopeResearchPlan>,
    onRoleSelected: (AccountType) -> Unit = {},
    onInputsChanged: (String, String) -> Unit = { _, _ -> },
    onClientInputsChanged: (String, String) -> Unit = { _, _ -> },
    onDiscover: (service: String, market: String, budget: String) -> Unit,
    onDiscoverClientScope: (need: String, city: String, budget: String) -> Unit = { _, _, _ -> },
    onCaptureLead: (niche: String) -> Unit,
    onSaveScriptAsSequence: (ColdPitchScript, String) -> Unit,
    onStartProjectWithBrief: (brief: String) -> Unit = {},
    onOpenAuth: (mode: AuthMode, role: AccountType, reason: String?) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data

    var serviceOffering by remember { mutableStateOf(initialService) }
    var targetMarket by remember { mutableStateOf(initialMarket) }
    var idealBudget by remember { mutableStateOf("₹5,000 - ₹15,000") }

    var clientNeed by remember { mutableStateOf(initialClientNeed) }
    var clientCity by remember { mutableStateOf(initialClientCity) }
    var clientBudget by remember { mutableStateOf("₹5,000 - ₹15,000") }

    LaunchedEffect(profile) {
        if (profile != null) {
            if (profile.resolvedAccountType() == AccountType.OWNER) {
                if (serviceOffering.isBlank() && profile.serviceOffering.isNotBlank()) {
                    serviceOffering = profile.serviceOffering
                }
                if (targetMarket.isBlank() && profile.targetAudience.isNotBlank()) {
                    targetMarket = profile.targetAudience
                }
            } else {
                if (clientNeed.isBlank() && profile.serviceOffering.isNotBlank()) {
                    clientNeed = profile.serviceOffering
                }
                if (clientCity.isBlank() && profile.targetAudience.isNotBlank()) {
                    clientCity = profile.targetAudience
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (selectedRole == AccountType.OWNER) "AI Client Research" else "AI Project & Budget Planner",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = if (selectedRole == AccountType.OWNER) {
                        "Find ready-to-buy niches, launch live local & web lead searches, and craft cold scripts in ₹5,000–₹15,000."
                    } else {
                        "Explore realistic deliverables, timelines, and project briefs for ₹5,000–₹15,000 before contacting an owner."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    AccountType.OWNER to "For Owners",
                    AccountType.CLIENT to "For Clients"
                )
                options.forEachIndexed { index, (role, label) ->
                    SegmentedButton(
                        selected = selectedRole == role,
                        onClick = { onRoleSelected(role) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        modifier = Modifier.testTag("research_role_${role.name.lowercase()}")
                    ) {
                        Text(label)
                    }
                }
            }
        }

        if (!isSignedIn) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Free Research Mode — no sign-in needed",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = if (selectedRole == AccountType.OWNER) {
                                "Research niches and run live searches freely. Sign in or sign up when you want to save leads or automate outreach."
                            } else {
                                "Scope packages and draft your brief freely. Sign in or sign up when you are ready to connect and chat with an owner."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenAuth(AuthMode.SIGN_IN, selectedRole, null) },
                                modifier = Modifier.weight(1f).testTag("guest_sign_in_button")
                            ) {
                                Text("Sign In")
                            }
                            Button(
                                onClick = { onOpenAuth(AuthMode.SIGN_UP, selectedRole, null) },
                                modifier = Modifier.weight(1f).testTag("guest_sign_up_button")
                            ) {
                                Text("Sign Up")
                            }
                        }
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_finder_banner),
                    contentDescription = "ClientPulse AI research banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (selectedRole == AccountType.OWNER) {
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
                        OutlinedTextField(
                            value = serviceOffering,
                            onValueChange = {
                                serviceOffering = it.take(250)
                                onInputsChanged(serviceOffering, targetMarket)
                            },
                            label = { Text("What service do you offer?") },
                            placeholder = { Text("e.g., Website redesign & WhatsApp booking automation") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("finder_service_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = targetMarket,
                                onValueChange = {
                                    targetMarket = it.take(150)
                                    onInputsChanged(serviceOffering, targetMarket)
                                },
                                label = { Text("City / Market") },
                                placeholder = { Text("Bengaluru / India") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("finder_market_input")
                            )
                            OutlinedTextField(
                                value = idealBudget,
                                onValueChange = { idealBudget = it.take(60) },
                                label = { Text("Ideal Deal Size") },
                                singleLine = true,
                                modifier = Modifier.weight(0.9f).testTag("finder_budget_input")
                            )
                        }
                        Button(
                            onClick = { onDiscover(serviceOffering, targetMarket, idealBudget) },
                            enabled = discoveryState !is AiTaskState.Loading && serviceOffering.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("finder_generate_button")
                        ) {
                            if (discoveryState is AiTaskState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Researching High-Intent Niches...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Discover Target Niches & Scripts")
                            }
                        }
                    }
                }
            }

            when (discoveryState) {
                is AiTaskState.Idle -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Describe your offer above and tap Discover. Gemini will return 3 high-converting niches in ₹5,000–₹15,000 with live Google & Maps search launchers plus 3 outreach scripts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is AiTaskState.Loading -> Unit
                is AiTaskState.Error -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = discoveryState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is AiTaskState.Success -> {
                    val plan = discoveryState.data

                    if (plan.positioningHook.isNotBlank()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "WINNING POSITIONING HOOK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = plan.positioningHook,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("Target Niches & Live Prospect Search", style = MaterialTheme.typography.titleLarge)
                    }

                    items(plan.targetNiches) { niche ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = niche.nicheName,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = niche.estimatedBudget,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Why now: ${niche.whyNow}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Pain point: ${niche.painPoint}",
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            IntentDispatchHelper.openWebSearch(context, niche.googleSearchQuery, mapsSearch = false)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Web Search")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            IntentDispatchHelper.openWebSearch(context, niche.mapsSearchQuery, mapsSearch = true)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Maps Leads")
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (isSignedIn) {
                                            onCaptureLead(niche.nicheName)
                                        } else {
                                            onOpenAuth(
                                                AuthMode.SIGN_UP,
                                                AccountType.OWNER,
                                                "Sign in or sign up as an Owner to save \"${niche.nicheName}\" leads to your CRM."
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("capture_lead_button")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isSignedIn) "Add Found Lead to CRM" else "Sign Up / In to Save Lead")
                                }
                            }
                        }
                    }

                    item {
                        Text("Ready-to-Automate Outreach Scripts", style = MaterialTheme.typography.titleLarge)
                    }

                    items(plan.pitchScripts) { script ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = script.angleName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChannelBadge(channel = script.channel)
                                }
                                if (script.subject.isNotBlank()) {
                                    Text(
                                        text = "Subject: ${script.subject}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = script.bodyTemplate,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextButton(
                                        onClick = {
                                            IntentDispatchHelper.copyToClipboard(
                                                context,
                                                "Outreach script",
                                                if (script.subject.isNotBlank()) "${script.subject}\n\n${script.bodyTemplate}" else script.bodyTemplate
                                            )
                                        }
                                    ) {
                                        Text("Copy")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (isSignedIn) {
                                                val firstNiche = plan.targetNiches.firstOrNull()?.nicheName ?: targetMarket
                                                onSaveScriptAsSequence(script, firstNiche)
                                            } else {
                                                onOpenAuth(
                                                    AuthMode.SIGN_UP,
                                                    AccountType.OWNER,
                                                    "Sign in or sign up as an Owner to automate \"${script.angleName}\"."
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f).testTag("save_script_sequence_button")
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isSignedIn) "Save as Sequence" else "Sign In to Automate")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // CLIENT RESEARCH MODE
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
                        OutlinedTextField(
                            value = clientNeed,
                            onValueChange = {
                                clientNeed = it.take(250)
                                onClientInputsChanged(clientNeed, clientCity)
                            },
                            label = { Text("What project do you need help with?") },
                            placeholder = { Text("e.g., Redesign my bakery website with WhatsApp orders") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("client_research_need_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = clientCity,
                                onValueChange = {
                                    clientCity = it.take(150)
                                    onClientInputsChanged(clientNeed, clientCity)
                                },
                                label = { Text("Business / City") },
                                placeholder = { Text("Mumbai / Retail") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("client_research_city_input")
                            )
                            OutlinedTextField(
                                value = clientBudget,
                                onValueChange = { clientBudget = it.take(60) },
                                label = { Text("Target Budget") },
                                singleLine = true,
                                modifier = Modifier.weight(0.9f).testTag("client_research_budget_input")
                            )
                        }
                        Button(
                            onClick = { onDiscoverClientScope(clientNeed, clientCity, clientBudget) },
                            enabled = clientScopeState !is AiTaskState.Loading && clientNeed.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("client_research_generate_button")
                        ) {
                            if (clientScopeState is AiTaskState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Planning Packages & Brief...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Research Packages & Draft Brief")
                            }
                        }
                    }
                }
            }

            when (clientScopeState) {
                is AiTaskState.Idle -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Tell us what you want built and your ₹5,000–₹15,000 budget. Gemini will map out realistic service tiers, questions to ask an owner, and a ready-to-send brief.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is AiTaskState.Loading -> Unit
                is AiTaskState.Error -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = clientScopeState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is AiTaskState.Success -> {
                    val scopePlan = clientScopeState.data

                    if (scopePlan.summary.isNotBlank()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "WHAT YOU CAN EXPECT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = scopePlan.summary,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("Recommended Package Tiers (₹)", style = MaterialTheme.typography.titleLarge)
                    }

                    items(scopePlan.recommendedPackages) { pkg ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pkg.packageName,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = pkg.priceInr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(pkg.deliverables, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Turnaround: ${pkg.timeline}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (scopePlan.scopeChecklist.isNotEmpty() || scopePlan.questionsToAskOwner.isNotEmpty()) {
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
                                    if (scopePlan.scopeChecklist.isNotEmpty()) {
                                        Text("Prep Checklist Before Hiring", style = MaterialTheme.typography.titleMedium)
                                        scopePlan.scopeChecklist.forEach { itemText ->
                                            Row(verticalAlignment = Alignment.Top) {
                                                Icon(
                                                    Icons.Rounded.CheckCircleOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(itemText, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                    if (scopePlan.questionsToAskOwner.isNotEmpty()) {
                                        Text("Smart Questions to Ask Owners", style = MaterialTheme.typography.titleMedium)
                                        scopePlan.questionsToAskOwner.forEach { qText ->
                                            Row(verticalAlignment = Alignment.Top) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.HelpOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(qText, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (scopePlan.readyProjectBrief.isNotBlank()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Ready-to-Send Project Brief", style = MaterialTheme.typography.titleMedium)
                                    Text(scopePlan.readyProjectBrief, style = MaterialTheme.typography.bodyMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TextButton(
                                            onClick = {
                                                IntentDispatchHelper.copyToClipboard(
                                                    context,
                                                    "Project brief",
                                                    scopePlan.readyProjectBrief
                                                )
                                            }
                                        ) {
                                            Text("Copy Brief")
                                        }
                                        Button(
                                            onClick = {
                                                if (isSignedIn) {
                                                    onStartProjectWithBrief(scopePlan.readyProjectBrief)
                                                } else {
                                                    onOpenAuth(
                                                        AuthMode.SIGN_UP,
                                                        AccountType.CLIENT,
                                                        "Sign in or sign up as a Client to send this brief directly to an Owner."
                                                    )
                                                }
                                            },
                                            modifier = Modifier.weight(1f).testTag("send_brief_to_owner_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isSignedIn) "Send to an Owner" else "Sign Up / In to Connect")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}
