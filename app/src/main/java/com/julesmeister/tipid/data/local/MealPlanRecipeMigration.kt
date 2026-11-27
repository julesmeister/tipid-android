package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds recipe identity and Pantry-readiness snapshots to MealPlan rows.
 *
 * Existing manually created plans remain valid with null recipe snapshots.
 */
val MIGRATION_5_6: Migration =
    object : Migration(5, 6) {

        override fun migrate(
            database: SupportSQLiteDatabase
        ) {
            database.execSQL(
                """
                ALTER TABLE meal_plans
                ADD COLUMN recipeId TEXT
                """.trimIndent()
            )

            database.execSQL(
                """
                ALTER TABLE meal_plans
                ADD COLUMN pantryCoverageAtPlanning INTEGER
                """.trimIndent()
            )

            database.execSQL(
                """
                ALTER TABLE meal_plans
                ADD COLUMN missingIngredientCountAtPlanning INTEGER
                """.trimIndent()
            )
        }
    }
