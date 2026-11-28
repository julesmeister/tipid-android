package com.julesmeister.tipid.feature.receipt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.julesmeister.tipid.data.local.TipidDatabase
import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseDao
import com.julesmeister.tipid.data.local.purchase.PurchaseEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseItemEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseSyncOutboxEntity
import com.julesmeister.tipid.data.sync.PurchaseSyncScheduler
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.domain.repository.PantryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReceiptImportStep { CHOOSE, PASTE, REVIEW }

data class ReceiptImportUiState(
    val step: ReceiptImportStep = ReceiptImportStep.CHOOSE,
    val rawText: String = "",
    val issues: List<ReceiptParseIssue> = emptyList(),
    val warnings: List<String> = emptyList(),
    val draft: ReceiptDraft? = null,
    val purchaseDate: LocalDate? = null,
    val items: List<ReceiptReviewItem> = emptyList(),
    val isSaving: Boolean = false,
    val saveError: String? = null,
    val importedCount: Int? = null,
    val isManual: Boolean = false
)

@HiltViewModel
class ReceiptImportViewModel @Inject constructor(
    private val pantryRepository: PantryRepository,
    private val purchaseDao: PurchaseDao,
    private val database: TipidDatabase,
    private val purchaseSyncScheduler: PurchaseSyncScheduler
) : ViewModel() {
    private val state = MutableStateFlow(ReceiptImportUiState())
    val uiState = state.asStateFlow()

    private var draftSyncOwner: String? = null

    fun reset() {
        if (!state.value.isSaving) state.value = ReceiptImportUiState()
    }

    fun choosePaste() {
        draftSyncOwner = purchaseSyncScheduler.currentOwner()
        edit { it.copy(step = ReceiptImportStep.PASTE, isManual = false) }
    }

    /** Manual entry goes straight to the same review screen with one blank item. */
    fun chooseManual() {
        draftSyncOwner = purchaseSyncScheduler.currentOwner()
        edit {
            ReceiptImportUiState(
                step = ReceiptImportStep.REVIEW,
                isManual = true,
                draft = ReceiptDraft(null, null, "PHP", emptyList(), null),
                purchaseDate = LocalDate.now(),
                items = listOf(blankItem(0))
            )
        }
    }

    fun back() = edit {
        when (it.step) {
            ReceiptImportStep.REVIEW ->
                if (it.isManual) ReceiptImportUiState()
                else it.copy(step = ReceiptImportStep.PASTE, saveError = null)
            ReceiptImportStep.PASTE -> it.copy(step = ReceiptImportStep.CHOOSE)
            ReceiptImportStep.CHOOSE -> it
        }
    }

    fun updateRawText(text: String) = edit {
        it.copy(rawText = text, issues = emptyList(), warnings = emptyList(), draft = null, items = emptyList())
    }

    fun parse() {
        val current = state.value
        if (current.step != ReceiptImportStep.PASTE || current.isSaving) return
        if (current.draft != null) {
            state.value = current.copy(step = ReceiptImportStep.REVIEW)
            return
        }
        val result = ReceiptTextParser.parse(current.rawText)
        val draft = result.draft
        state.value = if (draft == null) {
            current.copy(issues = result.issues, warnings = result.warnings)
        } else {
            current.copy(
                step = ReceiptImportStep.REVIEW,
                draft = draft,
                purchaseDate = draft.date ?: LocalDate.now(),
                issues = emptyList(),
                warnings = result.warnings,
                items = draft.items.map {
                    ReceiptReviewItem(
                        it.key, it.name, ReceiptTextParser.formatNumber(it.quantity),
                        it.unit, it.category, it.price, it.expiresInDays
                    )
                }
            )
        }
    }

    fun setPurchaseDate(date: LocalDate) = edit { it.copy(purchaseDate = date, saveError = null) }

    fun updateStore(text: String) = edit {
        it.copy(draft = it.draft?.copy(store = text.takeIf { value -> value.isNotEmpty() }), saveError = null)
    }

    fun updateTotal(text: String) = edit {
        it.copy(draft = it.draft?.copy(declaredTotal = money(text)), saveError = null)
    }

    fun addItem() = edit { current ->
        val key = (current.items.maxOfOrNull { it.key } ?: -1) + 1
        current.copy(items = current.items + blankItem(key), saveError = null)
    }

    fun updateExpiry(key: Int, expiresInDays: Long?) = updateItem(key) { it.copy(expiresInDays = expiresInDays) }
    fun updateName(key: Int, name: String) = updateItem(key) { it.copy(name = name) }
    fun updateQuantity(key: Int, value: String) = updateItem(key) { it.copy(quantityText = value) }
    fun updatePrice(key: Int, value: String) = updateItem(key) { it.copy(price = money(value)) }
    fun setUnit(key: Int, unit: PantryUnit) = updateItem(key) { it.copy(unit = unit) }
    fun setCategory(key: Int, category: PantryCategory) = updateItem(key) { it.copy(category = category) }
    fun setIncludeInPantry(key: Int, include: Boolean) = updateItem(key) { it.copy(includeInPantry = include) }

    fun removeItem(key: Int) = edit { current ->
        current.copy(items = current.items.filterNot { it.key == key }, saveError = null)
    }

    fun confirm(today: LocalDate) {
        val current = state.value
        if (current.step != ReceiptImportStep.REVIEW || current.isSaving || current.importedCount != null) return

        val problem = ReceiptReviewRules.firstProblem(current.items)
        if (problem != null) {
            state.value = current.copy(saveError = problem)
            return
        }

        val purchaseDate = current.purchaseDate ?: current.draft?.date ?: today
        if (purchaseDate.isAfter(today)) {
            state.value = current.copy(saveError = "Purchase date cannot be in the future.")
            return
        }

        val syncOwner = draftSyncOwner?.takeIf { it == purchaseSyncScheduler.currentOwner() }
        state.value = current.copy(isSaving = true, saveError = null)

        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val purchaseId = UUID.randomUUID().toString()
                val storeName = current.draft?.store?.trim()?.takeIf { it.isNotEmpty() }
                val currency = current.draft?.currency?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: "PHP"
                val quantities = current.items.map { requireNotNull(ReceiptTextParser.quantity(it.quantityText)) }
                val pantryIds = current.items.map { if (it.includeInPantry) UUID.randomUUID().toString() else null }

                val pantryItems = current.items.indices.mapNotNull { index ->
                    val item = current.items[index]
                    val id = pantryIds[index] ?: return@mapNotNull null
                    PantryItem(
                        id = id,
                        name = ReceiptNameNormalizer.expand(item.name),
                        quantity = quantities[index],
                        unit = item.unit,
                        category = item.category,
                        purchaseDate = purchaseDate,
                        expiryDate = item.expiresInDays?.let(purchaseDate::plusDays),
                        isFrozen = false,
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now
                    )
                }

                val purchase = PurchaseEntity(
                    id = purchaseId,
                    storeName = storeName,
                    purchasedAtEpochDay = purchaseDate.toEpochDay(),
                    currency = currency,
                    declaredTotal = current.draft?.declaredTotal?.toDouble(),
                    source = if (current.isManual) "MANUAL_ENTRY" else "PASTED_AI_RECEIPT",
                    createdAtEpochMillis = now
                )

                val purchaseItems = current.items.mapIndexed { index, review ->
                    PurchaseItemEntity(
                        id = UUID.randomUUID().toString(),
                        purchaseId = purchaseId,
                        pantryItemId = pantryIds[index],
                        name = ReceiptNameNormalizer.expand(review.name),
                        normalizedName = ReceiptNameNormalizer.expand(review.name).lowercase(),
                        quantity = quantities[index],
                        unit = review.unit.name,
                        category = review.category.name,
                        linePrice = review.price?.toDouble(),
                        estimatedShelfLifeDays = review.expiresInDays,
                        estimatedExpiryEpochDay = review.expiresInDays?.let(purchaseDate::plusDays)?.toEpochDay()
                    )
                }

                val observations = current.items.indices.mapNotNull { index ->
                    val review = current.items[index]
                    val purchaseItem = purchaseItems[index]
                    val price = review.price?.toDouble()
                    val quantity = quantities[index]
                    if (storeName == null || price == null || quantity <= 0.0) {
                        null
                    } else {
                        PriceObservationEntity(
                            id = UUID.randomUUID().toString(),
                            purchaseId = purchaseId,
                            purchaseItemId = purchaseItem.id,
                            normalizedName = purchaseItem.normalizedName,
                            displayName = purchaseItem.name,
                            storeName = storeName,
                            currency = currency,
                            packQuantity = quantity,
                            unit = review.unit.name,
                            packPrice = price,
                            unitPrice = price / quantity,
                            observedAtEpochDay = purchaseDate.toEpochDay(),
                            createdAtEpochMillis = now
                        )
                    }
                }

                database.withTransaction {
                    purchaseDao.insertPurchaseGraph(
                        purchase = purchase,
                        items = purchaseItems,
                        observations = observations
                    )
                    if (pantryItems.isNotEmpty()) pantryRepository.saveAll(pantryItems)
                    if (syncOwner != null) {
                        database.purchaseSyncOutboxDao().enqueue(
                            PurchaseSyncOutboxEntity(
                                purchase.id, syncOwner, "PENDING", 0,
                                purchase.createdAtEpochMillis, null
                            )
                        )
                    }
                }
                state.update { it.copy(isSaving = false, importedCount = pantryItems.size) }
                if (syncOwner != null) purchaseSyncScheduler.kick()
            } catch (cancelled: CancellationException) {
                state.update { it.copy(isSaving = false) }
                throw cancelled
            } catch (failure: Exception) {
                state.update { it.copy(isSaving = false, saveError = "Could not save the purchase. Please try again.") }
            }
        }
    }

    private fun blankItem(key: Int) = ReceiptReviewItem(
        key = key,
        name = "",
        quantityText = "1",
        unit = PantryUnit.PIECE,
        category = ReceiptTextParser.fallbackCategory(),
        price = null,
        expiresInDays = null
    )

    private fun money(text: String) =
        text.trim().replace(',', '.').takeIf { it.isNotEmpty() }
            ?.toBigDecimalOrNull()?.takeIf { it.signum() >= 0 }

    private fun edit(transform: (ReceiptImportUiState) -> ReceiptImportUiState) {
        state.update { if (it.isSaving || it.importedCount != null) it else transform(it) }
    }

    private fun updateItem(key: Int, transform: (ReceiptReviewItem) -> ReceiptReviewItem) = edit { current ->
        current.copy(
            items = current.items.map { if (it.key == key) transform(it) else it },
            saveError = null
        )
    }
}
