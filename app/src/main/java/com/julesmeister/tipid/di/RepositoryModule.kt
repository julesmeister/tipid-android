package com.julesmeister.tipid.di

import com.julesmeister.tipid.data.repository.ApolloUserProfileRepository
import com.julesmeister.tipid.data.repository.RoomGroceryRepository
import com.julesmeister.tipid.data.repository.RoomPantryRepository
import com.julesmeister.tipid.domain.repository.GroceryRepository
import com.julesmeister.tipid.domain.repository.PantryRepository
import com.julesmeister.tipid.domain.repository.UserProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPantryRepository(
        implementation:
            RoomPantryRepository
    ): PantryRepository

    @Binds
    @Singleton
    abstract fun bindGroceryRepository(
        implementation:
            RoomGroceryRepository
    ): GroceryRepository

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(
        implementation:
            ApolloUserProfileRepository
    ): UserProfileRepository
}
