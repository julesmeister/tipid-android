package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_6_7: Migration =
    object : Migration(6, 7) {

        override fun migrate(
            db: SupportSQLiteDatabase
        ) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS cooked_meals (
                    id TEXT NOT NULL PRIMARY KEY,
                    mealPlanId TEXT NOT NULL,
                    recipeId TEXT NOT NULL,
                    recipeName TEXT NOT NULL,
                    servings INTEGER NOT NULL,
                    cookedAtEpochMillis INTEGER NOT NULL,
                    actualCost REAL,
                    costComplete INTEGER NOT NULL
                )
                """.trimIndent()
            )

            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_cooked_meals_mealPlanId ON cooked_meals(mealPlanId)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_cooked_meals_recipeId ON cooked_meals(recipeId)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_cooked_meals_cookedAtEpochMillis ON cooked_meals(cookedAtEpochMillis)"
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS pantry_consumptions (
                    id TEXT NOT NULL PRIMARY KEY,
                    cookedMealId TEXT NOT NULL,
                    pantryItemId TEXT NOT NULL,
                    purchaseId TEXT,
                    purchaseItemId TEXT,
                    ingredientKey TEXT NOT NULL,
                    ingredientName TEXT NOT NULL,
                    quantity REAL NOT NULL,
                    unit TEXT NOT NULL,
                    unitCost REAL,
                    cost REAL,
                    FOREIGN KEY(cookedMealId)
                        REFERENCES cooked_meals(id)
                        ON UPDATE NO ACTION
                        ON DELETE CASCADE
                )
                """.trimIndent()
            )

            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_pantry_consumptions_cookedMealId ON pantry_consumptions(cookedMealId)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_pantry_consumptions_pantryItemId ON pantry_consumptions(pantryItemId)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_pantry_consumptions_purchaseId ON pantry_consumptions(purchaseId)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_pantry_consumptions_purchaseItemId ON pantry_consumptions(purchaseItemId)"
            )
        }
    }
