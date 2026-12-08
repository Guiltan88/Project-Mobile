package com.example.pilahkita.core.session

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pilahkita.domain.model.AuthSession
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionManagerInstrumentedTest {
    private lateinit var manager: SessionManager

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        manager = SessionManager(context)
        manager.clearSession()
    }

    @After
    fun tearDown() {
        manager.clearSession()
    }

    @Test
    fun encryptedSessionCanBeSavedAndRestored() {
        val expected = AuthSession(
            accessToken = "test-access-token",
            refreshToken = "test-refresh-token",
            userId = "test-user-id",
            email = "tester@example.com",
            expiresAtEpochSeconds = System.currentTimeMillis() / 1000L + 600L
        )

        manager.saveSession(expected)

        assertEquals(expected, manager.getSession())
        assertTrue(manager.isLogin())
        assertTrue(manager.hasValidAccessToken())
    }

    @Test
    fun clearSessionRemovesTokensAndLoginFlag() {
        manager.saveSession(
            AuthSession(
                accessToken = "access",
                refreshToken = "refresh",
                userId = "user",
                email = "tester@example.com",
                expiresAtEpochSeconds = System.currentTimeMillis() / 1000L + 600L
            )
        )

        manager.clearSession()

        assertNull(manager.getSession())
        assertFalse(manager.isLogin())
        assertFalse(manager.hasValidAccessToken())
    }

    @Test
    fun nearlyExpiredAccessTokenIsNotConsideredValid() {
        manager.saveSession(
            AuthSession(
                accessToken = "access",
                refreshToken = "refresh",
                userId = "user",
                email = null,
                expiresAtEpochSeconds = System.currentTimeMillis() / 1000L + 30L
            )
        )

        assertFalse(manager.hasValidAccessToken())
        assertEquals("refresh", manager.getSession()?.refreshToken)
    }
}
