package com.julesmeister.tipid.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.household.HouseholdDao
import com.julesmeister.tipid.data.local.household.HouseholdEntity
import com.julesmeister.tipid.data.local.household.HouseholdMemberEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HouseholdUiState(
    val id: String,
    val name: String,
    val members: List<HouseholdMemberEntity>
)

internal fun householdMembersLabel(count: Int): String =
    if (count == 1) "1 member" else count.toString() + " members"

@HiltViewModel
class HouseholdViewModel @Inject constructor(
    private val dao: HouseholdDao
) : ViewModel() {
    val household: StateFlow<HouseholdUiState?> =
        combine(dao.observeHousehold(), dao.observeMembers()) { household, members ->
            if (household == null) {
                null
            } else {
                val mine = members.filter { it.householdId == household.id }
                HouseholdUiState(household.id, household.name, mine)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    fun create(name: String) {
        val clean = name.trim().take(40)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            if (dao.householdCount() > 0) return@launch
            val now = System.currentTimeMillis()
            val id = UUID.randomUUID().toString()
            val owner = HouseholdMemberEntity(UUID.randomUUID().toString(), id, "You", true, now)
            dao.createWithOwner(HouseholdEntity(id, clean, now, now), owner)
        }
    }

    fun rename(id: String, name: String) {
        val clean = name.trim().take(40)
        if (clean.isEmpty()) return
        viewModelScope.launch { dao.rename(id, clean, System.currentTimeMillis()) }
    }

    fun addMember(householdId: String, name: String) {
        val clean = name.trim().take(40)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            if (dao.memberCount(householdId) >= 12) return@launch
            val member = HouseholdMemberEntity(
                UUID.randomUUID().toString(), householdId, clean, false, System.currentTimeMillis()
            )
            dao.upsertMember(member)
        }
    }

    fun removeMember(memberId: String) {
        viewModelScope.launch { dao.removeMember(memberId) }
    }

    fun delete() {
        viewModelScope.launch { dao.deleteHouseholds() }
    }
}
