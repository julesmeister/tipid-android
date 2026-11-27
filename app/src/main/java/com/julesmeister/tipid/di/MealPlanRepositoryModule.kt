package com.julesmeister.tipid.di

import com.julesmeister.tipid.data.repository.RoomMealPlanRepository
import com.julesmeister.tipid.domain.repository.MealPlanRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MealPlanRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMealPlanRepository(
        implementation: RoomMealPlanRepository
    ): MealPlanRepository
}
