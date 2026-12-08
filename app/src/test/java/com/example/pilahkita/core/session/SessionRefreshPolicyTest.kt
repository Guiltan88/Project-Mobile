package com.example.pilahkita.core.session

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionRefreshPolicyTest {
    @Test
    fun rejectedRefreshCredentialsClearTheStoredSession() {
        assertTrue(SessionRefreshPolicy.shouldClearSession(400))
        assertTrue(SessionRefreshPolicy.shouldClearSession(401))
        assertTrue(SessionRefreshPolicy.shouldClearSession(403))
    }

    @Test
    fun transientFailuresKeepTheStoredSessionForRetry() {
        listOf(0, 408, 429, 500, 502, 503, 504).forEach { statusCode ->
            assertFalse(
                "HTTP $statusCode must not erase an encrypted session",
                SessionRefreshPolicy.shouldClearSession(statusCode)
            )
        }
    }

    @Test
    fun successfulStatusesNeverClearTheSession() {
        listOf(200, 201, 204).forEach { statusCode ->
            assertFalse(SessionRefreshPolicy.shouldClearSession(statusCode))
        }
    }
}
