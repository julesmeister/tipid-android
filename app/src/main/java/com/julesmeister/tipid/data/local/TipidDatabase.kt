package com.julesmeister.tipid.data.local

import com.julesmeister.tipid.data.local.mealplan.MealPlanDao
import com.julesmeister.tipid.data.local.mealplan.MealPlanEntity

import androidx.room.Database
import androidx.room.RoomDatabase
import com.julesmeister.tipid.data.local.dao.GroceryDao
import com.julesmeister.tipid.data.local.dao.PantryDao
import com.julesmeister.tipid.data.local.entity.GroceryEntity
import com.julesmeister.tipid.data.local.entity.PantryEntity

@Database(
    entities = [PantryEntity::class,
        GroceryEntity::class,
        MealPlanEntity::class],
    version = 2,
    exportSchema = true
)
abstract class TipidDatabase : RoomDatabase() {

    abstract fun pantryDao(): PantryDao

    abstract fun groceryDao(): GroceryDao

    companion object {
        const val DATABASE_NAME = "tipid.db"
    }

    abstract fun mealPlanDao(): MealPlanDao
}
