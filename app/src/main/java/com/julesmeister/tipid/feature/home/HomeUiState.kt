package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryItem

data class HomeUiState(
    val isLoading: Boolean = true,
    val pantryItemCount: Int = 0,
    val expiringItems: List<PantryItem> = emptyList(),
    val remainingGroceryItems: List<GroceryItem> = emptyList(),
    val purchasedGroceryItems: List<GroceryItem> = emptyList(),
    val estimatedGroceryTotal: Double = 0.0,
    val actualSpentTotal: Double = 0.0,
    val errorMessage: String? = null
) {
    val expiringItemCount: Int
        get() = expiringItems.size

    val remainingGroceryCount: Int
        get() = remainingGroceryItems.size

    val purchasedGroceryCount: Int
        get() = purchasedGroceryItems.size

    val grocerySavings: Double
        get() {
            val purchasedEstimate = purchasedGroceryItems
                .mapNotNull { item ->
                    item.estimatedPrice
                }
                .sum()

            return purchasedEstimate - actualSpentTotal
        }
}