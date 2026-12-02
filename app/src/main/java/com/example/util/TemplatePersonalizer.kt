package com.example.util

import com.example.model.BusinessProfile
import com.example.model.Client
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TemplatePersonalizer {

    fun personalize(
        template: String,
        client: Client,
        profile: BusinessProfile?
    ): String {
        val fullName = client.name.trim().ifBlank { "there" }
        val firstName = fullName.substringBefore(" ").ifBlank { fullName }
        val company = client.company.trim().ifBlank { "your team" }
        val niche = client.niche.trim().ifBlank { "your industry" }
        val myBusiness = profile?.businessName?.trim()?.ifBlank { "my studio" } ?: "my studio"
        val myService = profile?.serviceOffering?.trim()?.ifBlank { "client growth services" } ?: "client growth services"
        val signature = profile?.defaultSignature?.trim()?.ifBlank { "" } ?: ""

        var rendered = template
            .replace("{firstName}", firstName, ignoreCase = true)
            .replace("{name}", fullName, ignoreCase = true)
            .replace("{company}", company, ignoreCase = true)
            .replace("{niche}", niche, ignoreCase = true)
            .replace("{myBusiness}", myBusiness, ignoreCase = true)
            .replace("{myService}", myService, ignoreCase = true)

        if (rendered.contains("{signature}", ignoreCase = true)) {
            rendered = rendered.replace("{signature}", signature, ignoreCase = true)
        } else if (signature.isNotBlank() && !rendered.endsWith(signature)) {
            rendered = "$rendered\n\n$signature"
        }
        return rendered.trim()
    }

    fun formatCurrency(amount: Long): String {
        val indiaLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()
        return NumberFormat.getCurrencyInstance(indiaLocale).apply {
            maximumFractionDigits = 0
        }.format(amount)
    }

    fun formatRelativeDue(epochMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (epochMs <= 0L) return "Not scheduled"
        val diffMs = epochMs - nowMs
        val dayMs = 86_400_000L
        return when {
            diffMs <= 0L -> "Due now"
            diffMs < dayMs -> "Due today"
            diffMs < dayMs * 2L -> "Due tomorrow"
            else -> {
                val days = (diffMs / dayMs).toInt()
                "In $days days"
            }
        }
    }

    fun formatTimestamp(epochMs: Long): String {
        if (epochMs <= 0L) return "Never"
        val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        return fmt.format(Date(epochMs))
    }
}
