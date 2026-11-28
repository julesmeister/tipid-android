package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds cooked_meal_ratings: one 1-5 rating and optional review per cooked meal. */
val MIGRATION_10_11: Migration = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS cooked_meal_ratings (" +
                "cookedMealId TEXT NOT NULL, " +
                "recipeId TEXT NOT NULL, " +
                "recipeName TEXT NOT NULL, " +
                "stars INTEGER NOT NULL, " +
                "review TEXT, " +
                "updatedAtEpochMillis INTEGER NOT NULL, " +
                "PRIMARY KEY(cookedMealId), " +
                "FOREIGN KEY(cookedMealId) REFERENCES cooked_meals(id) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
    }
}
