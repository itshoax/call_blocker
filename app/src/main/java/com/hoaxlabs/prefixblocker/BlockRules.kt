package com.hoaxlabs.prefixblocker

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Stores the prefix list and settings, and decides whether a number is blocked. */
class BlockRules(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("rules", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(v) = prefs.edit().putBoolean(KEY_ENABLED, v).apply()

    var blockHidden: Boolean
        get() = prefs.getBoolean(KEY_HIDDEN, false)
        set(v) = prefs.edit().putBoolean(KEY_HIDDEN, v).apply()

    /** Home country calling code without '+', e.g. "91" for India. */
    var countryCode: String
        get() = prefs.getString(KEY_CC, "91") ?: "91"
        set(v) = prefs.edit().putString(KEY_CC, v.filter(Char::isDigit)).apply()

    val prefixes: List<String>
        get() = (prefs.getStringSet(KEY_PREFIXES, emptySet()) ?: emptySet()).sorted()

    fun addPrefix(raw: String): Boolean {
        val p = clean(raw)
        if (p.isEmpty() || p == "+") return false
        val set = prefixes.toMutableSet()
        val added = set.add(p)
        prefs.edit().putStringSet(KEY_PREFIXES, set).apply()
        return added
    }

    fun removePrefix(p: String) {
        val set = prefixes.toMutableSet().apply { remove(p) }
        prefs.edit().putStringSet(KEY_PREFIXES, set).apply()
    }

    /**
     * Returns the prefix that matches [rawNumber], or null.
     *
     * Prefix "+91140" matches only the full international form.
     * Prefix "140" or "0140" matches the national number, so it catches
     * "+91 140xxxxxxx", "0140xxxxxxx" and "140xxxxxxx" alike.
     */
    fun matchingPrefix(rawNumber: String): String? {
        val number = clean(rawNumber)
        if (number.isEmpty()) return null
        val national = toNational(number)
        for (p in prefixes) {
            if (p.startsWith("+")) {
                val intl = if (number.startsWith("+")) number else "+$countryCode$national"
                if (intl.startsWith(p)) return p
            } else {
                // Try every common way the same number can be written.
                val digits = number.trimStart('+')
                val bare = p.trimStart('0')
                val forms = listOf(number, digits, national, "0$national", "$countryCode$national")
                if (forms.any { it.startsWith(p) }) return p
                if (bare.isNotEmpty() && national.startsWith(bare)) return p
            }
        }
        return null
    }

    private fun toNational(n: String): String = when {
        n.startsWith("+$countryCode") -> n.removePrefix("+$countryCode")
        n.startsWith("00$countryCode") -> n.removePrefix("00$countryCode")
        else -> n.trimStart('0', '+')
    }

    // ---- small blocked-call log (last 50) ----
    fun logBlocked(number: String, reason: String) {
        val time = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
        val lines = (listOf("$time  $number  ($reason)") + log).take(50)
        prefs.edit().putString(KEY_LOG, lines.joinToString("\n")).apply()
    }

    val log: List<String>
        get() = prefs.getString(KEY_LOG, "")!!.split("\n").filter { it.isNotBlank() }

    fun clearLog() = prefs.edit().remove(KEY_LOG).remove(KEY_SEEN).apply()

    // ---- diagnostic log: every call the system hands to us (last 30) ----
    fun logSeen(rawNumber: String, decision: String) {
        val time = SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault()).format(Date())
        val lines = (listOf("$time  raw='$rawNumber'  -> $decision") + seen).take(30)
        prefs.edit().putString(KEY_SEEN, lines.joinToString("\n")).apply()
    }

    val seen: List<String>
        get() = prefs.getString(KEY_SEEN, "")!!.split("\n").filter { it.isNotBlank() }

    companion object {
        private const val KEY_ENABLED = "enabled"
        private const val KEY_HIDDEN = "block_hidden"
        private const val KEY_CC = "country_code"
        private const val KEY_PREFIXES = "prefixes"
        private const val KEY_LOG = "log"
        private const val KEY_SEEN = "seen"

        /** Keep a leading '+' and digits only. */
        fun clean(s: String): String {
            val t = s.trim()
            val digits = t.filter(Char::isDigit)
            return if (t.startsWith("+")) "+$digits" else digits
        }
    }
}
