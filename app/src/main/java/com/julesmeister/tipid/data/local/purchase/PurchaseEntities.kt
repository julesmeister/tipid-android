package com.julesmeister.tipid.data.local.purchase

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "purchases",
    indices = [
        Index(value = ["purchasedAtEpochDay"]),
        Index(value = ["createdAtEpochMillis"])
    ]
)
data class PurchaseEntity(
    @PrimaryKey
    val id: String,
    val storeName: String?,
    val purchasedAtEpochDay: Long,
    val currency: String,
    val declaredTotal: Double?,
    val source: String,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["purchaseId"]),
        Index(value = ["pantryItemId"]),
        Index(value = ["normalizedName"])
    ]
)
data class PurchaseItemEntity(
    @PrimaryKey
    val id: String,
    val purchaseId: String,
    val pantryItemId: String?,
    val name: String,
    val normalizedName: String,
    val quantity: Double,
    val unit: String,
    val category: String,
    val linePrice: Double?,
    val estimatedShelfLifeDays: Long?,
    val estimatedExpiryEpochDay: Long?
)

@Entity(
    tableName = "price_observations",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PurchaseItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["purchaseId"]),
        Index(value = ["purchaseItemId"]),
        Index(value = ["normalizedName"]),
        Index(value = ["storeName"]),
        Index(value = ["observedAtEpochDay"])
    ]
)
data class PriceObservationEntity(
    @PrimaryKey
    val id: String,
    val purchaseId: String,
    val purchaseItemId: String,
    val normalizedName: String,
    val displayName: String,
    val storeName: String,
    val currency: String,
    val packQuantity: Double,
    val unit: String,
    val packPrice: Double,
    val unitPrice: Double,
    val observedAtEpochDay: Long,
    val createdAtEpochMillis: Long
)
