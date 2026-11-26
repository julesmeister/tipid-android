package com.julesmeister.tipid.domain.model

data class UserProfile(
    val id: String,
    val username: String,
    val displayName: String,
    val email: String?
)
