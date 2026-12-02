package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiOutreachRepository
import com.example.data.CrmRepository
import com.example.model.AccountType
import com.example.model.ActivityLog
import com.example.model.ActivityType
import com.example.model.AiTaskState
import com.example.model.BusinessProfile
import com.example.model.Client
import com.example.model.ColdPitchScript
import com.example.model.Engagement
import com.example.model.EngagementMessage
import com.example.model.GeneratedMessageDraft
import com.example.model.GeneratedSequenceDraft
import com.example.model.OutreachChannel
import com.example.model.OutreachSequence
import com.example.model.PipelineStage
import com.example.model.SequenceStep
import com.example.model.UiState
import com.example.model.WorkspaceListing
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CrmViewModel(
    private val crmRepo: CrmRepository,
    private val aiRepo: AiOutreachRepository,
    private val currentUserId: String
) : ViewModel() {

    val defaultWorkspaceCode: String = crmRepo.defaultWorkspaceCodeFor(currentUserId)

    val profileState: StateFlow<UiState<BusinessProfile?>> =
        crmRepo.observeProfile(currentUserId).toUiStateFlow("Failed to load profile")

    val clientsState: StateFlow<UiState<List<Client>>> =
        crmRepo.observeClients(currentUserId).toUiStateFlow("Failed to load clients")

    val sequencesState: StateFlow<UiState<List<OutreachSequence>>> =
        crmRepo.observeSequences(currentUserId).toUiStateFlow("Failed to load sequences")

    val activitiesState: StateFlow<UiState<List<ActivityLog>>> =
        crmRepo.observeActivities(currentUserId).toUiStateFlow("Failed to load activity feed")

    val workspacesState: StateFlow<UiState<List<WorkspaceListing>>> =
        crmRepo.observeActiveWorkspaces(currentUserId).toUiStateFlow("Failed to load service owners")

    val engagementsState: StateFlow<UiState<List<Engagement>>> =
        crmRepo.observeEngagements(currentUserId).toUiStateFlow("Failed to load shared engagements")

    private val _sequenceAiState = MutableStateFlow<AiTaskState<GeneratedSequenceDraft>>(AiTaskState.Idle)
    val sequenceAiState: StateFlow<AiTaskState<GeneratedSequenceDraft>> = _sequenceAiState.asStateFlow()

    private val _messageAiState = MutableStateFlow<AiTaskState<GeneratedMessageDraft>>(AiTaskState.Idle)
    val messageAiState: StateFlow<AiTaskState<GeneratedMessageDraft>> = _messageAiState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun resetAiMessageState() {
        _messageAiState.value = AiTaskState.Idle
    }

    fun resetAiSequenceState() {
        _sequenceAiState.value = AiTaskState.Idle
    }

    fun observeMessagesFor(engagementId: String): Flow<UiState<List<EngagementMessage>>> {
        return crmRepo.observeEngagementMessages(currentUserId, engagementId)
            .map<List<EngagementMessage>, UiState<List<EngagementMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Failed to load engagement messages", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load messages"))
            }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> {
        return this
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    }

    fun saveBusinessProfile(
        accountType: AccountType,
        businessName: String,
        serviceOffering: String,
        targetAudience: String,
        defaultSignature: String,
        publishWorkspace: Boolean = true
    ) {
        viewModelScope.launch {
            val result = crmRepo.saveBusinessProfile(
                userId = currentUserId,
                accountType = accountType,
                businessName = businessName,
                serviceOffering = serviceOffering,
                targetAudience = targetAudience,
                defaultSignature = defaultSignature,
                publishWorkspace = publishWorkspace
            )
            _statusMessage.value = if (result.isSuccess) {
                if (accountType == AccountType.OWNER) "Owner workspace profile saved" else "Client profile saved"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun connectByWorkspaceCodeAndCreateEngagement(
        workspaceCode: String,
        clientName: String,
        clientCompany: String,
        projectTitle: String,
        dealValue: Long,
        notes: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val lookup = crmRepo.findWorkspaceByCode(currentUserId, workspaceCode)
            val workspace = lookup.getOrNull()
            if (lookup.isFailure) {
                _statusMessage.value = lookup.exceptionOrNull()?.localizedMessage ?: "Invalid workspace code"
                return@launch
            }
            if (workspace == null) {
                _statusMessage.value = "No owner workspace found for code ${workspaceCode.trim().uppercase()}"
                return@launch
            }
            createEngagement(
                workspace = workspace,
                clientName = clientName,
                clientCompany = clientCompany,
                projectTitle = projectTitle,
                dealValue = dealValue,
                notes = notes,
                onCreated = onCreated
            )
        }
    }

    fun createEngagement(
        workspace: WorkspaceListing,
        clientName: String,
        clientCompany: String,
        projectTitle: String,
        dealValue: Long,
        notes: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = crmRepo.createEngagement(
                userId = currentUserId,
                workspace = workspace,
                clientName = clientName,
                clientCompany = clientCompany,
                projectTitle = projectTitle,
                dealValue = dealValue,
                notes = notes
            )
            if (result.isSuccess) {
                val newId = result.getOrNull().orEmpty()
                _statusMessage.value = "Connected with ${workspace.businessName}"
                if (newId.isNotBlank()) onCreated(newId)
            } else {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to create project request"
            }
        }
    }

    fun updateEngagementByOwner(
        engagement: Engagement,
        stage: PipelineStage,
        dealValue: Long,
        projectTitle: String,
        notes: String
    ) {
        viewModelScope.launch {
            val result = crmRepo.updateEngagementByOwner(
                userId = currentUserId,
                engagement = engagement,
                stage = stage,
                dealValue = dealValue,
                projectTitle = projectTitle,
                notes = notes
            )
            _statusMessage.value = if (result.isSuccess) {
                "Updated engagement (${stage.label})"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update engagement"
            }
        }
    }

    fun acceptProposalByClient(engagement: Engagement) {
        viewModelScope.launch {
            val result = crmRepo.acceptProposalByClient(currentUserId, engagement)
            _statusMessage.value = if (result.isSuccess) {
                "Proposal accepted! Deal marked Won."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to accept proposal"
            }
        }
    }

    fun updateEngagementBriefByClient(
        engagement: Engagement,
        projectTitle: String,
        notes: String
    ) {
        viewModelScope.launch {
            val result = crmRepo.updateEngagementBriefByClient(currentUserId, engagement, projectTitle, notes)
            _statusMessage.value = if (result.isSuccess) {
                "Project brief updated"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update brief"
            }
        }
    }

    fun sendEngagementMessage(
        engagement: Engagement,
        senderName: String,
        senderRole: AccountType,
        body: String
    ) {
        viewModelScope.launch {
            val result = crmRepo.sendEngagementMessage(
                userId = currentUserId,
                engagement = engagement,
                senderName = senderName,
                senderRole = senderRole,
                body = body
            )
            if (result.isFailure) {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to send message"
            }
        }
    }

    fun saveClient(
        existingClient: Client?,
        name: String,
        company: String,
        email: String,
        phone: String,
        niche: String,
        stage: PipelineStage,
        dealValue: Long,
        notes: String,
        selectedSequence: OutreachSequence?
    ) {
        viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val seqChanged = (existingClient?.sequenceId ?: "") != (selectedSequence?.id ?: "")
            val seqId = selectedSequence?.id ?: ""
            val seqName = selectedSequence?.title ?: ""
            val seqStep = if (seqChanged) 0L else (existingClient?.sequenceStep ?: 0L)
            val automationActive = if (selectedSequence == null) {
                false
            } else if (seqChanged) {
                true
            } else {
                existingClient?.automationActive ?: true
            }
            val nextFollowUp = if (selectedSequence == null) {
                0L
            } else if (seqChanged || (existingClient?.nextFollowUpEpochMs ?: 0L) == 0L) {
                val delayDays = selectedSequence.steps.firstOrNull()?.delayDays ?: 0L
                if (delayDays <= 0L) nowMs else nowMs + (delayDays * 86_400_000L)
            } else {
                existingClient?.nextFollowUpEpochMs ?: nowMs
            }

            val result = crmRepo.upsertClient(
                userId = currentUserId,
                existingClient = existingClient,
                name = name,
                company = company,
                email = email,
                phone = phone,
                niche = niche,
                stage = stage,
                dealValue = dealValue,
                notes = notes,
                sequenceId = seqId,
                sequenceName = seqName,
                sequenceStep = seqStep,
                automationActive = automationActive,
                nextFollowUpEpochMs = nextFollowUp,
                lastContactedEpochMs = existingClient?.lastContactedEpochMs ?: 0L
            )
            _statusMessage.value = if (result.isSuccess) {
                if (existingClient == null) "Client added to pipeline" else "Client updated"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to save client"
            }
        }
    }

    fun updateClientStage(client: Client, newStage: PipelineStage) {
        if (client.pipelineStage() == newStage) return
        viewModelScope.launch {
            val result = crmRepo.updateClientStage(currentUserId, client, newStage)
            _statusMessage.value = if (result.isSuccess) {
                "Moved ${client.name} to ${newStage.label}"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update stage"
            }
        }
    }

    fun enrollClientInSequence(client: Client, sequence: OutreachSequence?) {
        viewModelScope.launch {
            val result = crmRepo.enrollClientInSequence(currentUserId, client, sequence, startNow = true)
            _statusMessage.value = if (result.isSuccess) {
                if (sequence != null) "Enrolled in ${sequence.title}" else "Automation paused"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update sequence"
            }
        }
    }

    fun dispatchOutreachStep(
        client: Client,
        sequence: OutreachSequence?,
        channelUsed: ActivityType,
        summary: String
    ) {
        viewModelScope.launch {
            val result = crmRepo.dispatchSequenceStep(
                userId = currentUserId,
                client = client,
                sequence = sequence,
                channelUsed = channelUsed,
                summary = summary
            )
            _statusMessage.value = if (result.isSuccess) {
                "Touchpoint logged & follow-up scheduled"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to log outreach"
            }
        }
    }

    fun deleteClient(clientId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val result = crmRepo.deleteClient(currentUserId, clientId)
            if (result.isSuccess) {
                _statusMessage.value = "Client removed"
                onDeleted()
            } else {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to remove client"
            }
        }
    }

    fun createSequence(
        title: String,
        channel: OutreachChannel,
        targetNiche: String,
        steps: List<SequenceStep>
    ) {
        viewModelScope.launch {
            val result = crmRepo.createSequence(currentUserId, title, channel, targetNiche, steps)
            _statusMessage.value = if (result.isSuccess) {
                "Automated sequence saved"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to save sequence"
            }
        }
    }

    fun saveScriptAsSequence(script: ColdPitchScript, targetNiche: String) {
        val followUpStep = SequenceStep(
            stepOrder = 1L,
            delayDays = 3L,
            channel = script.channel.name,
            subject = if (script.channel == OutreachChannel.SMS) "" else "Quick follow-up — ${script.subject}",
            bodyTemplate = "Hi {firstName}, just floating this back up in case my note got buried. Happy to send a 2-minute breakdown for {company} if helpful!"
        )
        val initialStep = SequenceStep(
            stepOrder = 0L,
            delayDays = 0L,
            channel = script.channel.name,
            subject = script.subject,
            bodyTemplate = script.bodyTemplate
        )
        createSequence(
            title = script.angleName.take(90),
            channel = script.channel,
            targetNiche = targetNiche,
            steps = listOf(initialStep, followUpStep)
        )
    }

    fun toggleSequenceActive(sequence: OutreachSequence) {
        viewModelScope.launch {
            val result = crmRepo.toggleSequenceActive(currentUserId, sequence.id, !sequence.active)
            if (result.isFailure) {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to update sequence"
            }
        }
    }

    fun deleteSequence(sequenceId: String) {
        viewModelScope.launch {
            val result = crmRepo.deleteSequence(currentUserId, sequenceId)
            _statusMessage.value = if (result.isSuccess) {
                "Sequence deleted"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to delete sequence"
            }
        }
    }

    fun logActivity(client: Client, type: ActivityType, summary: String) {
        viewModelScope.launch {
            val result = crmRepo.logActivity(currentUserId, client.id, client.name, type, summary)
            _statusMessage.value = if (result.isSuccess) {
                "${type.label} logged"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to log activity"
            }
        }
    }

    fun generateAiSequence(serviceOffering: String, targetNiche: String, channel: OutreachChannel, stepCount: Int) {
        viewModelScope.launch {
            _sequenceAiState.value = AiTaskState.Loading
            try {
                val draft = aiRepo.generateOutreachSequence(
                    serviceOffering = serviceOffering.trim().ifBlank { "Freelance consulting & growth services" },
                    targetNiche = targetNiche.trim().ifBlank { "Small businesses" },
                    channel = channel,
                    stepCount = stepCount
                )
                _sequenceAiState.value = AiTaskState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sequence generation timed out", e)
                _sequenceAiState.value = AiTaskState.Error("AI sequence generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sequence generation failed", e)
                _sequenceAiState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate outreach sequence.")
            }
        }
    }

    fun generatePersonalizedMessage(
        client: Client,
        profile: BusinessProfile?,
        goal: String,
        channel: OutreachChannel
    ) {
        viewModelScope.launch {
            _messageAiState.value = AiTaskState.Loading
            try {
                val draft = aiRepo.personalizeClientMessage(client, profile, goal, channel)
                _messageAiState.value = AiTaskState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Message generation timed out", e)
                _messageAiState.value = AiTaskState.Error("AI drafting timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Message generation failed", e)
                _messageAiState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to draft personalized message.")
            }
        }
    }

    private companion object {
        const val TAG = "CrmViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
