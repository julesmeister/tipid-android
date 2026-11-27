package com.julesmeister.tipid.feature.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.purchase.PurchaseDao
import com.julesmeister.tipid.data.local.purchase.PurchaseItemDetailRow
import com.julesmeister.tipid.data.local.purchase.PurchaseSummaryRow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class PurchaseHistoryViewModel @Inject constructor(
    purchaseDao: PurchaseDao
) : ViewModel() {

    val purchases: StateFlow<List<PurchaseSummaryRow>> =
        purchaseDao.observePurchaseHistory()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    private val selectedPurchaseId =
        kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    val selectedItems: StateFlow<List<PurchaseItemDetailRow>> =
        selectedPurchaseId
            .flatMapLatest { purchaseId ->
                if (purchaseId == null) {
                    flowOf(emptyList())
                } else {
                    purchaseDao.observePurchaseItems(purchaseId)
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    fun selectPurchase(id: String?) {
        selectedPurchaseId.value = id
    }
}
