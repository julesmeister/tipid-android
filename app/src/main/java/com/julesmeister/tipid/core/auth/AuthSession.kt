package com.julesmeister.tipid.core.auth

data class AuthSession(
    val isAuthenticated: Boolean,
    val accessToken: String?,
    val email: String? = null
)
