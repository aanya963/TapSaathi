package `in`.tapsaath.ui

import `in`.tapsaath.R

/** Turns internal screen-guidance error codes into text a person can act on. */
fun screenErrorMessage(code: String): Int = when (code) {
    "NO_FRAME" -> R.string.screen_error_no_frame
    "SENSITIVE_SCREEN_BLOCKED" -> R.string.screen_error_sensitive
    "SCREEN_BLANK_OR_PROTECTED" -> R.string.screen_error_blank
    "WAIT_BETWEEN_ANALYSES", "RATE_LIMITED" -> R.string.screen_error_wait
    "QUOTA_EXHAUSTED" -> R.string.screen_error_quota
    "SETUP_REQUIRED", "UNAUTHORIZED", "MODEL_UNAVAILABLE", "CONNECTION_FAILED" -> R.string.screen_error_connection
    "GUIDANCE_PAUSED" -> R.string.screen_error_paused
    "INVALID_MODEL_RESPONSE", "INVALID_RESPONSE", "UPSTREAM_UNAVAILABLE", "UPSTREAM_TIMEOUT" -> R.string.screen_error_ai
    else -> R.string.screen_error_general
}
