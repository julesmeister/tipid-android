package com.julesmeister.tipid.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.purchase.PurchaseDao
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StorePricesViewModel @Inject constructor(
    purchaseDao: PurchaseDao
) : ViewModel() {

    val snapshot: StateFlow<StorePricesSnapshot> =
        purchaseDao.observePriceObservations()
            .map(StorePricesLogic::build)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = StorePricesSnapshot(
                    observations = emptyList(),
                    products = emptyList(),
                    stores = emptyList(),
                    moves = emptyList()
                )
            )
}
