package com.julesmeister.tipid.di

import com.julesmeister.tipid.data.local.mealplan.MealPlanDao
import com.julesmeister.tipid.data.local.MIGRATION_1_2

import android.content.Context
import androidx.room.Room
import com.julesmeister.tipid.data.local.TipidDatabase
import com.julesmeister.tipid.data.local.dao.GroceryDao
import com.julesmeister.tipid.data.local.dao.PantryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideTipidDatabase(
        @ApplicationContext context: Context
    ): TipidDatabase {
        return Room.databaseBuilder(
            context,
            TipidDatabase::class.java,
            TipidDatabase.DATABASE_NAME
        ).addMigrations(MIGRATION_1_2)
            .build()
    }

    @Provides
    fun providePantryDao(
        database: TipidDatabase
    ): PantryDao {
        return database.pantryDao()
    }

    @Provides
    fun provideGroceryDao(
        database: TipidDatabase
    ): GroceryDao {
        return database.groceryDao()
    }

    @Provides
    fun provideMealPlanDao(
        database: TipidDatabase
    ): MealPlanDao = database.mealPlanDao()
}
