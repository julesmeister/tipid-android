package com.julesmeister.tipid.data.local.recipe

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds recipe_favorites. Existing tables are untouched. */
val MIGRATION_9_10: Migration = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS recipe_favorites (" +
                "recipeId TEXT NOT NULL, " +
                "createdAtEpochMillis INTEGER NOT NULL, " +
                "PRIMARY KEY(recipeId))"
        )
    }
}
