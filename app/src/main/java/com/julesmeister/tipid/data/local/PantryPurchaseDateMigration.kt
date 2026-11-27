package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds an optional purchase date to existing pantry rows.
 *
 * Existing rows remain valid with a null purchaseDateEpochDay. The technical
 * createdAtEpochMillis field is intentionally not interpreted as purchase data.
 */
val MIGRATION_2_3: Migration =
    object : Migration(2, 3) {

        override fun migrate(
            database: SupportSQLiteDatabase
        ) {
            database.execSQL(
                """
                ALTER TABLE pantry_items
                ADD COLUMN purchaseDateEpochDay INTEGER
                """.trimIndent()
            )
        }
    }
