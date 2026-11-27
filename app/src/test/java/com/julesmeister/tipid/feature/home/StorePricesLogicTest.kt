package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StorePricesLogicTest {

    private val day =
        LocalDate.of(2026, 11, 27).toEpochDay()

    private fun observation(
        id: String,
        product: String,
        store: String,
        quantity: Double,
        unit: String,
        price: Double,
        offset: Long = 0L
    ) = PriceObservationEntity(
        id = id,
        purchaseId = "purchase-$id",
        purchaseItemId = "item-$id",
        normalizedName = product.lowercase(),
        displayName = product,
        storeName = store,
        currency = "PHP",
        packQuantity = quantity,
        unit = unit,
        packPrice = price,
        unitPrice = price / quantity,
        observedAtEpochDay = day + offset,
        createdAtEpochMillis = offset
    )

    @Test
    fun productsUsePersistedUnitPrices() {
        val snapshot = StorePricesLogic.build(
            listOf(
                observation(
                    "one",
                    "Rice",
                    "Store A",
                    5.0,
                    "KILOGRAM",
                    310.0
                ),
                observation(
                    "two",
                    "Rice",
                    "Store B",
                    2.0,
                    "KILOGRAM",
                    118.0
                )
            )
        )

        assertEquals(1, snapshot.products.size)
        assertEquals("Store B", snapshot.products.single().lowest.storeName)
        assertEquals(59.0, snapshot.products.single().lowest.unitPrice, 0.0001)
    }

    @Test
    fun repeatedStoreObservationCreatesPriceMove() {
        val snapshot = StorePricesLogic.build(
            listOf(
                observation(
                    "old",
                    "Eggs",
                    "Store A",
                    12.0,
                    "PIECE",
                    120.0,
                    -7L
                ),
                observation(
                    "new",
                    "Eggs",
                    "Store A",
                    12.0,
                    "PIECE",
                    108.0,
                    0L
                )
            )
        )

        assertEquals(1, snapshot.moves.size)
        assertEquals(10.0, snapshot.moves.single().previous, 0.0001)
        assertEquals(9.0, snapshot.moves.single().current, 0.0001)
        assertTrue(snapshot.moves.single().changePercent < 0)
    }

    @Test
    fun normalizesProductAndUnitKeys() {
        assertEquals(
            "chicken breast",
            StorePricesLogic.normalizeProductKey(
                " Chicken   Breast "
            )
        )
        assertEquals(
            "kg",
            StorePricesLogic.normalizeUnit("KILOGRAM")
        )
    }
}
