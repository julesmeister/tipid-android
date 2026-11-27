package com.julesmeister.tipid.feature.pantry

import com.julesmeister.tipid.domain.model.PantryItem

data class PantryUiState(
    val isLoading: Boolean = true,
    val allItems: List<PantryItem> = emptyList(),
    val visibleItems: List<PantryItem> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: PantryFilter = PantryFilter.ALL,
    val isAddDialogVisible: Boolean = false,
    val errorMessage: String? = null,
    val isEditMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val editingItem: PantryItem? = null,
    val undoMessage: String? = null
)
