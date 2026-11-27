package com.julesmeister.tipid.data.repository

import com.apollographql.apollo.api.Optional
import com.apollographql.apollo.ApolloClient
import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseItemEntity
import com.julesmeister.tipid.graphql.PushPurchaseMutation
import com.julesmeister.tipid.graphql.type.PriceObservationSyncInput
import com.julesmeister.tipid.graphql.type.PurchaseItemSyncInput
import com.julesmeister.tipid.graphql.type.PurchaseSyncInput
import javax.inject.Inject
import javax.inject.Singleton

data class PurchaseSyncGraph(
    val purchase: PurchaseEntity,
    val items: List<PurchaseItemEntity>,
    val observations:
        List<PriceObservationEntity>
)

@Singleton
class PurchaseSyncRepository @Inject constructor(
    private val apolloClient: ApolloClient
) {

    suspend fun push(
        graph: PurchaseSyncGraph,
        accessToken: String
    ): Result<Unit> =
        runCatching {
            val response =
                apolloClient.mutation(
                    PushPurchaseMutation(
                        input =
                            graph.toGraphQl()
                    )
                ).addHttpHeader("Authorization", "Bearer $accessToken").execute()
                response.exception?.let { throw it }

            if (response.hasErrors()) {
                error(
                    response.errors
                        ?.joinToString {
                            it.message
                        }
                        .orEmpty()
                        .ifBlank {
                            "Purchase synchronization failed."
                        }
                )
            }

            val result =
                response.data?.pushPurchase
                    ?: error(
                        "Backend returned no purchase synchronization result."
                    )

            check(
                result.purchaseId ==
                    graph.purchase.id
            ) {
                "Backend acknowledged another purchase."
            }
        }
}

internal fun PurchaseSyncGraph.toGraphQl():
    PurchaseSyncInput =
    PurchaseSyncInput(
        id = purchase.id,
        storeName =
            Optional.Present(
                purchase.storeName
            ),
        purchasedAtEpochDay =
            purchase.purchasedAtEpochDay
                .toDouble(),
        currency = purchase.currency,
        declaredTotal =
            Optional.Present(
                purchase.declaredTotal
            ),
        source = purchase.source,
        createdAtEpochMillis =
            purchase.createdAtEpochMillis
                .toDouble(),
        items = items.map {
            PurchaseItemSyncInput(
                id = it.id,
                purchaseId = it.purchaseId,
                pantryItemId =
                    Optional.Present(
                        it.pantryItemId
                    ),
                name = it.name,
                normalizedName =
                    it.normalizedName,
                quantity = it.quantity,
                unit = it.unit,
                category = it.category,
                linePrice =
                    Optional.Present(
                        it.linePrice
                    ),
                estimatedShelfLifeDays =
                    Optional.Present(
                        it.estimatedShelfLifeDays
                            ?.toDouble()
                    ),
                estimatedExpiryEpochDay =
                    Optional.Present(
                        it.estimatedExpiryEpochDay
                            ?.toDouble()
                    )
            )
        },
        observations =
            observations.map {
                PriceObservationSyncInput(
                    id = it.id,
                    purchaseId =
                        it.purchaseId,
                    purchaseItemId =
                        it.purchaseItemId,
                    normalizedName =
                        it.normalizedName,
                    displayName =
                        it.displayName,
                    storeName =
                        it.storeName,
                    currency = it.currency,
                    packQuantity =
                        it.packQuantity,
                    unit = it.unit,
                    packPrice =
                        it.packPrice,
                    unitPrice =
                        it.unitPrice,
                    observedAtEpochDay =
                        it.observedAtEpochDay
                            .toDouble(),
                    createdAtEpochMillis =
                        it.createdAtEpochMillis
                            .toDouble()
                )
            }
    )
