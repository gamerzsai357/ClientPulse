package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccountType(val label: String, val shortLabel: String) {
    OWNER("Business Owner / Freelancer", "Owner"),
    CLIENT("Client", "Client");

    companion object {
        fun fromRaw(raw: String?): AccountType =
            entries.firstOrNull { it.name == raw } ?: OWNER
    }
}

enum class PipelineStage(val label: String) {
    LEAD("Lead"),
    CONTACTED("Contacted"),
    PROPOSAL("Proposal"),
    WON("Won"),
    LOST("Lost");

    companion object {
        fun fromRaw(raw: String?): PipelineStage =
            entries.firstOrNull { it.name == raw } ?: LEAD
    }
}

enum class OutreachChannel(val label: String) {
    EMAIL("Email"),
    SMS("SMS"),
    MULTI("Multi-Channel");

    companion object {
        fun fromRaw(raw: String?): OutreachChannel =
            entries.firstOrNull { it.name == raw } ?: EMAIL
    }
}

enum class ActivityType(val label: String) {
    EMAIL("Email"),
    SMS("SMS"),
    CALL("Call"),
    NOTE("Note"),
    STAGE_CHANGE("Stage"),
    SEQUENCE("Sequence");

    companion object {
        fun fromRaw(raw: String?): ActivityType =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class BusinessProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountType: String = AccountType.OWNER.name,
    val businessName: String = "",
    val serviceOffering: String = "",
    val targetAudience: String = "",
    val defaultSignature: String = "",
    val workspaceCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedAccountType(): AccountType = AccountType.fromRaw(accountType)
}

@Keep
@IgnoreExtraProperties
data class WorkspaceListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val workspaceCode: String = "",
    val businessName: String = "",
    val serviceOffering: String = "",
    val budgetRange: String = "₹5,000 - ₹15,000",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Engagement(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val clientUid: String = "",
    val workspaceCode: String = "",
    val ownerBusinessName: String = "",
    val clientName: String = "",
    val clientCompany: String = "",
    val projectTitle: String = "",
    val stage: String = PipelineStage.LEAD.name,
    val dealValue: Long = 10000L,
    val notes: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun pipelineStage(): PipelineStage = PipelineStage.fromRaw(stage)
}

@Keep
@IgnoreExtraProperties
data class EngagementMessage(
    @DocumentId val id: String = "",
    val engagementId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = AccountType.CLIENT.name,
    val memberUids: List<String> = emptyList(),
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun role(): AccountType = AccountType.fromRaw(senderRole)
}

@Keep
@IgnoreExtraProperties
data class Client(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val company: String = "",
    val email: String = "",
    val phone: String = "",
    val niche: String = "",
    val stage: String = PipelineStage.LEAD.name,
    val dealValue: Long = 0L,
    val notes: String = "",
    val sequenceId: String = "",
    val sequenceName: String = "",
    val sequenceStep: Long = 0L,
    val automationActive: Boolean = false,
    val nextFollowUpEpochMs: Long = 0L,
    val lastContactedEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun pipelineStage(): PipelineStage = PipelineStage.fromRaw(stage)
}

@Keep
@IgnoreExtraProperties
data class SequenceStep(
    val stepOrder: Long = 0L,
    val delayDays: Long = 0L,
    val channel: String = OutreachChannel.EMAIL.name,
    val subject: String = "",
    val bodyTemplate: String = ""
) {
    fun outreachChannel(): OutreachChannel = OutreachChannel.fromRaw(channel)
}

@Keep
@IgnoreExtraProperties
data class OutreachSequence(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val channel: String = OutreachChannel.EMAIL.name,
    val targetNiche: String = "",
    val active: Boolean = true,
    val steps: List<SequenceStep> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun outreachChannel(): OutreachChannel = OutreachChannel.fromRaw(channel)
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val type: String = ActivityType.NOTE.name,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun activityType(): ActivityType = ActivityType.fromRaw(type)
}

// Structured Gemini AI models
data class TargetNicheSuggestion(
    val nicheName: String,
    val whyNow: String,
    val painPoint: String,
    val estimatedBudget: String,
    val googleSearchQuery: String,
    val mapsSearchQuery: String
)

data class ColdPitchScript(
    val angleName: String,
    val channel: OutreachChannel,
    val subject: String,
    val bodyTemplate: String
)

data class ClientDiscoveryPlan(
    val positioningHook: String,
    val targetNiches: List<TargetNicheSuggestion>,
    val pitchScripts: List<ColdPitchScript>
)

data class ClientPackageOption(
    val packageName: String,
    val priceInr: String,
    val deliverables: String,
    val timeline: String
)

data class ClientScopeResearchPlan(
    val summary: String,
    val recommendedPackages: List<ClientPackageOption>,
    val scopeChecklist: List<String>,
    val questionsToAskOwner: List<String>,
    val readyProjectBrief: String
)

data class GeneratedSequenceDraft(
    val title: String,
    val channel: OutreachChannel,
    val targetNiche: String,
    val steps: List<SequenceStep>
)

data class GeneratedMessageDraft(
    val subject: String,
    val body: String
)
