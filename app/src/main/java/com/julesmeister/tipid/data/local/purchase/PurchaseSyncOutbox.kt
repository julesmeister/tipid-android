package com.julesmeister.tipid.data.local.purchase

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(
    tableName = "purchase_sync_outbox",
    foreignKeys = [ForeignKey(entity = PurchaseEntity::class, parentColumns = ["id"],
        childColumns = ["purchaseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["ownerSubject", "status", "attempts"])]
)
data class PurchaseSyncOutboxEntity(
    @PrimaryKey val purchaseId: String,
    val ownerSubject: String,
    val status: String,
    val attempts: Int,
    val queuedAtEpochMillis: Long,
    val lastFailure: String?
)

@Dao
interface PurchaseSyncOutboxDao {
    @Insert
    suspend fun enqueue(row: PurchaseSyncOutboxEntity)

    @Query("""SELECT * FROM purchase_sync_outbox WHERE ownerSubject = :owner
        AND status IN ('PENDING', 'FAILED_RETRYABLE')
        ORDER BY attempts, queuedAtEpochMillis, purchaseId LIMIT :limit""")
    suspend fun pending(owner: String, limit: Int): List<PurchaseSyncOutboxEntity>

    @Query("SELECT * FROM purchases WHERE id = :id LIMIT 1")
    suspend fun purchase(id: String): PurchaseEntity?

    @Query("""UPDATE purchase_sync_outbox
        SET status = :status, attempts = attempts + 1, lastFailure = :failure
        WHERE purchaseId = :id AND ownerSubject = :owner
        AND status IN ('PENDING', 'FAILED_RETRYABLE')""")
    suspend fun finishAttempt(id: String, owner: String, status: String, failure: String?)
}

val MIGRATION_7_8: Migration = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS purchase_sync_outbox (
            purchaseId TEXT NOT NULL PRIMARY KEY, ownerSubject TEXT NOT NULL,
            status TEXT NOT NULL, attempts INTEGER NOT NULL,
            queuedAtEpochMillis INTEGER NOT NULL, lastFailure TEXT,
            FOREIGN KEY(purchaseId) REFERENCES purchases(id) ON UPDATE NO ACTION ON DELETE CASCADE
        )""".trimIndent())
        db.execSQL("""CREATE INDEX IF NOT EXISTS index_purchase_sync_outbox_ownerSubject_status_attempts
            ON purchase_sync_outbox(ownerSubject, status, attempts)""".trimIndent())
    }
}
