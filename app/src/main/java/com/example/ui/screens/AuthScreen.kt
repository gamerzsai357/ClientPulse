package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.firebase.GoogleSignInButton
import com.example.model.AccountType

enum class AuthMode(val label: String) {
    SIGN_IN("Sign In"),
    SIGN_UP("Sign Up")
}

data class PendingSignUpProfile(
    val accountType: AccountType,
    val businessName: String,
    val serviceOffering: String,
    val targetAudience: String
)

@Composable
fun AuthScreen(
    initialMode: AuthMode = AuthMode.SIGN_IN,
    initialRole: AccountType = AccountType.OWNER,
    prefillService: String = "",
    prefillMarket: String = "",
    reasonMessage: String? = null,
    onBackToResearch: (() -> Unit)? = null,
    onSignUpProfilePrepared: (PendingSignUpProfile) -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var selectedRole by remember(initialRole) { mutableStateOf(initialRole) }
    var authError by remember { mutableStateOf<String?>(null) }
    var businessName by remember { mutableStateOf("") }
    var serviceOffering by remember(prefillService) { mutableStateOf(prefillService) }
    var targetAudience by remember(prefillMarket) { mutableStateOf(prefillMarket) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBackToResearch != null) {
                        TextButton(
                            onClick = onBackToResearch,
                            modifier = Modifier.testTag("auth_back_to_research_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to research",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Back to Research")
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "CLIENTPULSE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_auth_hero),
                    contentDescription = "ClientPulse workspace network illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(MaterialTheme.shapes.large)
                )

                // Sign In / Sign Up Switcher
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AuthMode.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = mode == option,
                            onClick = {
                                mode = option
                                authError = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AuthMode.entries.size
                            ),
                            modifier = Modifier.testTag("auth_mode_${option.name.lowercase()}")
                        ) {
                            Text(option.label)
                        }
                    }
                }

                if (!reasonMessage.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = reasonMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (mode == AuthMode.SIGN_IN) {
                    Text(
                        text = "Sign in to ClientPulse",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Access your Owner CRM & automated outreach or your Client project portal and 2-way chat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FeatureHighlightRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "For Business Owners & Freelancers",
                            subtitle = "AI client discovery (₹5k–₹15k), automated follow-ups, and a shareable workspace code."
                        )
                        FeatureHighlightRow(
                            icon = Icons.Rounded.Hub,
                            title = "For Clients",
                            subtitle = "Connect with service owners, track project milestones, approve proposals, and chat live."
                        )
                        FeatureHighlightRow(
                            icon = Icons.AutoMirrored.Rounded.ScheduleSend,
                            title = "Real-Time Deal Collaboration",
                            subtitle = "Keep proposals, briefs, and 2-way updates synced securely across Owner & Client."
                        )
                    }
                } else {
                    Text(
                        text = "Create your ClientPulse account",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Choose your workspace role — you can switch roles anytime from your profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AccountType.entries.forEachIndexed { index, role ->
                            SegmentedButton(
                                selected = selectedRole == role,
                                onClick = { selectedRole = role },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = AccountType.entries.size
                                ),
                                modifier = Modifier.testTag("signup_role_${role.name.lowercase()}")
                            ) {
                                Text(role.shortLabel)
                            }
                        }
                    }

                    val isOwner = selectedRole == AccountType.OWNER
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it.take(80) },
                        label = { Text(if (isOwner) "Your Business / Studio Name" else "Your Name or Company") },
                        placeholder = { Text(if (isOwner) "e.g., Studio Aarav" else "e.g., SpiceCraft Foods") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("signup_business_input")
                    )
                    OutlinedTextField(
                        value = serviceOffering,
                        onValueChange = { serviceOffering = it.take(250) },
                        label = { Text(if (isOwner) "Core Service / Offer (₹5k–₹15k)" else "What service do you need?") },
                        placeholder = {
                            Text(
                                if (isOwner) "e.g., Landing pages & WhatsApp funnels"
                                else "e.g., Product website & local SEO setup"
                            )
                        },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("signup_service_input")
                    )
                    OutlinedTextField(
                        value = targetAudience,
                        onValueChange = { targetAudience = it.take(200) },
                        label = { Text(if (isOwner) "Target Clients / City" else "Your City / Industry") },
                        placeholder = { Text(if (isOwner) "e.g., Dental clinics in Pune" else "e.g., D2C snacks in Bengaluru") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("signup_audience_input")
                    )
                }
            }

            Column(
                modifier = Modifier.padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!authError.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = authError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                GoogleSignInButton(
                    buttonText = if (mode == AuthMode.SIGN_IN) {
                        "Sign in with Google"
                    } else {
                        "Sign up as ${selectedRole.shortLabel} with Google"
                    },
                    onAuthSuccess = {
                        authError = null
                        if (mode == AuthMode.SIGN_UP) {
                            onSignUpProfilePrepared(
                                PendingSignUpProfile(
                                    accountType = selectedRole,
                                    businessName = businessName,
                                    serviceOffering = serviceOffering,
                                    targetAudience = targetAudience
                                )
                            )
                        }
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        authError = msg
                    }
                )

                Text(
                    text = "Uses secure Google Account authentication for instant sign-in and sign-up.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
