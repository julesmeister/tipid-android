package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_4_5: Migration = object : Migration(4, 5) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE grocery_items ADD COLUMN source TEXT NOT NULL DEFAULT 'MANUAL'")
        database.execSQL("ALTER TABLE grocery_items ADD COLUMN sourceRecipeId TEXT")
        database.execSQL("ALTER TABLE grocery_items ADD COLUMN sourceRecipeName TEXT")
        database.execSQL("ALTER TABLE grocery_items ADD COLUMN requiredQuantity REAL")
        database.execSQL("ALTER TABLE grocery_items ADD COLUMN pantryQuantityAtCreation REAL")
        database.execSQL("ALTER TABLE grocery_items ADD COLUMN suggestedPurchaseQuantity REAL")
    }
}
