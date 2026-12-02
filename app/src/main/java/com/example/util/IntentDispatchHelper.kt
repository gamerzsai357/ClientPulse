package com.example.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object IntentDispatchHelper {

    fun openEmailComposer(
        context: Context,
        email: String,
        subject: String,
        body: String
    ): Boolean {
        val mailUri = Uri.Builder()
            .scheme("mailto")
            .opaquePart(email.trim())
            .appendQueryParameter("subject", subject)
            .appendQueryParameter("body", body)
            .build()
        val intent = Intent(Intent.ACTION_SENDTO, mailUri)
        return launchSafely(context, intent, "No email app found on this device. Message copied to clipboard.", "$subject\n\n$body")
    }

    fun openSmsComposer(
        context: Context,
        phone: String,
        body: String
    ): Boolean {
        val smsUri = Uri.parse("smsto:${Uri.encode(phone.trim())}")
        val intent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
            putExtra("sms_body", body)
        }
        return launchSafely(context, intent, "No SMS app found on this device. Message copied to clipboard.", body)
    }

    fun openDialer(context: Context, phone: String): Boolean {
        val dialUri = Uri.parse("tel:${Uri.encode(phone.trim())}")
        val intent = Intent(Intent.ACTION_DIAL, dialUri)
        return launchSafely(context, intent, "No phone dialer available.", null)
    }

    fun shareMessage(context: Context, subject: String, body: String): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(sendIntent, "Send outreach message via")
        return launchSafely(context, chooser, "No sharing app found.", body)
    }

    fun openWebSearch(context: Context, query: String, mapsSearch: Boolean = false): Boolean {
        val encoded = Uri.encode(query.trim())
        val url = if (mapsSearch) {
            "https://www.google.com/maps/search/?api=1&query=$encoded"
        } else {
            "https://www.google.com/search?q=$encoded"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        return launchSafely(context, intent, "No browser app found to open search.", null)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    private fun launchSafely(
        context: Context,
        intent: Intent,
        fallbackMessage: String,
        fallbackCopyText: String?
    ): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            if (!fallbackCopyText.isNullOrBlank()) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("Outreach Message", fallbackCopyText))
            }
            Toast.makeText(context, fallbackMessage, Toast.LENGTH_LONG).show()
            false
        }
    }
}
