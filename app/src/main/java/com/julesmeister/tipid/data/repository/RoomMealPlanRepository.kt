package com.julesmeister.tipid.data.repository

import com.julesmeister.tipid.data.local.mealplan.MealPlanDao
import com.julesmeister.tipid.data.local.mealplan.toDomain
import com.julesmeister.tipid.data.local.mealplan.toEntity
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.repository.MealPlanRange
import com.julesmeister.tipid.domain.repository.MealPlanRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.julesmeister.tipid.data.local.household.HouseholdIdentity

@Singleton
class RoomMealPlanRepository @Inject constructor(
    private val dao: MealPlanDao,
    private val identity: HouseholdIdentity? = null
) : MealPlanRepository {

    override fun observeRange(
        range: MealPlanRange
    ): Flow<List<MealPlan>> =
        dao.observeRange(
            startEpochDay = range.start.toEpochDay(),
            endEpochDay = range.endInclusive.toEpochDay()
        ).map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    override fun observeMeal(
        id: String
    ): Flow<MealPlan?> =
        dao.observeById(id).map { entity ->
            entity?.toDomain()
        }

    override suspend fun upsert(
        mealPlan: MealPlan
    ) {
        require(mealPlan.title.isNotBlank()) {
            "Meal-plan title cannot be blank."
        }
        require(mealPlan.servings > 0) {
            "Meal-plan servings must be greater than zero."
        }

        val who = identity?.current()
        val previous = dao.observeById(mealPlan.id).first()
        dao.upsert(
            mealPlan.toEntity().copy(
                householdId = who?.householdId ?: previous?.householdId,
                updatedByMemberId = who?.memberId ?: previous?.updatedByMemberId,
                revision = (previous?.revision ?: 0) + 1,
                syncState = null
            )
        )
    }

    override suspend fun delete(
        id: String
    ) {
        dao.deleteById(id)
    }

    override suspend fun deleteAll() {
        dao.deleteAll()
    }
}
