package com.julesmeister.tipid.domain.repository

import com.julesmeister.tipid.domain.model.UserProfile

interface UserProfileRepository {

    suspend fun me(): Result<UserProfile?>

    suspend fun completeProfile(
        username: String,
        displayName: String
    ): Result<UserProfile>
}
