package com.julesmeister.tipid.data.local
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
val MIGRATION_11_12: Migration = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS meal_reactions (" +
                "mealKey TEXT NOT NULL, " +
                "title TEXT NOT NULL, " +
                "favorite INTEGER NOT NULL, " +
                "stars INTEGER NOT NULL, " +
                "review TEXT, " +
                "updatedAtEpochMillis INTEGER NOT NULL, " +
                "PRIMARY KEY(mealKey))"
        )
    }
}
