package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2: Migration =
    object : Migration(1, 2) {

        override fun migrate(
            database: SupportSQLiteDatabase
        ) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS meal_plans (
                    id TEXT NOT NULL,
                    dateEpochDay INTEGER NOT NULL,
                    slot TEXT NOT NULL,
                    title TEXT NOT NULL,
                    servings INTEGER NOT NULL,
                    note TEXT,
                    createdAtEpochMilli INTEGER NOT NULL,
                    updatedAtEpochMilli INTEGER NOT NULL,
                    PRIMARY KEY(id)
                )
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS index_meal_plans_dateEpochDay
                ON meal_plans(dateEpochDay)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS index_meal_plans_dateEpochDay_slot
                ON meal_plans(dateEpochDay, slot)
                """.trimIndent()
            )
        }
    }
