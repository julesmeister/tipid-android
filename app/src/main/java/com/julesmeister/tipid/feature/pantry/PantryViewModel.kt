package com.julesmeister.tipid.feature.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.domain.repository.PantryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PantryViewModel @Inject constructor(
    private val repository: PantryRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(PantryFilter.ALL)
    private val isAddDialogVisible = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState = combine(
        repository.observeAll(),
        searchQuery,
        selectedFilter,
        isAddDialogVisible,
        errorMessage
    ) { items, query, filter, dialogVisible, error ->
        val today = LocalDate.now()
        val expirationLimit = today.plusDays(7)

        val filteredItems = items
            .filter { item ->
                query.isBlank() ||
                        item.name.contains(
                            other = query,
                            ignoreCase = true
                        ) ||
                        item.category.displayName.contains(
                            other = query,
                            ignoreCase = true
                        )
            }
            .filter { item ->
                when (filter) {
                    PantryFilter.ALL -> true

                    PantryFilter.EXPIRING -> {
                        val expiryDate = item.expiryDate

                        expiryDate != null &&
                                !expiryDate.isBefore(today) &&
                                !expiryDate.isAfter(expirationLimit)
                    }

                    PantryFilter.FROZEN -> item.isFrozen
                }
            }

        PantryUiState(
            isLoading = false,
            allItems = items,
            visibleItems = filteredItems,
            searchQuery = query,
            selectedFilter = filter,
            isAddDialogVisible = dialogVisible,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PantryUiState()
    )

    fun onSearchQueryChanged(
        query: String
    ) {
        searchQuery.value = query
    }

    fun onFilterSelected(
        filter: PantryFilter
    ) {
        selectedFilter.value = filter
    }

    fun showAddDialog() {
        isAddDialogVisible.value = true
    }

    fun hideAddDialog() {
        isAddDialogVisible.value = false
    }

    fun clearError() {
        errorMessage.value = null
    }

    fun addItem(
        name: String,
        quantity: Double,
        unit: PantryUnit,
        category: PantryCategory,
        expiryDate: LocalDate?,
        isFrozen: Boolean
    ) {
        val cleanName = name.trim()

        if (cleanName.isBlank()) {
            errorMessage.value = "Ingredient name is required."
            return
        }

        if (quantity <= 0.0) {
            errorMessage.value = "Quantity must be greater than zero."
            return
        }

        viewModelScope.launch {
            runCatching {
                val currentTime = System.currentTimeMillis()

                repository.save(
                    PantryItem(
                        id = UUID.randomUUID().toString(),
                        name = cleanName,
                        quantity = quantity,
                        unit = unit,
                        category = category,
                        expiryDate = expiryDate,
                        isFrozen = isFrozen,
                        createdAtEpochMillis = currentTime,
                        updatedAtEpochMillis = currentTime
                    )
                )
            }.onSuccess {
                errorMessage.value = null
                isAddDialogVisible.value = false
            }.onFailure { throwable ->
                errorMessage.value =
                    throwable.message ?: "Unable to add ingredient."
            }
        }
    }

    fun deleteItem(
        id: String
    ) {
        viewModelScope.launch {
            runCatching {
                repository.deleteById(id)
            }.onFailure { throwable ->
                errorMessage.value =
                    throwable.message ?: "Unable to remove ingredient."
            }
        }
    }

    fun seedDevelopmentData() {
        viewModelScope.launch {
            if (uiState.value.allItems.isNotEmpty()) {
                return@launch
            }

            val now = System.currentTimeMillis()
            val today = LocalDate.now()

            repository.saveAll(
                listOf(
                    PantryItem(
                        id = UUID.randomUUID().toString(),
                        name = "Eggs",
                        quantity = 6.0,
                        unit = PantryUnit.PIECE,
                        category = PantryCategory.PROTEIN,
                        expiryDate = today.plusDays(3),
                        isFrozen = false,
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now
                    ),
                    PantryItem(
                        id = UUID.randomUUID().toString(),
                        name = "Rice",
                        quantity = 2.0,
                        unit = PantryUnit.KILOGRAM,
                        category = PantryCategory.GRAIN,
                        expiryDate = null,
                        isFrozen = false,
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now
                    ),
                    PantryItem(
                        id = UUID.randomUUID().toString(),
                        name = "Chicken breast",
                        quantity = 500.0,
                        unit = PantryUnit.GRAM,
                        category = PantryCategory.PROTEIN,
                        expiryDate = today.plusDays(14),
                        isFrozen = true,
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now
                    ),
                    PantryItem(
                        id = UUID.randomUUID().toString(),
                        name = "Garlic",
                        quantity = 8.0,
                        unit = PantryUnit.PIECE,
                        category = PantryCategory.VEGETABLE,
                        expiryDate = today.plusDays(8),
                        isFrozen = false,
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now
                    )
                )
            )
        }
    }
}