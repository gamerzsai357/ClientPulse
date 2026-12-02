package com.example.data

import com.example.model.BusinessProfile
import com.example.model.Client
import com.example.model.ClientDiscoveryPlan
import com.example.model.ClientPackageOption
import com.example.model.ClientScopeResearchPlan
import com.example.model.ColdPitchScript
import com.example.model.GeneratedMessageDraft
import com.example.model.GeneratedSequenceDraft
import com.example.model.OutreachChannel
import com.example.model.SequenceStep
import com.example.model.TargetNicheSuggestion
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class AiOutreachRepository {

    private val discoverySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "positioningHook" to Schema.string("A sharp 1-sentence value proposition for pitching prospects."),
                "targetNiches" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "nicheName" to Schema.string("Specific high-converting industry or client type"),
                            "whyNow" to Schema.string("Why these clients are actively buying right now"),
                            "painPoint" to Schema.string("Top urgent bottleneck you solve for them"),
                            "estimatedBudget" to Schema.string("Realistic project budget range in Indian Rupees (INR), e.g. ₹5,000 - ₹15,000"),
                            "googleSearchQuery" to Schema.string("Exact Google search string to find decision makers or prospects"),
                            "mapsSearchQuery" to Schema.string("Exact local/Maps search query e.g. boutique dental clinics Bengaluru")
                        )
                    ),
                    description = "3 targeted client niches"
                ),
                "pitchScripts" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "angleName" to Schema.string("Short name for the outreach angle"),
                            "channel" to Schema.enumeration(listOf("EMAIL", "SMS", "MULTI"), "Best outreach channel"),
                            "subject" to Schema.string("Short personalized subject line using {company} or {firstName}"),
                            "bodyTemplate" to Schema.string("Concise 3-4 sentence pitch using {firstName}, {company}, {niche} placeholders")
                        )
                    ),
                    description = "3 ready-to-send outreach templates"
                )
            )
        )
    }

    private val clientScopeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string("1-2 sentence overview of what a client gets for this INR budget"),
                "recommendedPackages" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "packageName" to Schema.string("Clear package name e.g. Starter Landing Page"),
                            "priceInr" to Schema.string("Estimated cost in Indian Rupees between ₹5,000 and ₹15,000"),
                            "deliverables" to Schema.string("Concrete deliverables included"),
                            "timeline" to Schema.string("Realistic turnaround time e.g. 5-7 days")
                        )
                    ),
                    description = "3 realistic service package tiers"
                ),
                "scopeChecklist" to Schema.array(
                    items = Schema.string("Key requirement to prepare before hiring"),
                    description = "4 preparation checklist items"
                ),
                "questionsToAskOwner" to Schema.array(
                    items = Schema.string("Smart question for the client to ask a service provider"),
                    description = "3 vetting questions"
                ),
                "readyProjectBrief" to Schema.string("A concise, ready-to-send project inquiry brief the client can submit to an owner")
            )
        )
    }

    private val sequenceSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Short memorable title for the sequence"),
                "channel" to Schema.enumeration(listOf("EMAIL", "SMS", "MULTI")),
                "targetNiche" to Schema.string("Target niche"),
                "steps" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "stepOrder" to Schema.integer("Zero-based index"),
                            "delayDays" to Schema.integer("Days after previous step (0 for first step, 2-7 for follow-ups)"),
                            "channel" to Schema.enumeration(listOf("EMAIL", "SMS")),
                            "subject" to Schema.string("Compelling short subject line (empty string if SMS)"),
                            "bodyTemplate" to Schema.string("Friendly, high-reply message body using {firstName} and {company}")
                        )
                    ),
                    description = "Ordered automated follow-up steps"
                )
            )
        )
    }

    private val messageSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "subject" to Schema.string("Short natural subject line (or brief header for SMS)"),
                "body" to Schema.string("Personalized, human, concise outreach message ready to send")
            )
        )
    }

    private val discoveryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = discoverySchema
            }
        )
    }

    private val clientScopeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = clientScopeSchema
            }
        )
    }

    private val sequenceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = sequenceSchema
            }
        )
    }

    private val messageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = messageSchema
            }
        )
    }

    suspend fun generateClientDiscoveryPlan(
        serviceOffering: String,
        targetMarket: String,
        idealBudget: String
    ): ClientDiscoveryPlan {
        val prompt = """
            You are a B2B client acquisition strategist for freelancers and small business owners.
            My service/offer: $serviceOffering
            Target market or location: $targetMarket
            Target project budget (Indian Rupees / INR): $idealBudget
            
            Generate 3 ultra-specific target client niches where prospects are easy to find and convert at this ₹5,000 - ₹15,000 INR price point,
            exact Google & Maps search queries I can run immediately to find real leads,
            and 3 concise high-reply outreach templates using {firstName}, {company}, and {niche} placeholders.
            Format all estimatedBudget values in Indian Rupees (₹).
            Keep every field actionable, practical, and free of corporate buzzwords.
        """.trimIndent()

        val response = withTimeout(60_000L) {
            discoveryModel.generateContent(prompt)
        }
        val jsonText = response.text ?: throw IllegalStateException("AI returned an empty discovery plan.")
        val root = JSONObject(jsonText)

        val hook = root.optString("positioningHook")
        val nichesArr = root.optJSONArray("targetNiches")
        val niches = buildList {
            if (nichesArr != null) {
                for (i in 0 until nichesArr.length()) {
                    val obj = nichesArr.getJSONObject(i)
                    add(
                        TargetNicheSuggestion(
                            nicheName = obj.optString("nicheName"),
                            whyNow = obj.optString("whyNow"),
                            painPoint = obj.optString("painPoint"),
                            estimatedBudget = obj.optString("estimatedBudget"),
                            googleSearchQuery = obj.optString("googleSearchQuery"),
                            mapsSearchQuery = obj.optString("mapsSearchQuery")
                        )
                    )
                }
            }
        }

        val scriptsArr = root.optJSONArray("pitchScripts")
        val scripts = buildList {
            if (scriptsArr != null) {
                for (i in 0 until scriptsArr.length()) {
                    val obj = scriptsArr.getJSONObject(i)
                    add(
                        ColdPitchScript(
                            angleName = obj.optString("angleName"),
                            channel = OutreachChannel.fromRaw(obj.optString("channel")),
                            subject = obj.optString("subject"),
                            bodyTemplate = obj.optString("bodyTemplate")
                        )
                    )
                }
            }
        }

        return ClientDiscoveryPlan(
            positioningHook = hook,
            targetNiches = niches,
            pitchScripts = scripts
        )
    }

    suspend fun generateClientScopePlan(
        projectNeed: String,
        businessContext: String,
        budgetInr: String
    ): ClientScopeResearchPlan {
        val prompt = """
            You are an advisor helping a small business client scope a service project with a freelancer or agency in India.
            What the client needs: $projectNeed
            Client's business/city: $businessContext
            Target budget in Indian Rupees (INR): $budgetInr (typically ₹5,000 - ₹15,000)

            Generate:
            - A clear summary of realistic outcomes for this ₹5,000 - ₹15,000 budget
            - 3 realistic package tiers with Indian Rupee pricing (₹)
            - 4 checklist items the client should prepare before starting
            - 3 smart vetting questions to ask a service owner
            - A crisp, ready-to-send project brief the client can share directly with an owner.
        """.trimIndent()

        val response = withTimeout(60_000L) {
            clientScopeModel.generateContent(prompt)
        }
        val jsonText = response.text ?: throw IllegalStateException("AI returned an empty project scope plan.")
        val root = JSONObject(jsonText)

        val pkgArr = root.optJSONArray("recommendedPackages")
        val packages = buildList {
            if (pkgArr != null) {
                for (i in 0 until pkgArr.length()) {
                    val obj = pkgArr.getJSONObject(i)
                    add(
                        ClientPackageOption(
                            packageName = obj.optString("packageName"),
                            priceInr = obj.optString("priceInr"),
                            deliverables = obj.optString("deliverables"),
                            timeline = obj.optString("timeline")
                        )
                    )
                }
            }
        }

        val checklistArr = root.optJSONArray("scopeChecklist")
        val checklist = buildList {
            if (checklistArr != null) {
                for (i in 0 until checklistArr.length()) {
                    val item = checklistArr.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }

        val questionsArr = root.optJSONArray("questionsToAskOwner")
        val questions = buildList {
            if (questionsArr != null) {
                for (i in 0 until questionsArr.length()) {
                    val item = questionsArr.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }

        return ClientScopeResearchPlan(
            summary = root.optString("summary"),
            recommendedPackages = packages,
            scopeChecklist = checklist,
            questionsToAskOwner = questions,
            readyProjectBrief = root.optString("readyProjectBrief")
        )
    }

    suspend fun generateOutreachSequence(
        serviceOffering: String,
        targetNiche: String,
        channel: OutreachChannel,
        stepCount: Int
    ): GeneratedSequenceDraft {
        val boundedSteps = stepCount.coerceIn(2, 5)
        val prompt = """
            Create a $boundedSteps-step automated client outreach sequence for a freelancer or small business owner.
            Service offered: $serviceOffering
            Target client niche: $targetNiche
            Preferred channel: ${channel.name}
            
            Make step 0 have delayDays = 0 (sent immediately on enrollment).
            Make subsequent steps follow up politely every 2 to 4 days with value-first nudges (no pushy spam).
            Use placeholders {firstName}, {company}, and {niche} where helpful.
        """.trimIndent()

        val response = withTimeout(60_000L) {
            sequenceModel.generateContent(prompt)
        }
        val jsonText = response.text ?: throw IllegalStateException("AI returned an empty sequence.")
        val root = JSONObject(jsonText)

        val stepsArr = root.optJSONArray("steps")
        val steps = buildList {
            if (stepsArr != null) {
                for (i in 0 until stepsArr.length()) {
                    val obj = stepsArr.getJSONObject(i)
                    add(
                        SequenceStep(
                            stepOrder = i.toLong(),
                            delayDays = if (i == 0) 0L else obj.optLong("delayDays", 3L).coerceIn(1L, 30L),
                            channel = OutreachChannel.fromRaw(obj.optString("channel")).name,
                            subject = obj.optString("subject"),
                            bodyTemplate = obj.optString("bodyTemplate")
                        )
                    )
                }
            }
        }

        return GeneratedSequenceDraft(
            title = root.optString("title").ifBlank { "$targetNiche Outreach" },
            channel = OutreachChannel.fromRaw(root.optString("channel")),
            targetNiche = root.optString("targetNiche").ifBlank { targetNiche },
            steps = steps
        )
    }

    suspend fun personalizeClientMessage(
        client: Client,
        profile: BusinessProfile?,
        goal: String,
        channel: OutreachChannel
    ): GeneratedMessageDraft {
        val senderContext = if (profile != null && profile.serviceOffering.isNotBlank()) {
            "Sender business: ${profile.businessName.ifBlank { "Independent Consultant" }}. Offer: ${profile.serviceOffering}. Signature: ${profile.defaultSignature}."
        } else {
            "Sender is an independent freelancer/small business owner."
        }

        val prompt = """
            Write a personalized ${channel.label} message to a client/prospect.
            $senderContext
            Recipient: ${client.name}, Company: ${client.company.ifBlank { "their business" }}, Industry: ${client.niche.ifBlank { "general" }}.
            Current pipeline stage: ${client.pipelineStage().label}.
            Notes/context: ${client.notes.ifBlank { "Initial outreach" }}.
            Goal of this message: $goal
            
            Keep it warm, natural, concise (under 90 words for email, under 45 words for SMS), with one clear low-friction call to action.
        """.trimIndent()

        val response = withTimeout(60_000L) {
            messageModel.generateContent(prompt)
        }
        val jsonText = response.text ?: throw IllegalStateException("AI returned an empty message.")
        val root = JSONObject(jsonText)
        return GeneratedMessageDraft(
            subject = root.optString("subject"),
            body = root.optString("body")
        )
    }
}
