package com.julesmeister.tipid.data.local.household

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HouseholdDao {
    @Query("SELECT * FROM households ORDER BY createdAtEpochMillis LIMIT 1")
    abstract fun observeHousehold(): Flow<HouseholdEntity?>

    @Query("SELECT * FROM household_members ORDER BY isOwner DESC, createdAtEpochMillis")
    abstract fun observeMembers(): Flow<List<HouseholdMemberEntity>>

    @Query("SELECT COUNT(*) FROM households")
    abstract suspend fun householdCount(): Int

    @Query("SELECT COUNT(*) FROM household_members WHERE householdId = :householdId")
    abstract suspend fun memberCount(householdId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertHousehold(household: HouseholdEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMember(member: HouseholdMemberEntity)

    @Query("UPDATE households SET name = :name, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    abstract suspend fun rename(id: String, name: String, updatedAt: Long)

    @Query("DELETE FROM household_members WHERE id = :id AND isOwner = 0")
    abstract suspend fun removeMember(id: String)

    @Query("DELETE FROM households")
    abstract suspend fun deleteHouseholds()

    @Transaction
    open suspend fun createWithOwner(household: HouseholdEntity, owner: HouseholdMemberEntity) {
        upsertHousehold(household)
        upsertMember(owner)
    }
}
