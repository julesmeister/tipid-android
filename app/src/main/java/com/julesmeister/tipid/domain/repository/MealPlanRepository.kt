package com.julesmeister.tipid.domain.repository

import com.julesmeister.tipid.domain.model.MealPlan
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

data class MealPlanRange(
    val start: LocalDate,
    val endInclusive: LocalDate
) {
    init {
        require(!endInclusive.isBefore(start)) {
            "Meal-plan range end must not be before its start."
        }
    }
}

interface MealPlanRepository {

    fun observeRange(
        range: MealPlanRange
    ): Flow<List<MealPlan>>

    fun observeMeal(
        id: String
    ): Flow<MealPlan?>

    suspend fun upsert(
        mealPlan: MealPlan
    )

    suspend fun delete(
        id: String
    )

    suspend fun deleteAll()
}
