package com.julesmeister.tipid.di

import com.julesmeister.tipid.data.local.cooking.MealReactionDao
import com.julesmeister.tipid.data.local.household.HouseholdDao
import com.julesmeister.tipid.data.local.recipe.RecipeDao

import com.julesmeister.tipid.data.local.cooking.CookingDao
import com.julesmeister.tipid.data.local.MIGRATION_6_7
import com.julesmeister.tipid.data.local.MIGRATION_5_6
import com.julesmeister.tipid.data.local.MIGRATION_4_5
import com.julesmeister.tipid.data.local.mealplan.MealPlanDao
import com.julesmeister.tipid.data.local.MIGRATION_1_2
import com.julesmeister.tipid.data.local.MIGRATION_2_3
import com.julesmeister.tipid.data.local.MIGRATION_3_4
import com.julesmeister.tipid.data.local.purchase.PurchaseDao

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
        ).addMigrations(MIGRATION_6_7, MIGRATION_5_6, MIGRATION_4_5, 
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4
        )
            .addMigrations(com.julesmeister.tipid.data.local.purchase.MIGRATION_7_8)
            .addMigrations(com.julesmeister.tipid.data.local.recipe.MIGRATION_8_9)
            .addMigrations(com.julesmeister.tipid.data.local.recipe.MIGRATION_9_10)
            .addMigrations(com.julesmeister.tipid.data.local.MIGRATION_10_11)
            .addMigrations(com.julesmeister.tipid.data.local.MIGRATION_11_12)
            .addMigrations(com.julesmeister.tipid.data.local.MIGRATION_12_13)
            .addMigrations(com.julesmeister.tipid.data.local.MIGRATION_13_14)
            .addMigrations(com.julesmeister.tipid.data.local.MIGRATION_14_15)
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
    fun providePurchaseDao(
        database: TipidDatabase
    ): PurchaseDao = database.purchaseDao()

    @Provides
    fun provideMealPlanDao(
        database: TipidDatabase
    ): MealPlanDao = database.mealPlanDao()

    @Provides
    fun provideCookingDao(
        database: TipidDatabase
    ): CookingDao = database.cookingDao()

    @Provides
    fun provideRecipeDao(
        database: TipidDatabase
    ): RecipeDao = database.recipeDao()


    @Provides
    fun provideMealReactionDao(
        database: TipidDatabase
    ): MealReactionDao = database.mealReactionDao()

    @Provides
    fun provideHouseholdDao(
        database: TipidDatabase
    ): HouseholdDao = database.householdDao()
}
