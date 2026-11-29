package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Folds cooked_meal_ratings into meal_reactions as "cooked:" + id, then drops the old table. */
val MIGRATION_12_13: Migration = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT OR REPLACE INTO meal_reactions " +
                "(mealKey, title, favorite, stars, review, updatedAtEpochMillis) " +
                "SELECT 'cooked:' || cookedMealId, recipeName, 0, stars, review, " +
                "updatedAtEpochMillis FROM cooked_meal_ratings"
        )
        db.execSQL("DROP TABLE IF EXISTS cooked_meal_ratings")
    }
}
