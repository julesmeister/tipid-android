package com.julesmeister.tipid.feature.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.purchase.PantryPurchaseProvenanceRow
import com.julesmeister.tipid.data.local.purchase.PurchaseDao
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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltViewModel
class PantryViewModel @Inject constructor(
    private val repository: PantryRepository,
    purchaseDao: PurchaseDao
) : ViewModel() {

    val purchaseProvenance:
        StateFlow<Map<String, PantryPurchaseProvenanceRow>> =
        purchaseDao.observePantryProvenance()
            .map { rows ->
                rows.associateBy { row ->
                    row.pantryItemId
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyMap()
            )

    private data class PantryTransient(
        val isAddDialogVisible: Boolean = false,
        val errorMessage: String? = null,
        val isEditMode: Boolean = false,
        val selectedIds: Set<String> = emptySet(),
        val editingItem: PantryItem? = null,
        val undoItems: List<PantryItem> = emptyList(),
        val undoMessage: String? = null
    )

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(PantryFilter.ALL)
    private val transient = MutableStateFlow(PantryTransient())

    val uiState: StateFlow<PantryUiState> = combine(
        repository.observeAll(),
        searchQuery,
        selectedFilter,
        transient
    ) { items, query, filter, local ->
        val today = LocalDate.now()
        val expirationLimit = today.plusDays(PantryLogic.EXPIRY_WINDOW_DAYS)

        val filteredItems = items
            .filter { item ->
                query.isBlank() ||
                    item.name.contains(query, ignoreCase = true) ||
                    item.category.displayName.contains(query, ignoreCase = true)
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

        val existingIds = items.mapTo(HashSet()) { it.id }

        PantryUiState(
            isLoading = false,
            allItems = items,
            visibleItems = filteredItems,
            searchQuery = query,
            selectedFilter = filter,
            isAddDialogVisible = local.isAddDialogVisible,
            errorMessage = local.errorMessage,
            isEditMode = local.isEditMode && items.isNotEmpty(),
            selectedIds = local.selectedIds.filterTo(HashSet()) { it in existingIds },
            editingItem = local.editingItem,
            undoMessage = local.undoMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PantryUiState()
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(filter: PantryFilter) {
        selectedFilter.value = filter
    }

    fun showAddDialog() {
        transient.update { it.copy(isAddDialogVisible = true, errorMessage = null) }
    }

    fun hideAddDialog() {
        transient.update { it.copy(isAddDialogVisible = false, errorMessage = null) }
    }

    fun clearError() {
        transient.update { it.copy(errorMessage = null) }
    }

    fun toggleEditMode() {
        transient.update { local ->
            if (local.isEditMode) {
                local.copy(isEditMode = false, selectedIds = emptySet())
            } else {
                local.copy(isEditMode = true, selectedIds = emptySet())
            }
        }
    }

    fun exitEditMode() {
        transient.update { it.copy(isEditMode = false, selectedIds = emptySet()) }
    }

    fun enterEditModeWith(id: String) {
        transient.update { it.copy(isEditMode = true, selectedIds = setOf(id)) }
    }

    fun toggleSelection(id: String) {
        transient.update { local ->
            val next = if (id in local.selectedIds) local.selectedIds - id else local.selectedIds + id
            local.copy(selectedIds = next)
        }
    }

    fun toggleGroup(ids: List<String>) {
        if (ids.isEmpty()) return
        transient.update { local ->
            val allSelected = local.selectedIds.containsAll(ids)
            val next = if (allSelected) local.selectedIds - ids.toSet() else local.selectedIds + ids
            local.copy(selectedIds = next)
        }
    }

    fun setSelection(ids: Set<String>) {
        transient.update { it.copy(selectedIds = ids) }
    }

    fun startEditing(item: PantryItem) {
        transient.update { it.copy(editingItem = item, errorMessage = null) }
    }

    fun stopEditing() {
        transient.update { it.copy(editingItem = null, errorMessage = null) }
    }

    fun dismissUndo() {
        transient.update { it.copy(undoItems = emptyList(), undoMessage = null) }
    }

    private fun setError(message: String) {
        transient.update { it.copy(errorMessage = message) }
    }

    private fun validationProblem(name: String, quantity: Double): String? =
        when {
            name.isBlank() -> "Ingredient name is required."
            quantity <= 0.0 || quantity.isNaN() || quantity.isInfinite() -> "Quantity must be greater than zero."
            else -> null
        }

    fun addItem(
        name: String,
        quantity: Double,
        unit: PantryUnit,
        category: PantryCategory,
        purchaseDate: LocalDate?,
        expiryDate: LocalDate?,
        isFrozen: Boolean
    ) {
        val cleanName = name.trim()
        validationProblem(cleanName, quantity)?.let { problem ->
            setError(problem)
            return
        }

        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                repository.save(
                    PantryItem(
                        id = UUID.randomUUID().toString(),
                        name = cleanName,
                        quantity = quantity,
                        unit = unit,
                        category = category,
                        expiryDate = expiryDate,
                        isFrozen = isFrozen,
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                        purchaseDate = purchaseDate
                    )
                )
            }.onSuccess {
                transient.update { it.copy(isAddDialogVisible = false, errorMessage = null) }
            }.onFailure { throwable ->
                setError(throwable.message ?: "Unable to add ingredient.")
            }
        }
    }

    fun updateItem(
        id: String,
        name: String,
        quantity: Double,
        unit: PantryUnit,
        category: PantryCategory,
        purchaseDate: LocalDate?,
        expiryDate: LocalDate?,
        isFrozen: Boolean
    ) {
        val cleanName = name.trim()
        validationProblem(cleanName, quantity)?.let { problem ->
            setError(problem)
            return
        }

        val existing = uiState.value.allItems.firstOrNull { it.id == id }
            ?: transient.value.editingItem?.takeIf { it.id == id }

        if (existing == null) {
            setError("This ingredient no longer exists.")
            return
        }

        viewModelScope.launch {
            runCatching {
                repository.save(
                    existing.copy(
                        name = cleanName,
                        quantity = quantity,
                        unit = unit,
                        category = category,
                        purchaseDate = purchaseDate,
                        expiryDate = expiryDate,
                        isFrozen = isFrozen,
                        updatedAtEpochMillis = System.currentTimeMillis()
                    )
                )
            }.onSuccess {
                transient.update {
                    it.copy(editingItem = null, errorMessage = null, selectedIds = emptySet())
                }
            }.onFailure { throwable ->
                setError(throwable.message ?: "Unable to save changes.")
            }
        }
    }

    fun setPurchaseDate(id: String, date: LocalDate) {
        val existing = uiState.value.allItems.firstOrNull { it.id == id }
        if (existing == null) {
            setError("This ingredient no longer exists.")
            return
        }
        val expiry = existing.expiryDate
        if (expiry != null && expiry.isBefore(date)) {
            setError("Purchase date cannot be after the expiry date.")
            return
        }

        viewModelScope.launch {
            runCatching {
                repository.save(
                    existing.copy(
                        purchaseDate = date,
                        updatedAtEpochMillis = System.currentTimeMillis()
                    )
                )
            }.onFailure { throwable ->
                setError(throwable.message ?: "Unable to save the purchase date.")
            }
        }
    }

    fun deleteItem(id: String) {
        deleteItems(listOf(id))
    }

    fun deleteSelected() {
        deleteItems(transient.value.selectedIds)
    }

    fun deleteItems(ids: Collection<String>) {
        val idSet = ids.toSet()
        if (idSet.isEmpty()) return

        val current = uiState.value.allItems
        val snapshot = current.filter { it.id in idSet }
        val removesEverything = snapshot.isNotEmpty() && snapshot.size == current.size

        viewModelScope.launch {
            runCatching {
                idSet.forEach { repository.deleteById(it) }
            }.onSuccess {
                val message = when {
                    snapshot.isEmpty() -> null
                    snapshot.size == 1 -> "Removed ${snapshot.first().name}"
                    else -> "Removed ${snapshot.size} ingredients"
                }
                transient.update { local ->
                    local.copy(
                        selectedIds = local.selectedIds - idSet,
                        isEditMode = local.isEditMode && !removesEverything,
                        undoItems = snapshot,
                        undoMessage = message
                    )
                }
            }.onFailure { throwable ->
                setError(throwable.message ?: "Unable to remove ingredients.")
            }
        }
    }

    fun undoDelete() {
        val items = transient.value.undoItems
        transient.update { it.copy(undoItems = emptyList(), undoMessage = null) }
        if (items.isEmpty()) return

        viewModelScope.launch {
            runCatching {
                repository.saveAll(items)
            }.onFailure { throwable ->
                setError(throwable.message ?: "Unable to restore ingredients.")
            }
        }
    }

    fun setFrozenForSelected(frozen: Boolean) {
        val selected = transient.value.selectedIds
        val targets = uiState.value.allItems.filter { it.id in selected }
        if (targets.isEmpty()) return

        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                repository.saveAll(
                    targets.map { it.copy(isFrozen = frozen, updatedAtEpochMillis = now) }
                )
            }.onFailure { throwable ->
                setError(throwable.message ?: "Unable to update storage.")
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
                        updatedAtEpochMillis = now,
                        purchaseDate = today.minusDays(1)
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
                        updatedAtEpochMillis = now,
                        purchaseDate = today.minusDays(7)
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
                        updatedAtEpochMillis = now,
                        purchaseDate = today.minusDays(2)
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
                        updatedAtEpochMillis = now,
                        purchaseDate = today.minusDays(4)
                    )
                )
            )
        }
    }
}
