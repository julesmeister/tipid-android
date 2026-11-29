package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the local household and its members. Sharing and invitations come later. */
val MIGRATION_13_14: Migration = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS households (" +
                "id TEXT NOT NULL, name TEXT NOT NULL, " +
                "createdAtEpochMillis INTEGER NOT NULL, " +
                "updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(id))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS household_members (" +
                "id TEXT NOT NULL, householdId TEXT NOT NULL, " +
                "displayName TEXT NOT NULL, isOwner INTEGER NOT NULL, " +
                "createdAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(id), " +
                "FOREIGN KEY(householdId) REFERENCES households(id) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_household_members_householdId " +
                "ON household_members(householdId)"
        )
    }
}
