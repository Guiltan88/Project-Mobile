package com.example.pilahkita.core.session

/**
 * Decides whether a failed Supabase refresh response proves that the stored
 * refresh token is no longer usable. Network and server failures are transient
 * and must not erase the locally encrypted session.
 */
object SessionRefreshPolicy {
    fun shouldClearSession(statusCode: Int): Boolean =
        statusCode == 400 || statusCode == 401 || statusCode == 403
}
