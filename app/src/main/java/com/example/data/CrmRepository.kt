package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AccountType
import com.example.model.ActivityLog
import com.example.model.ActivityType
import com.example.model.BusinessProfile
import com.example.model.Client
import com.example.model.Engagement
import com.example.model.EngagementMessage
import com.example.model.OutreachChannel
import com.example.model.OutreachSequence
import com.example.model.PipelineStage
import com.example.model.SequenceStep
import com.example.model.WorkspaceListing
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CrmRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    fun defaultWorkspaceCodeFor(uid: String): String {
        val sanitized = uid.filter { it.isLetterOrDigit() }.uppercase()
        return ("CP" + sanitized.take(6)).padEnd(6, 'X').take(16)
    }

    private fun <T> Flow<T>.catchFirestoreError(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeProfile(userId: String): Flow<BusinessProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BusinessProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catchFirestoreError(uid, OperationType.GET, path)
        )
    }

    fun observeActiveWorkspaces(userId: String): Flow<List<WorkspaceListing>> = flow {
        val uid = requireUserId(userId)
        val path = "workspaces"
        emitAll(
            db.collection("workspaces")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkspaceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catchFirestoreError(uid, OperationType.LIST, path)
        )
    }

    fun observeEngagements(userId: String): Flow<List<Engagement>> = flow {
        val uid = requireUserId(userId)
        val path = "engagements"
        emitAll(
            db.collection("engagements")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Engagement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catchFirestoreError(uid, OperationType.LIST, path)
        )
    }

    fun observeEngagementMessages(userId: String, engagementId: String): Flow<List<EngagementMessage>> = flow {
        val uid = requireUserId(userId)
        val cleanId = engagementId.trim()
        require(cleanId.matches(Regex("^[a-zA-Z0-9_-]{1,128}$"))) { "Invalid engagement ID." }
        val path = "engagements/$cleanId/messages"
        emitAll(
            db.collection("engagements").document(cleanId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EngagementMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catchFirestoreError(uid, OperationType.LIST, path)
        )
    }

    fun observeClients(userId: String): Flow<List<Client>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/clients"
        emitAll(
            db.collection("users").document(uid).collection("clients")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Client::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catchFirestoreError(uid, OperationType.LIST, path)
        )
    }

    fun observeSequences(userId: String): Flow<List<OutreachSequence>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/sequences"
        emitAll(
            db.collection("users").document(uid).collection("sequences")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OutreachSequence::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catchFirestoreError(uid, OperationType.LIST, path)
        )
    }

    fun observeActivities(userId: String): Flow<List<ActivityLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/activities"
        emitAll(
            db.collection("users").document(uid).collection("activities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActivityLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catchFirestoreError(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveBusinessProfile(
        userId: String,
        accountType: AccountType,
        businessName: String,
        serviceOffering: String,
        targetAudience: String,
        defaultSignature: String,
        publishWorkspace: Boolean = true
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = businessName.trim().take(80)
            val cleanService = serviceOffering.trim().take(250)
            val cleanAudience = targetAudience.trim().take(200)
            val cleanSignature = defaultSignature.trim().take(120)

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val existingCode = existing.getString("workspaceCode").orEmpty()
            val code = if (existingCode.matches(Regex("^[a-zA-Z0-9_-]{4,16}$"))) {
                existingCode
            } else {
                defaultWorkspaceCodeFor(uid)
            }

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "accountType" to accountType.name,
                        "businessName" to cleanName,
                        "serviceOffering" to cleanService,
                        "targetAudience" to cleanAudience,
                        "defaultSignature" to cleanSignature,
                        "workspaceCode" to code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "accountType" to accountType.name,
                        "businessName" to cleanName,
                        "serviceOffering" to cleanService,
                        "targetAudience" to cleanAudience,
                        "defaultSignature" to cleanSignature,
                        "workspaceCode" to code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Sync public directory workspace listing for Owners
            val wsRef = db.collection("workspaces").document(code)
            val wsSnap = wsRef.get().await()
            val listingName = cleanName.ifBlank {
                auth.currentUser?.displayName?.trim()?.take(80)?.ifBlank { "ClientPulse Pro" } ?: "ClientPulse Pro"
            }
            if (accountType == AccountType.OWNER) {
                if (wsSnap.exists()) {
                    if (wsSnap.getString("ownerId") == uid) {
                        wsRef.update(
                            mapOf(
                                "businessName" to listingName,
                                "serviceOffering" to cleanService.ifBlank { "Freelance & Consulting Services" },
                                "budgetRange" to "₹5,000 - ₹15,000",
                                "active" to publishWorkspace,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } else {
                    wsRef.set(
                        mapOf(
                            "ownerId" to uid,
                            "workspaceCode" to code,
                            "businessName" to listingName,
                            "serviceOffering" to cleanService.ifBlank { "Freelance & Consulting Services" },
                            "budgetRange" to "₹5,000 - ₹15,000",
                            "active" to publishWorkspace,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (wsSnap.exists() && wsSnap.getString("ownerId") == uid) {
                wsRef.update(
                    mapOf(
                        "businessName" to listingName,
                        "serviceOffering" to cleanService,
                        "budgetRange" to "₹5,000 - ₹15,000",
                        "active" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun findWorkspaceByCode(userId: String, rawCode: String): Result<WorkspaceListing?> {
        val cleanCode = rawCode.trim().uppercase()
        val path = "workspaces/$cleanCode"
        return try {
            requireUserId(userId)
            require(cleanCode.matches(Regex("^[a-zA-Z0-9_-]{4,16}$"))) {
                "Workspace code must be 4-16 letters or digits (e.g. CP4829)."
            }
            val snap = db.collection("workspaces").document(cleanCode).get().await()
            val listing = if (snap.exists()) {
                snap.toObject(WorkspaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(listing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun createEngagement(
        userId: String,
        workspace: WorkspaceListing,
        clientName: String,
        clientCompany: String,
        projectTitle: String,
        dealValue: Long,
        notes: String
    ): Result<String> {
        var path = "engagements"
        return try {
            val uid = requireUserId(userId)
            val cleanClientName = clientName.trim().take(100).ifBlank {
                auth.currentUser?.displayName?.trim()?.take(100)?.ifBlank { "Client" } ?: "Client"
            }
            val cleanCompany = clientCompany.trim().take(100)
            val cleanTitle = projectTitle.trim().take(120)
            require(cleanTitle.isNotBlank()) { "Project title is required." }
            val cleanDeal = dealValue.coerceIn(0L, 100_000_000L)
            val cleanNotes = notes.trim().take(1000)

            val docRef = db.collection("engagements").document()
            path = docRef.path
            val members = listOf(workspace.ownerId, uid)
            docRef.set(
                mapOf(
                    "ownerId" to workspace.ownerId,
                    "clientUid" to uid,
                    "workspaceCode" to workspace.workspaceCode,
                    "ownerBusinessName" to workspace.businessName.trim().take(80).ifBlank { "Owner Studio" },
                    "clientName" to cleanClientName,
                    "clientCompany" to cleanCompany,
                    "projectTitle" to cleanTitle,
                    "stage" to PipelineStage.LEAD.name,
                    "dealValue" to cleanDeal,
                    "notes" to cleanNotes,
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Create an initial kickoff message so the chat room has context right away
            if (cleanNotes.isNotBlank()) {
                val msgRef = docRef.collection("messages").document()
                msgRef.set(
                    mapOf(
                        "engagementId" to docRef.id,
                        "senderId" to uid,
                        "senderName" to cleanClientName,
                        "senderRole" to AccountType.CLIENT.name,
                        "memberUids" to members,
                        "body" to "Project Request ($cleanTitle · ₹$cleanDeal): $cleanNotes".take(1000),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEngagementByOwner(
        userId: String,
        engagement: Engagement,
        stage: PipelineStage,
        dealValue: Long,
        projectTitle: String,
        notes: String
    ): Result<Unit> {
        val path = "engagements/${engagement.id}"
        return try {
            val uid = requireUserId(userId)
            require(engagement.id.isNotBlank()) { "Engagement ID is required." }
            require(engagement.ownerId == uid) { "Only the workspace owner can update deal terms." }
            val cleanTitle = projectTitle.trim().take(120)
            require(cleanTitle.isNotBlank()) { "Project title is required." }

            db.collection("engagements").document(engagement.id)
                .update(
                    mapOf(
                        "stage" to stage.name,
                        "dealValue" to dealValue.coerceIn(0L, 100_000_000L),
                        "projectTitle" to cleanTitle,
                        "notes" to notes.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptProposalByClient(
        userId: String,
        engagement: Engagement
    ): Result<Unit> {
        val path = "engagements/${engagement.id}"
        return try {
            val uid = requireUserId(userId)
            require(engagement.id.isNotBlank()) { "Engagement ID is required." }
            require(engagement.clientUid == uid) { "Only the client can accept this proposal." }
            require(engagement.pipelineStage() == PipelineStage.PROPOSAL) {
                "Proposal must be in Proposal stage before accepting."
            }

            db.collection("engagements").document(engagement.id)
                .update(
                    mapOf(
                        "stage" to PipelineStage.WON.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEngagementBriefByClient(
        userId: String,
        engagement: Engagement,
        projectTitle: String,
        notes: String
    ): Result<Unit> {
        val path = "engagements/${engagement.id}"
        return try {
            val uid = requireUserId(userId)
            require(engagement.id.isNotBlank()) { "Engagement ID is required." }
            require(engagement.clientUid == uid) { "Only the client can update this project brief." }
            val cleanTitle = projectTitle.trim().take(120)
            require(cleanTitle.isNotBlank()) { "Project title is required." }

            db.collection("engagements").document(engagement.id)
                .update(
                    mapOf(
                        "projectTitle" to cleanTitle,
                        "notes" to notes.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendEngagementMessage(
        userId: String,
        engagement: Engagement,
        senderName: String,
        senderRole: AccountType,
        body: String
    ): Result<Unit> {
        var path = "engagements/${engagement.id}/messages"
        return try {
            val uid = requireUserId(userId)
            require(engagement.id.isNotBlank()) { "Engagement ID is required." }
            require(uid in engagement.memberUids) { "You are not a member of this engagement." }
            val cleanBody = body.trim().take(1000)
            require(cleanBody.isNotBlank()) { "Message cannot be empty." }
            val cleanSender = senderName.trim().take(100).ifBlank {
                if (senderRole == AccountType.OWNER) engagement.ownerBusinessName else engagement.clientName
            }.ifBlank { senderRole.shortLabel }

            val msgRef = db.collection("engagements")
                .document(engagement.id)
                .collection("messages")
                .document()
            path = msgRef.path
            msgRef.set(
                mapOf(
                    "engagementId" to engagement.id,
                    "senderId" to uid,
                    "senderName" to cleanSender,
                    "senderRole" to senderRole.name,
                    "memberUids" to engagement.memberUids,
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertClient(
        userId: String,
        existingClient: Client?,
        name: String,
        company: String,
        email: String,
        phone: String,
        niche: String,
        stage: PipelineStage,
        dealValue: Long,
        notes: String,
        sequenceId: String,
        sequenceName: String,
        sequenceStep: Long,
        automationActive: Boolean,
        nextFollowUpEpochMs: Long,
        lastContactedEpochMs: Long
    ): Result<String> {
        var docPath = "users/$userId/clients"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(100)
            require(cleanName.isNotBlank()) { "Client name is required." }
            val cleanCompany = company.trim().take(100)
            val cleanEmail = email.trim().take(120)
            val cleanPhone = phone.trim().take(40)
            val cleanNiche = niche.trim().take(80)
            val cleanDeal = dealValue.coerceIn(0L, 100_000_000L)
            val cleanNotes = notes.trim().take(1000)
            val cleanSeqId = sequenceId.trim().take(128)
            val cleanSeqName = sequenceName.trim().take(100)
            val cleanSeqStep = sequenceStep.coerceIn(0L, 20L)
            val cleanNextFollowUp = nextFollowUpEpochMs.coerceAtLeast(0L)
            val cleanLastContacted = lastContactedEpochMs.coerceAtLeast(0L)

            val clientsCol = db.collection("users").document(uid).collection("clients")
            if (existingClient == null || existingClient.id.isBlank()) {
                val docRef = clientsCol.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "company" to cleanCompany,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "niche" to cleanNiche,
                    "stage" to stage.name,
                    "dealValue" to cleanDeal,
                    "notes" to cleanNotes,
                    "sequenceId" to cleanSeqId,
                    "sequenceName" to cleanSeqName,
                    "sequenceStep" to cleanSeqStep,
                    "automationActive" to automationActive,
                    "nextFollowUpEpochMs" to cleanNextFollowUp,
                    "lastContactedEpochMs" to cleanLastContacted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = clientsCol.document(existingClient.id)
                docPath = docRef.path
                val payload = mapOf(
                    "name" to cleanName,
                    "company" to cleanCompany,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "niche" to cleanNiche,
                    "stage" to stage.name,
                    "dealValue" to cleanDeal,
                    "notes" to cleanNotes,
                    "sequenceId" to cleanSeqId,
                    "sequenceName" to cleanSeqName,
                    "sequenceStep" to cleanSeqStep,
                    "automationActive" to automationActive,
                    "nextFollowUpEpochMs" to cleanNextFollowUp,
                    "lastContactedEpochMs" to cleanLastContacted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
                Result.success(existingClient.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateClientStage(
        userId: String,
        client: Client,
        newStage: PipelineStage
    ): Result<Unit> {
        val docPath = "users/$userId/clients/${client.id}"
        return try {
            val uid = requireUserId(userId)
            require(client.id.isNotBlank()) { "Client ID must not be blank." }
            db.collection("users").document(uid)
                .collection("clients").document(client.id)
                .update(
                    mapOf(
                        "stage" to newStage.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logActivityInternal(
                uid = uid,
                clientId = client.id,
                clientName = client.name,
                type = ActivityType.STAGE_CHANGE,
                summary = "Moved stage from ${client.pipelineStage().label} to ${newStage.label}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun dispatchSequenceStep(
        userId: String,
        client: Client,
        sequence: OutreachSequence?,
        channelUsed: ActivityType,
        summary: String
    ): Result<Unit> {
        val docPath = "users/$userId/clients/${client.id}"
        return try {
            val uid = requireUserId(userId)
            require(client.id.isNotBlank()) { "Client ID must not be blank." }

            val nowMs = System.currentTimeMillis()
            val totalSteps = sequence?.steps?.size ?: 0
            val nextStepIndex = client.sequenceStep + 1L
            val hasMoreSteps = sequence != null && nextStepIndex < totalSteps

            val nextFollowUpMs = if (hasMoreSteps) {
                val nextDelayDays = sequence.steps.getOrNull(nextStepIndex.toInt())?.delayDays ?: 3L
                nowMs + (nextDelayDays.coerceAtLeast(1L) * 86_400_000L)
            } else {
                0L
            }
            val nextStage = if (client.pipelineStage() == PipelineStage.LEAD) {
                PipelineStage.CONTACTED.name
            } else {
                client.stage
            }

            db.collection("users").document(uid)
                .collection("clients").document(client.id)
                .update(
                    mapOf(
                        "sequenceId" to client.sequenceId,
                        "sequenceName" to client.sequenceName,
                        "sequenceStep" to nextStepIndex.coerceAtMost(20L),
                        "automationActive" to hasMoreSteps,
                        "nextFollowUpEpochMs" to nextFollowUpMs,
                        "lastContactedEpochMs" to nowMs,
                        "stage" to nextStage,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            logActivityInternal(
                uid = uid,
                clientId = client.id,
                clientName = client.name,
                type = channelUsed,
                summary = summary.trim().take(500).ifBlank { "Sent outreach step ${client.sequenceStep + 1}" }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun enrollClientInSequence(
        userId: String,
        client: Client,
        sequence: OutreachSequence?,
        startNow: Boolean = true
    ): Result<Unit> {
        val docPath = "users/$userId/clients/${client.id}"
        return try {
            val uid = requireUserId(userId)
            require(client.id.isNotBlank()) { "Client ID must not be blank." }
            val nowMs = System.currentTimeMillis()
            val firstDelayDays = sequence?.steps?.firstOrNull()?.delayDays ?: 0L
            val nextMs = if (sequence == null) {
                0L
            } else if (startNow || firstDelayDays <= 0L) {
                nowMs
            } else {
                nowMs + firstDelayDays * 86_400_000L
            }

            db.collection("users").document(uid)
                .collection("clients").document(client.id)
                .update(
                    mapOf(
                        "sequenceId" to (sequence?.id ?: ""),
                        "sequenceName" to (sequence?.title ?: ""),
                        "sequenceStep" to 0L,
                        "automationActive" to (sequence != null),
                        "nextFollowUpEpochMs" to nextMs,
                        "lastContactedEpochMs" to client.lastContactedEpochMs,
                        "stage" to client.stage,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            if (sequence != null) {
                logActivityInternal(
                    uid = uid,
                    clientId = client.id,
                    clientName = client.name,
                    type = ActivityType.SEQUENCE,
                    summary = "Enrolled in '${sequence.title}' (${sequence.steps.size} steps)"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClient(userId: String, clientId: String): Result<Unit> {
        val docPath = "users/$userId/clients/$clientId"
        return try {
            val uid = requireUserId(userId)
            require(clientId.isNotBlank()) { "Client ID must not be blank." }
            db.collection("users").document(uid)
                .collection("clients").document(clientId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createSequence(
        userId: String,
        title: String,
        channel: OutreachChannel,
        targetNiche: String,
        steps: List<SequenceStep>
    ): Result<String> {
        var docPath = "users/$userId/sequences"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotBlank()) { "Sequence title is required." }
            require(steps.isNotEmpty() && steps.size <= 10) { "Sequence must have 1 to 10 steps." }

            val mappedSteps = steps.mapIndexed { idx, step ->
                mapOf(
                    "stepOrder" to idx.toLong(),
                    "delayDays" to step.delayDays.coerceIn(0L, 60L),
                    "channel" to step.outreachChannel().name,
                    "subject" to step.subject.trim().take(140),
                    "bodyTemplate" to step.bodyTemplate.trim().take(1200)
                )
            }
            val docRef = db.collection("users").document(uid).collection("sequences").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "channel" to channel.name,
                    "targetNiche" to targetNiche.trim().take(100),
                    "active" to true,
                    "steps" to mappedSteps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSequenceActive(
        userId: String,
        sequenceId: String,
        active: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/sequences/$sequenceId"
        return try {
            val uid = requireUserId(userId)
            require(sequenceId.isNotBlank()) { "Sequence ID must not be blank." }
            db.collection("users").document(uid)
                .collection("sequences").document(sequenceId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSequence(userId: String, sequenceId: String): Result<Unit> {
        val docPath = "users/$userId/sequences/$sequenceId"
        return try {
            val uid = requireUserId(userId)
            require(sequenceId.isNotBlank()) { "Sequence ID must not be blank." }
            db.collection("users").document(uid)
                .collection("sequences").document(sequenceId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logActivity(
        userId: String,
        clientId: String,
        clientName: String,
        type: ActivityType,
        summary: String
    ): Result<Unit> {
        val docPath = "users/$userId/activities"
        return try {
            val uid = requireUserId(userId)
            require(clientId.isNotBlank()) { "Client ID required to log activity." }
            val cleanSummary = summary.trim().take(500)
            require(cleanSummary.isNotBlank()) { "Activity summary cannot be empty." }
            logActivityInternal(uid, clientId, clientName, type, cleanSummary)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun logActivityInternal(
        uid: String,
        clientId: String,
        clientName: String,
        type: ActivityType,
        summary: String
    ) {
        val actRef = db.collection("users").document(uid).collection("activities").document()
        actRef.set(
            mapOf(
                "userId" to uid,
                "clientId" to clientId.take(128),
                "clientName" to clientName.trim().take(100).ifBlank { "Client" },
                "type" to type.name,
                "summary" to summary.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
