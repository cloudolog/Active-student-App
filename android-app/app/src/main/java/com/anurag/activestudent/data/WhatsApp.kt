package com.anurag.activestudent.data

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * A phone number as wa.me wants it: country code + number, digits only ("919876543210").
 * A bare 10-digit Indian mobile gets +91. Returns null when it can't be a phone number.
 */
fun normalizePhone(raw: String): String? {
    val digits = raw.filter(Char::isDigit).removePrefix("00")
    val full = when {
        digits.length == 10 && digits[0] in "6789" -> "91$digits"
        digits.length == 11 && digits[0] == '0' -> "91${digits.drop(1)}" // 0 + 10-digit trunk prefix
        else -> digits
    }
    return full.takeIf { it.length in 11..15 && it[0] != '0' }
}

/** "+91 98765 43210" for showing a saved number. */
fun prettyPhone(digits: String): String =
    if (digits.length == 12 && digits.startsWith("91")) "+91 ${digits.substring(2, 7)} ${digits.substring(7)}" else "+$digits"

/** Opens that number's chat in WhatsApp (wa.me falls back to the browser if WhatsApp isn't installed). */
fun Context.openWhatsApp(digits: String) {
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
