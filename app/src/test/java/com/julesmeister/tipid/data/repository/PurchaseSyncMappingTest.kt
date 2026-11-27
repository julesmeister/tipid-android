package com.julesmeister.tipid.data.repository

import com.apollographql.apollo.api.Optional
import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseItemEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class PurchaseSyncMappingTest {

    @Test
    fun mapsLocalPurchaseGraphWithoutInventingNullValues() {
        val purchase =
            PurchaseEntity(
                id = "purchase-1",
                storeName = null,
                purchasedAtEpochDay = 20_785L,
                currency = "PHP",
                declaredTotal = null,
                source = "PASTED_AI_RECEIPT",
                createdAtEpochMillis = 1_000L
            )

        val item =
            PurchaseItemEntity(
                id = "item-1",
                purchaseId = purchase.id,
                pantryItemId = "pantry-1",
                name = "Rice",
                normalizedName = "rice",
                quantity = 1.0,
                unit = "KILOGRAM",
                category = "GRAIN",
                linePrice = null,
                estimatedShelfLifeDays = null,
                estimatedExpiryEpochDay = null
            )

        val observation =
            PriceObservationEntity(
                id = "price-1",
                purchaseId = purchase.id,
                purchaseItemId = item.id,
                normalizedName = "rice",
                displayName = "Rice",
                storeName = "SM",
                currency = "PHP",
                packQuantity = 1.0,
                unit = "KILOGRAM",
                packPrice = 80.0,
                unitPrice = 80.0,
                observedAtEpochDay = 20_785L,
                createdAtEpochMillis = 1_000L
            )

        val mapped =
            PurchaseSyncGraph(
                purchase = purchase,
                items = listOf(item),
                observations =
                    listOf(observation)
            ).toGraphQl()

        assertEquals(
            "purchase-1",
            mapped.id
        )
        assertEquals(
            Optional.Present(null),
            mapped.storeName
        )
        assertEquals(
            Optional.Present(null),
            mapped.declaredTotal
        )
        assertEquals(
            Optional.Present(null),
            mapped.items.single()
                .linePrice
        )
        assertEquals(
            Optional.Present(null),
            mapped.items.single()
                .estimatedShelfLifeDays
        )
        assertEquals(
            Optional.Present(null),
            mapped.items.single()
                .estimatedExpiryEpochDay
        )
        assertEquals(
            80.0,
            mapped.observations
                .single()
                .unitPrice,
            0.0001
        )
    }
}
