package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.GroceryItem

data class GroceryUiState(
    val isLoading: Boolean = true,
    val allItems: List<GroceryItem> = emptyList(),
    val visibleItems: List<GroceryItem> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: GroceryFilter = GroceryFilter.ALL,
    val remainingEstimatedTotal: Double = 0.0,
    val actualSpentTotal: Double = 0.0,
    val isAddDialogVisible: Boolean = false,
    val purchaseItem: GroceryItem? = null,
    val errorMessage: String? = null
)