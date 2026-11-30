package com.julesmeister.tipid.data.local.household

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "households")
data class HouseholdEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "household_members",
    foreignKeys = [
        ForeignKey(
            entity = HouseholdEntity::class,
            parentColumns = ["id"],
            childColumns = ["householdId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["householdId"])]
)
data class HouseholdMemberEntity(
    @PrimaryKey val id: String,
    val householdId: String,
    val displayName: String,
    val isOwner: Boolean,
    val createdAtEpochMillis: Long,
    /** Cognito subject, set by the backend after an invite is accepted. Never trusted locally. */
    val accountSubject: String? = null
)
