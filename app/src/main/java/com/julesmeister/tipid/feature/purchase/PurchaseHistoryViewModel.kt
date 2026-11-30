package com.julesmeister.tipid.feature.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseDao
import com.julesmeister.tipid.data.local.purchase.PurchaseEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseItemDetailRow
import com.julesmeister.tipid.data.local.purchase.PurchaseItemEntity
import com.julesmeister.tipid.data.local.purchase.PurchaseSummaryRow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A removed receipt line and everything needed to restore it exactly. */
data class RemovedPurchaseLine(
    val item: PurchaseItemEntity,
    val observations: List<PriceObservationEntity>,
    val previousTotal: Double?,
    val currency: String
)

/** A removed receipt and everything needed to restore it exactly. */
data class RemovedPurchase(
    val summary: PurchaseSummaryRow,
    val items: List<PurchaseItemEntity>,
    val observations: List<PriceObservationEntity>
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class PurchaseHistoryViewModel @Inject constructor(
    private val purchaseDao: PurchaseDao
) : ViewModel() {
    val purchases: StateFlow<List<PurchaseSummaryRow>> =
        purchaseDao.observePurchaseHistory()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val selectedPurchaseId = MutableStateFlow<String?>(null)
    private val removedState = MutableStateFlow<RemovedPurchase?>(null)
    val removed: StateFlow<RemovedPurchase?> = removedState.asStateFlow()

    val selectedItems: StateFlow<List<PurchaseItemDetailRow>> =
        selectedPurchaseId
            .flatMapLatest { purchaseId ->
                if (purchaseId == null) flowOf(emptyList()) else purchaseDao.observePurchaseItems(purchaseId)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    fun selectPurchase(id: String?) {
        selectedPurchaseId.value = id
    }

    /** Deletes the receipt; its lines and recorded prices cascade. Pantry items are kept. */
    fun remove(summary: PurchaseSummaryRow) {
        viewModelScope.launch {
            runCatching {
                val items = purchaseDao.getPurchaseItems(summary.id)
                val observations = purchaseDao.getPurchaseObservations(summary.id)
                purchaseDao.deletePurchase(summary.id)
                removedState.value = RemovedPurchase(summary, items, observations)
            }
        }
    }

    fun undoRemove() {
        val last = removedState.value ?: return
        removedState.value = null
        viewModelScope.launch {
            runCatching {
                val s = last.summary
                purchaseDao.insertPurchaseGraph(
                    PurchaseEntity(
                        id = s.id, storeName = s.storeName, purchasedAtEpochDay = s.purchasedAtEpochDay,
                        currency = s.currency, declaredTotal = s.declaredTotal, source = s.source,
                        createdAtEpochMillis = s.createdAtEpochMillis
                    ),
                    last.items,
                    last.observations
                )
            }
        }
    }

    private val removedLineState = MutableStateFlow<RemovedPurchaseLine?>(null)
    val removedLine: StateFlow<RemovedPurchaseLine?> = removedLineState.asStateFlow()
    
    /** Takes one line off a receipt, e.g. a non-food item. The stated total drops by its price. */
    fun removeItem(row: PurchaseItemDetailRow) {
        viewModelScope.launch {
            runCatching {
                val item = purchaseDao.getPurchaseItem(row.id) ?: return@runCatching
                val purchase = purchaseDao.getPurchase(item.purchaseId) ?: return@runCatching
                val observations = purchaseDao.getItemObservations(item.id)
                val oldTotal = purchase.declaredTotal
                val price = item.linePrice
                val newTotal = if (oldTotal != null && price != null) (oldTotal - price).coerceAtLeast(0.0) else oldTotal
                purchaseDao.deletePurchaseItem(item.id, item.purchaseId, newTotal)
                removedLineState.value = RemovedPurchaseLine(item, observations, oldTotal, purchase.currency)
            }
        }
    }
    
    fun undoRemoveItem() {
        val last = removedLineState.value ?: return
        removedLineState.value = null
        viewModelScope.launch {
            runCatching { purchaseDao.restorePurchaseItem(last.item, last.observations, last.previousTotal) }
        }
    }
    
    fun dismissRemovedItem() {
        removedLineState.value = null
    }
    
    fun dismissRemoved() {
        removedState.value = null
    }
}
