package com.julesmeister.tipid.di

import com.julesmeister.tipid.data.repository.RoomRecipeRepository
import com.julesmeister.tipid.domain.repository.RecipeRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RecipeRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRecipeRepository(
        implementation: RoomRecipeRepository
    ): RecipeRepository
}
