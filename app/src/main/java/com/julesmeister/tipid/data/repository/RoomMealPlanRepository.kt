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
import kotlinx.coroutines.flow.map

@Singleton
class RoomMealPlanRepository @Inject constructor(
    private val dao: MealPlanDao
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

        dao.upsert(mealPlan.toEntity())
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
