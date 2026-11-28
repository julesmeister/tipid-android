package com.julesmeister.tipid.data.local.recipe

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds recipes, recipe_ingredients and recipe_steps. Existing tables are untouched. */
val MIGRATION_8_9: Migration = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS recipes (id TEXT NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL, servings INTEGER NOT NULL, artworkSeed INTEGER NOT NULL, source TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(id))")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_recipes_source ON recipes(source)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_recipes_name ON recipes(name)")
        db.execSQL("CREATE TABLE IF NOT EXISTS recipe_ingredients (id TEXT NOT NULL, recipeId TEXT NOT NULL, position INTEGER NOT NULL, productKey TEXT NOT NULL, displayName TEXT NOT NULL, quantity REAL NOT NULL, unit TEXT NOT NULL, optional INTEGER NOT NULL, PRIMARY KEY(id), FOREIGN KEY(recipeId) REFERENCES recipes(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_recipe_ingredients_recipeId ON recipe_ingredients(recipeId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_recipe_ingredients_productKey ON recipe_ingredients(productKey)")
        db.execSQL("CREATE TABLE IF NOT EXISTS recipe_steps (recipeId TEXT NOT NULL, position INTEGER NOT NULL, text TEXT NOT NULL, PRIMARY KEY(recipeId, position), FOREIGN KEY(recipeId) REFERENCES recipes(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_recipe_steps_recipeId ON recipe_steps(recipeId)")
    }
}
