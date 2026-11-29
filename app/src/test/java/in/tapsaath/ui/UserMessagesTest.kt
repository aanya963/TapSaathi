package `in`.tapsaath.ui

import `in`.tapsaath.R
import `in`.tapsaath.data.recognitionLocaleOrDefault
import org.junit.Assert.assertEquals
import org.junit.Test

class UserMessagesTest {
    @Test fun screenErrorCodesBecomeReadableMessages() {
        assertEquals(R.string.screen_error_no_frame, screenErrorMessage("NO_FRAME"))
        assertEquals(R.string.screen_error_sensitive, screenErrorMessage("SENSITIVE_SCREEN_BLOCKED"))
        assertEquals(R.string.screen_error_blank, screenErrorMessage("SCREEN_BLANK_OR_PROTECTED"))
        assertEquals(R.string.screen_error_wait, screenErrorMessage("WAIT_BETWEEN_ANALYSES"))
        assertEquals(R.string.screen_error_wait, screenErrorMessage("RATE_LIMITED"))
        assertEquals(R.string.screen_error_quota, screenErrorMessage("QUOTA_EXHAUSTED"))
        assertEquals(R.string.screen_error_connection, screenErrorMessage("UNAUTHORIZED"))
        assertEquals(R.string.screen_error_paused, screenErrorMessage("GUIDANCE_PAUSED"))
    }

    @Test fun aiFailuresDoNotBlameTheInternet() {
        for (code in listOf("INVALID_MODEL_RESPONSE", "INVALID_RESPONSE", "UPSTREAM_UNAVAILABLE", "UPSTREAM_TIMEOUT"))
            assertEquals(R.string.screen_error_ai, screenErrorMessage(code))
    }

    @Test fun unknownCodeUsesGeneralMessage() {
        assertEquals(R.string.screen_error_general, screenErrorMessage("SOMETHING_NEW"))
    }

    @Test fun onlySupportedSpeechLanguagesAreRestored() {
        assertEquals("en-IN", recognitionLocaleOrDefault("en-IN"))
        assertEquals("hi-IN", recognitionLocaleOrDefault(null))
        assertEquals("hi-IN", recognitionLocaleOrDefault("xx"))
    }
}
