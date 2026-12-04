package com.julesmeister.tipid.data.local
import com.julesmeister.tipid.data.local.recipe.RecipeFavoriteEntity
import com.julesmeister.tipid.data.local.recipe.RecipeStepEntity
import com.julesmeister.tipid.data.local.recipe.RecipeIngredientEntity
import com.julesmeister.tipid.data.local.recipe.RecipeEntity
import com.julesmeister.tipid.data.local.recipe.RecipeDao
import com.julesmeister.tipid.data.local.purchase.PurchaseSyncOutboxDao
import com.julesmeister.tipid.data.local.purchase.PurchaseSyncOutboxEntity

import com.julesmeister.tipid.data.local.cooking.CookingDao
import com.julesmeister.tipid.data.local.cooking.PantryConsumptionEntity
import com.julesmeister.tipid.data.local.cooking.CookedMealEntity
import com.julesmeister.tipid.data.local.mealplan.MealPlanDao
import com.julesmeister.tipid.data.local.mealplan.MealPlanEntity


import com.julesmeister.tipid.data.local.cooking.MealReactionDao
import com.julesmeister.tipid.data.local.cooking.MealReactionEntity
import com.julesmeister.tipid.data.local.household.HouseholdDao
import com.julesmeister.tipid.data.local.household.HouseholdEntity
import com.julesmeister.tipid.data.local.household.HouseholdMemberEntity

import androidx.room.Database
import androidx.room.AutoMigration
import com.julesmeister.tipid.data.local.photo.MealPhotoDao
import com.julesmeister.tipid.data.local.photo.MealPhotoEntity
import androidx.room.RoomDatabase
import com.julesmeister.tipid.data.local.dao.GroceryDao
import com.julesmeister.tipid.data.local.dao.PantryDao
import com.julesmeister.tipid.data.local.entity.GroceryEntity
import com.julesmeister.tipid.data.local.entity.PantryEntity
import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseDao
import com.julesmeister.tipid.data.local.purchase.PurchaseEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseItemEntity

@Database(
    entities = [PantryEntity::class,
        GroceryEntity::class,
        MealPlanEntity::class,
        PurchaseEntity::class,
        PurchaseItemEntity::class,
        PriceObservationEntity::class,
        CookedMealEntity::class,
        PantryConsumptionEntity::class,
        PurchaseSyncOutboxEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        RecipeStepEntity::class,
        RecipeFavoriteEntity::class,
          
          MealReactionEntity::class,
          HouseholdEntity::class,
          HouseholdMemberEntity::class,
            MealPhotoEntity::class
    ],
    version = 18,
    autoMigrations = [
        AutoMigration(from = 15, to = 16),
        AutoMigration(from = 16, to = 17),
        AutoMigration(from = 17, to = 18)
    ],
    exportSchema = true
)
abstract class TipidDatabase : RoomDatabase() {

    abstract fun pantryDao(): PantryDao

    abstract fun groceryDao(): GroceryDao

    abstract fun purchaseDao(): PurchaseDao
    abstract fun purchaseSyncOutboxDao(): PurchaseSyncOutboxDao

    companion object {
        const val DATABASE_NAME = "tipid.db"
    }

    abstract fun mealPlanDao(): MealPlanDao

    abstract fun cookingDao(): CookingDao

    abstract fun recipeDao(): RecipeDao
    
    abstract fun mealReactionDao(): MealReactionDao
    abstract fun householdDao(): HouseholdDao
    abstract fun mealPhotoDao(): MealPhotoDao
}
