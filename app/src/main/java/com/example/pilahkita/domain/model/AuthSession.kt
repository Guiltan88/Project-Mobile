package com.example.pilahkita.domain.model

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String?,
    val email: String?,
    val expiresAtEpochSeconds: Long
)
