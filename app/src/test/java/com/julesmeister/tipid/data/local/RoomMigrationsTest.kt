package com.julesmeister.tipid.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomMigrationsTest {
    private fun statementsOf(migration: Migration): String {
        val statements = mutableListOf<String>()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                statements.add(args[0].toString())
            }
            when (method.returnType) {
                java.lang.Boolean.TYPE -> false
                java.lang.Integer.TYPE -> 0
                java.lang.Long.TYPE -> 0L
                else -> null
            }
        } as SupportSQLiteDatabase
        migration.migrate(db)
        return statements.joinToString(" ")
    }

    private fun schemaText(version: Int): String {
        val name = "schemas/com.julesmeister.tipid.data.local.TipidDatabase/" + version + ".json"
        val file = listOf(File(name), File("app/" + name)).firstOrNull { it.isFile }
        requireNotNull(file) { "Exported schema not found: " + name }
        return file.readText().filterNot { it.isWhitespace() }
    }

    private fun table(name: String): String = "\"tableName\":\"" + name + "\""

    private fun column(name: String): String = "\"columnName\":\"" + name + "\""

    @Test
    fun migrationsFormAnUnbrokenChain() {
        assertEquals(10, MIGRATION_10_11.startVersion)
        assertEquals(11, MIGRATION_10_11.endVersion)
        assertEquals(11, MIGRATION_11_12.startVersion)
        assertEquals(12, MIGRATION_11_12.endVersion)
        assertEquals(12, MIGRATION_12_13.startVersion)
        assertEquals(13, MIGRATION_12_13.endVersion)
    }

    @Test
    fun ratingsMigrationBuildsTheExportedTable() {
        val sql = statementsOf(MIGRATION_10_11)
        val exported = schemaText(11)
        assertTrue(sql.contains("cooked_meal_ratings"))
        assertTrue(exported.contains(table("cooked_meal_ratings")))
        val names = listOf("cookedMealId", "recipeId", "recipeName", "stars", "review", "updatedAtEpochMillis")
        for (name in names) {
            assertTrue("Migration misses " + name, sql.contains(name))
            assertTrue("Schema 11 misses " + name, exported.contains(column(name)))
        }
    }

    @Test
    fun reactionsMigrationBuildsTheExportedTable() {
        val sql = statementsOf(MIGRATION_11_12)
        val exported = schemaText(12)
        assertTrue(sql.contains("meal_reactions"))
        assertTrue(exported.contains(table("meal_reactions")))
        val names = listOf("mealKey", "title", "favorite", "stars", "review", "updatedAtEpochMillis")
        for (name in names) {
            assertTrue("Migration misses " + name, sql.contains(name))
            assertTrue("Schema 12 misses " + name, exported.contains(column(name)))
        }
    }

    @Test
    fun exportedSchemasGainOneTablePerVersion() {
        assertFalse(schemaText(10).contains(table("cooked_meal_ratings")))
        assertTrue(schemaText(11).contains(table("cooked_meal_ratings")))
        assertFalse(schemaText(11).contains(table("meal_reactions")))
        assertTrue(schemaText(12).contains(table("cooked_meal_ratings")))
        assertTrue(schemaText(12).contains(table("meal_reactions")))
        assertTrue(schemaText(12).contains("\"version\":12"))
    }

    @Test
    fun migration1213FoldsRatingsIntoReactions() {
        val sql = statementsOf(MIGRATION_12_13)
        assertTrue(sql.contains("INSERT OR REPLACE INTO meal_reactions"))
        assertTrue(sql.contains("FROM cooked_meal_ratings"))
        assertTrue(sql.contains("DROP TABLE IF EXISTS cooked_meal_ratings"))
        assertTrue(sql.contains("'cooked:' || cookedMealId"))
    }

    @Test
    fun schema13HasOneRatingStore() {
        val exported = schemaText(13)
        assertFalse(exported.contains(table("cooked_meal_ratings")))
        assertTrue(exported.contains(table("meal_reactions")))
        assertTrue(exported.contains("\"version\":13"))
    }

    @Test
    fun migration1314CreatesHouseholdTables() {
        assertEquals(13, MIGRATION_13_14.startVersion)
        assertEquals(14, MIGRATION_13_14.endVersion)
        val sql = statementsOf(MIGRATION_13_14)
        val exported = schemaText(14)
        assertTrue(sql.contains("households"))
        assertTrue(sql.contains("household_members"))
        assertTrue(sql.contains("index_household_members_householdId"))
        assertTrue(exported.contains(table("households")))
        assertTrue(exported.contains(table("household_members")))
        val names = listOf("displayName", "isOwner", "householdId", "createdAtEpochMillis")
        for (name in names) {
            assertTrue("Migration misses " + name, sql.contains(name))
            assertTrue("Schema 14 misses " + name, exported.contains(column(name)))
        }
        assertTrue(exported.contains("\"version\":14"))
    }

    @Test
    fun migration1415AddsTheArchivedColumn() {
        assertEquals(14, MIGRATION_14_15.startVersion)
        assertEquals(15, MIGRATION_14_15.endVersion)
        val sql = statementsOf(MIGRATION_14_15)
        assertTrue(sql.contains("ALTER TABLE recipes ADD COLUMN archived"))
        assertTrue(sql.contains("DEFAULT 0"))
        val exported = schemaText(15)
        assertTrue(exported.contains(column("archived")))
        assertTrue(exported.contains("\"version\":15"))
    }
}
