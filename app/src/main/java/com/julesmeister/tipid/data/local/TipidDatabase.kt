package com.julesmeister.tipid.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.julesmeister.tipid.data.local.dao.GroceryDao
import com.julesmeister.tipid.data.local.dao.PantryDao
import com.julesmeister.tipid.data.local.entity.GroceryEntity
import com.julesmeister.tipid.data.local.entity.PantryEntity

@Database(
    entities = [
        PantryEntity::class,
        GroceryEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TipidDatabase : RoomDatabase() {

    abstract fun pantryDao(): PantryDao

    abstract fun groceryDao(): GroceryDao

    companion object {
        const val DATABASE_NAME = "tipid.db"
    }
}