package com.julesmeister.tipid.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.purchase.PurchaseDao
import com.julesmeister.tipid.data.local.purchase.PurchaseSpendRow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class WeeklyBudgetViewModel @Inject constructor(
    purchaseDao: PurchaseDao
) : ViewModel() {
    val spend: StateFlow<List<PurchaseSpendRow>> =
        purchaseDao.observePurchaseSpend().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000L),
            emptyList()
        )
}
