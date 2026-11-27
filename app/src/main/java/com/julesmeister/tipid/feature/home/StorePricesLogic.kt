package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import java.util.Locale
import kotlin.math.roundToInt

data class StorePriceObservation(
    val id: String,
    val purchaseId: String,
    val productKey: String,
    val productName: String,
    val storeName: String,
    val currency: String,
    val packQuantity: Double,
    val unit: String,
    val packPrice: Double,
    val unitPrice: Double,
    val observedAtEpochDay: Long
)

data class StorePriceProduct(
    val key: String,
    val name: String,
    val unit: String,
    val observations: List<StorePriceObservation>
) {
    val sortedByPrice: List<StorePriceObservation>
        get() = observations.sortedBy { it.unitPrice }

    val latest: StorePriceObservation
        get() = observations.maxWithOrNull(
            compareBy<StorePriceObservation> {
                it.observedAtEpochDay
            }.thenBy { it.id }
        ) ?: error("A product must contain an observation.")

    val lowest: StorePriceObservation
        get() = sortedByPrice.first()

    val highest: StorePriceObservation
        get() = sortedByPrice.last()

    val historicalMinimum: Double
        get() = observations.minOf { it.unitPrice }

    val spreadPercent: Int
        get() {
            if (lowest.unitPrice <= 0.0) return 0
            return (
                (
                    highest.unitPrice - lowest.unitPrice
                ) / lowest.unitPrice * 100.0
            ).roundToInt()
        }

    val previousForLatest: StorePriceObservation?
        get() = observations
            .filter { it.id != latest.id }
            .sortedWith(
                compareByDescending<StorePriceObservation> {
                    it.observedAtEpochDay
                }.thenByDescending { it.id }
            )
            .firstOrNull()
}

data class StorePriceShop(
    val name: String,
    val observations: List<StorePriceObservation>,
    val cheapestProductCount: Int,
    val averagePercentAboveLowest: Int
)

data class StorePriceMove(
    val productKey: String,
    val productName: String,
    val storeName: String,
    val unit: String,
    val previous: Double,
    val current: Double,
    val observedAtEpochDay: Long
) {
    val changePercent: Int
        get() =
            if (previous <= 0.0) {
                0
            } else {
                (
                    (current - previous) /
                        previous *
                        100.0
                ).roundToInt()
            }
}

data class StorePricesSnapshot(
    val observations: List<StorePriceObservation>,
    val products: List<StorePriceProduct>,
    val stores: List<StorePriceShop>,
    val moves: List<StorePriceMove>
)

object StorePricesLogic {

    fun build(
        entities: List<PriceObservationEntity>
    ): StorePricesSnapshot {
        val observations = entities
            .filter {
                it.displayName.isNotBlank() &&
                    it.storeName.isNotBlank() &&
                    it.packQuantity > 0.0 &&
                    it.packPrice >= 0.0 &&
                    it.unitPrice >= 0.0
            }
            .map { entity ->
                StorePriceObservation(
                    id = entity.id,
                    purchaseId = entity.purchaseId,
                    productKey =
                        normalizeProductKey(
                            entity.normalizedName.ifBlank {
                                entity.displayName
                            }
                        ),
                    productName = entity.displayName.trim(),
                    storeName = entity.storeName.trim(),
                    currency = entity.currency.trim()
                        .uppercase(Locale.US)
                        .ifBlank { "PHP" },
                    packQuantity = entity.packQuantity,
                    unit = normalizeUnit(entity.unit),
                    packPrice = entity.packPrice,
                    unitPrice = entity.unitPrice,
                    observedAtEpochDay =
                        entity.observedAtEpochDay
                )
            }
            .sortedWith(
                compareByDescending<StorePriceObservation> {
                    it.observedAtEpochDay
                }.thenByDescending { it.id }
            )

        val products = observations
            .groupBy { observation ->
                observation.productKey + "|" + observation.unit
            }
            .map { (compoundKey, rows) ->
                val latest = rows.maxWithOrNull(
                    compareBy<StorePriceObservation> {
                        it.observedAtEpochDay
                    }.thenBy { it.id }
                ) ?: rows.first()

                StorePriceProduct(
                    key = compoundKey,
                    name = latest.productName,
                    unit = latest.unit,
                    observations = rows
                )
            }
            .sortedWith(
                compareBy<StorePriceProduct> {
                    it.lowest.unitPrice
                }.thenBy { it.name.lowercase(Locale.US) }
            )

        val stores = observations
            .groupBy { it.storeName }
            .map { (storeName, rows) ->
                val comparisons = rows.mapNotNull { row ->
                    val product = products.firstOrNull { product ->
                        product.key ==
                            row.productKey + "|" + row.unit
                    } ?: return@mapNotNull null

                    if (product.lowest.unitPrice <= 0.0) {
                        0
                    } else {
                        (
                            (
                                row.unitPrice -
                                    product.lowest.unitPrice
                            ) /
                                product.lowest.unitPrice *
                                100.0
                        ).roundToInt()
                    }
                }

                StorePriceShop(
                    name = storeName,
                    observations = rows,
                    cheapestProductCount =
                        products.count { product ->
                            product.lowest.storeName == storeName
                        },
                    averagePercentAboveLowest =
                        if (comparisons.isEmpty()) {
                            0
                        } else {
                            comparisons.average().roundToInt()
                        }
                )
            }
            .sortedWith(
                compareBy<StorePriceShop> {
                    it.averagePercentAboveLowest
                }.thenBy { it.name.lowercase(Locale.US) }
            )

        val moves = products.mapNotNull { product ->
            val byStore = product.observations.groupBy {
                it.storeName
            }

            byStore.mapNotNull { (store, rows) ->
                val ordered = rows.sortedWith(
                    compareByDescending<StorePriceObservation> {
                        it.observedAtEpochDay
                    }.thenByDescending { it.id }
                )

                if (ordered.size < 2) {
                    null
                } else {
                    StorePriceMove(
                        productKey = product.key,
                        productName = product.name,
                        storeName = store,
                        unit = product.unit,
                        previous = ordered[1].unitPrice,
                        current = ordered[0].unitPrice,
                        observedAtEpochDay =
                            ordered[0].observedAtEpochDay
                    )
                }
            }
        }.flatten()
            .sortedByDescending { it.observedAtEpochDay }

        return StorePricesSnapshot(
            observations = observations,
            products = products,
            stores = stores,
            moves = moves
        )
    }

    fun normalizeProductKey(value: String): String =
        value.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    fun normalizeUnit(value: String): String =
        when (
            value.trim()
                .uppercase(Locale.US)
        ) {
            "KILOGRAM", "KG", "KGS" -> "kg"
            "GRAM", "G", "GRAMS" -> "g"
            "LITER", "LITRE", "L" -> "L"
            "MILLILITER", "MILLILITRE", "ML" -> "mL"
            "PIECE", "PC", "PCS", "EACH", "EA" -> "pc"
            else -> value.trim()
                .lowercase(Locale.US)
                .replace('_', ' ')
        }
}
