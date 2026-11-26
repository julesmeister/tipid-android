package com.julesmeister.tipid.feature.grocery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.domain.repository.GroceryRepository
import com.julesmeister.tipid.domain.repository.PantryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class GroceryViewModel @Inject constructor(
    private val groceryRepository: GroceryRepository,
    private val pantryRepository: PantryRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(GroceryFilter.ALL)
    private val isAddDialogVisible = MutableStateFlow(false)
    private val purchaseItem = MutableStateFlow<GroceryItem?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState = combine(
        groceryRepository.observeAll(),
        searchQuery,
        selectedFilter,
        isAddDialogVisible,
        purchaseItem,
        errorMessage,
        groceryRepository.observeRemainingEstimatedTotal(),
        groceryRepository.observeActualSpentTotal()
    ) { values ->

        @Suppress("UNCHECKED_CAST")
        val items = values[0] as List<GroceryItem>
        val query = values[1] as String
        val filter = values[2] as GroceryFilter
        val addDialogVisible = values[3] as Boolean
        val selectedPurchaseItem = values[4] as GroceryItem?
        val error = values[5] as String?
        val estimatedTotal = values[6] as Double
        val actualTotal = values[7] as Double

        val visibleItems = items
            .filter { item ->
                query.isBlank() ||
                        item.name.contains(
                            other = query,
                            ignoreCase = true
                        ) ||
                        item.store.orEmpty().contains(
                            other = query,
                            ignoreCase = true
                        )
            }
            .filter { item ->
                when (filter) {
                    GroceryFilter.ALL -> true
                    GroceryFilter.REMAINING -> !item.isPurchased
                    GroceryFilter.PURCHASED -> item.isPurchased
                }
            }

        GroceryUiState(
            isLoading = false,
            allItems = items,
            visibleItems = visibleItems,
            searchQuery = query,
            selectedFilter = filter,
            remainingEstimatedTotal = estimatedTotal,
            actualSpentTotal = actualTotal,
            isAddDialogVisible = addDialogVisible,
            purchaseItem = selectedPurchaseItem,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GroceryUiState()
    )

    fun onSearchQueryChanged(
        query: String
    ) {
        searchQuery.value = query
    }

    fun onFilterSelected(
        filter: GroceryFilter
    ) {
        selectedFilter.value = filter
    }

    fun showAddDialog() {
        isAddDialogVisible.value = true
    }

    fun hideAddDialog() {
        isAddDialogVisible.value = false
    }

    fun showPurchaseDialog(
        item: GroceryItem
    ) {
        purchaseItem.value = item
    }

    fun hidePurchaseDialog() {
        purchaseItem.value = null
    }

    fun clearError() {
        errorMessage.value = null
    }

    fun addItem(
        name: String,
        quantity: Double,
        unit: PantryUnit,
        estimatedPrice: Double?
    ) {
        val cleanName = name.trim()

        if (cleanName.isBlank()) {
            errorMessage.value = "Item name is required."
            return
        }

        if (quantity <= 0.0) {
            errorMessage.value =
                "Quantity must be greater than zero."
            return
        }

        if (
            estimatedPrice != null &&
            estimatedPrice < 0.0
        ) {
            errorMessage.value =
                "Estimated price cannot be negative."
            return
        }

        viewModelScope.launch {
            runCatching {
                val currentTime =
                    System.currentTimeMillis()

                groceryRepository.save(
                    GroceryItem(
                        id = UUID.randomUUID().toString(),
                        name = cleanName,
                        quantity = quantity,
                        unit = unit,
                        estimatedPrice = estimatedPrice,
                        actualPrice = null,
                        store = null,
                        isPurchased = false,
                        addToPantry = false,
                        purchasedAtEpochMillis = null,
                        createdAtEpochMillis = currentTime,
                        updatedAtEpochMillis = currentTime
                    )
                )
            }.onSuccess {
                errorMessage.value = null
                isAddDialogVisible.value = false
            }.onFailure { throwable ->
                errorMessage.value =
                    throwable.message
                        ?: "Unable to add grocery item."
            }
        }
    }

    fun markPurchased(
        item: GroceryItem,
        actualPrice: Double?,
        store: String?,
        addToPantry: Boolean
    ) {
        if (
            actualPrice != null &&
            actualPrice < 0.0
        ) {
            errorMessage.value =
                "Actual price cannot be negative."
            return
        }

        viewModelScope.launch {
            runCatching {
                val currentTime =
                    System.currentTimeMillis()

                groceryRepository.updatePurchaseStatus(
                    id = item.id,
                    isPurchased = true,
                    actualPrice = actualPrice,
                    store = store
                        ?.trim()
                        ?.ifBlank { null },
                    addToPantry = addToPantry,
                    purchasedAtEpochMillis = currentTime,
                    updatedAtEpochMillis = currentTime
                )

                if (addToPantry) {
                    pantryRepository.save(
                        PantryItem(
                            id = UUID.randomUUID().toString(),
                            name = item.name,
                            quantity = item.quantity,
                            unit = item.unit,
                            category = PantryCategory.OTHER,
                            expiryDate = null,
                            isFrozen = false,
                            createdAtEpochMillis = currentTime,
                            updatedAtEpochMillis = currentTime
                        )
                    )
                }
            }.onSuccess {
                errorMessage.value = null
                purchaseItem.value = null
            }.onFailure { throwable ->
                errorMessage.value =
                    throwable.message
                        ?: "Unable to complete purchase."
            }
        }
    }

    fun markRemaining(
        item: GroceryItem
    ) {
        viewModelScope.launch {
            runCatching {
                groceryRepository.updatePurchaseStatus(
                    id = item.id,
                    isPurchased = false,
                    actualPrice = null,
                    store = null,
                    addToPantry = false,
                    purchasedAtEpochMillis = null,
                    updatedAtEpochMillis =
                        System.currentTimeMillis()
                )
            }.onFailure { throwable ->
                errorMessage.value =
                    throwable.message
                        ?: "Unable to update grocery item."
            }
        }
    }

    fun deleteItem(
        id: String
    ) {
        viewModelScope.launch {
            runCatching {
                groceryRepository.deleteById(id)
            }.onFailure { throwable ->
                errorMessage.value =
                    throwable.message
                        ?: "Unable to delete grocery item."
            }
        }
    }

    fun clearPurchased() {
        viewModelScope.launch {
            runCatching {
                groceryRepository.deletePurchased()
            }.onFailure { throwable ->
                errorMessage.value =
                    throwable.message
                        ?: "Unable to clear purchased items."
            }
        }
    }

    fun seedDevelopmentData() {
        viewModelScope.launch {
            if (
                groceryRepository.getById(
                    DEVELOPMENT_CHICKEN_ID
                ) != null
            ) {
                return@launch
            }

            val currentTime =
                System.currentTimeMillis()

            groceryRepository.saveAll(
                listOf(
                    GroceryItem(
                        id = DEVELOPMENT_CHICKEN_ID,
                        name = "Chicken breast",
                        quantity = 1.0,
                        unit = PantryUnit.KILOGRAM,
                        estimatedPrice = 230.0,
                        actualPrice = null,
                        store = null,
                        isPurchased = false,
                        addToPantry = false,
                        purchasedAtEpochMillis = null,
                        createdAtEpochMillis = currentTime,
                        updatedAtEpochMillis = currentTime
                    ),
                    GroceryItem(
                        id = DEVELOPMENT_TOMATO_ID,
                        name = "Tomatoes",
                        quantity = 500.0,
                        unit = PantryUnit.GRAM,
                        estimatedPrice = 65.0,
                        actualPrice = null,
                        store = null,
                        isPurchased = false,
                        addToPantry = false,
                        purchasedAtEpochMillis = null,
                        createdAtEpochMillis = currentTime,
                        updatedAtEpochMillis = currentTime
                    ),
                    GroceryItem(
                        id = DEVELOPMENT_RICE_ID,
                        name = "Rice",
                        quantity = 5.0,
                        unit = PantryUnit.KILOGRAM,
                        estimatedPrice = 300.0,
                        actualPrice = 288.0,
                        store = "Puregold",
                        isPurchased = true,
                        addToPantry = false,
                        purchasedAtEpochMillis = currentTime,
                        createdAtEpochMillis = currentTime,
                        updatedAtEpochMillis = currentTime
                    )
                )
            )
        }
    }

    private companion object {
        const val DEVELOPMENT_CHICKEN_ID =
            "dev-grocery-chicken"

        const val DEVELOPMENT_TOMATO_ID =
            "dev-grocery-tomatoes"

        const val DEVELOPMENT_RICE_ID =
            "dev-grocery-rice"
    }
}