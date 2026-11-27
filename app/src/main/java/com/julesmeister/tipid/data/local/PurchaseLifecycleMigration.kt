package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds durable purchases, receipt line items and normalized price observations.
 *
 * Existing Pantry, Grocery and MealPlan rows are preserved. New tables start
 * empty because older Pantry rows do not contain sufficient receipt provenance
 * to reconstruct purchases safely.
 */
val MIGRATION_3_4: Migration =
    object : Migration(3, 4) {

        override fun migrate(
            database: SupportSQLiteDatabase
        ) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS purchases (
                    id TEXT NOT NULL PRIMARY KEY,
                    storeName TEXT,
                    purchasedAtEpochDay INTEGER NOT NULL,
                    currency TEXT NOT NULL,
                    declaredTotal REAL,
                    source TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_purchases_purchasedAtEpochDay
                ON purchases(purchasedAtEpochDay)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_purchases_createdAtEpochMillis
                ON purchases(createdAtEpochMillis)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS purchase_items (
                    id TEXT NOT NULL PRIMARY KEY,
                    purchaseId TEXT NOT NULL,
                    pantryItemId TEXT,
                    name TEXT NOT NULL,
                    normalizedName TEXT NOT NULL,
                    quantity REAL NOT NULL,
                    unit TEXT NOT NULL,
                    category TEXT NOT NULL,
                    linePrice REAL,
                    estimatedShelfLifeDays INTEGER,
                    estimatedExpiryEpochDay INTEGER,
                    FOREIGN KEY(purchaseId)
                        REFERENCES purchases(id)
                        ON UPDATE NO ACTION
                        ON DELETE CASCADE
                )
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_purchase_items_purchaseId
                ON purchase_items(purchaseId)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_purchase_items_pantryItemId
                ON purchase_items(pantryItemId)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_purchase_items_normalizedName
                ON purchase_items(normalizedName)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS price_observations (
                    id TEXT NOT NULL PRIMARY KEY,
                    purchaseId TEXT NOT NULL,
                    purchaseItemId TEXT NOT NULL,
                    normalizedName TEXT NOT NULL,
                    displayName TEXT NOT NULL,
                    storeName TEXT NOT NULL,
                    currency TEXT NOT NULL,
                    packQuantity REAL NOT NULL,
                    unit TEXT NOT NULL,
                    packPrice REAL NOT NULL,
                    unitPrice REAL NOT NULL,
                    observedAtEpochDay INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(purchaseId)
                        REFERENCES purchases(id)
                        ON UPDATE NO ACTION
                        ON DELETE CASCADE,
                    FOREIGN KEY(purchaseItemId)
                        REFERENCES purchase_items(id)
                        ON UPDATE NO ACTION
                        ON DELETE CASCADE
                )
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_price_observations_purchaseId
                ON price_observations(purchaseId)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_price_observations_purchaseItemId
                ON price_observations(purchaseItemId)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_price_observations_normalizedName
                ON price_observations(normalizedName)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_price_observations_storeName
                ON price_observations(storeName)
                """.trimIndent()
            )

            database.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                    index_price_observations_observedAtEpochDay
                ON price_observations(observedAtEpochDay)
                """.trimIndent()
            )
        }
    }
