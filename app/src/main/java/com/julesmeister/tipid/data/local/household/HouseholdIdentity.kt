package com.julesmeister.tipid.data.local.household

import com.julesmeister.tipid.data.local.TipidDatabase
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/** Household and member that local changes are attributed to. */
data class HouseholdWriter(val householdId: String?, val memberId: String?)

/**
 * Until accounts are linked by the backend, this device writes as the household owner.
 * The server must derive the real author from the Cognito token, never from these values.
 */
@Singleton
class HouseholdIdentity @Inject constructor(database: TipidDatabase) {
    private val dao = database.householdDao()

    suspend fun current(): HouseholdWriter {
        val household = dao.observeHousehold().first() ?: return HouseholdWriter(null, null)
        val owner = dao.observeMembers().first()
            .firstOrNull { it.householdId == household.id && it.isOwner }
        return HouseholdWriter(household.id, owner?.id)
    }
}
