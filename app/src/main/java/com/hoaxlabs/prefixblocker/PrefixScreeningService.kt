package com.hoaxlabs.prefixblocker

import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log

/**
 * Android calls onScreenCall() for incoming calls before the phone rings,
 * as long as this app holds the ROLE_CALL_SCREENING role.
 */
class PrefixScreeningService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        val rules = BlockRules(this)
        val number = details.handle?.schemeSpecificPart.orEmpty()

        // Only screen incoming calls.
        if (details.callDirection != Call.Details.DIRECTION_INCOMING || !rules.enabled) {
            rules.logSeen(number, if (!rules.enabled) "ALLOWED (blocking off)" else "ignored (outgoing)")
            respondToCall(details, CallResponse.Builder().build())
            return
        }

        val reason: String? = when {
            number.isBlank() -> if (rules.blockHidden) "hidden number" else null
            else -> rules.matchingPrefix(number)?.let { "prefix $it" }
        }

        val response = if (reason != null) {
            Log.i(TAG, "Blocking $number — $reason")
            rules.logBlocked(number.ifBlank { "Unknown" }, reason)
            CallResponse.Builder()
                .setDisallowCall(true)       // don't let it through
                .setRejectCall(true)         // hang up instead of silently dropping
                .setSkipCallLog(false)       // keep it in the system call log
                .setSkipNotification(true)   // no missed-call notification
                .build()
        } else {
            CallResponse.Builder().build()   // allow
        }
        rules.logSeen(number, if (reason != null) "BLOCKED ($reason)" else "ALLOWED (no prefix matched)")
        respondToCall(details, response)
    }

    companion object { private const val TAG = "PrefixBlocker" }
}
