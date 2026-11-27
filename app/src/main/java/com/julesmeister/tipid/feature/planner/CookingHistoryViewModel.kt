package com.julesmeister.tipid.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.cooking.CookingDao
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class CookingHistoryUiState(
    val isLoading: Boolean = true,
    val meals: List<CookingHistoryMeal> =
        emptyList()
)

@HiltViewModel
class CookingHistoryViewModel @Inject constructor(
    cookingDao: CookingDao
) : ViewModel() {

    val uiState:
        StateFlow<CookingHistoryUiState> =
        combine(
            cookingDao.observeCookingHistory(),
            cookingDao.observeAllConsumptions()
        ) { meals, consumptions ->
            CookingHistoryUiState(
                isLoading = false,
                meals =
                    CookingHistoryLogic.build(
                        meals = meals,
                        consumptions =
                            consumptions
                    )
            )
        }.stateIn(
            scope = viewModelScope,
            started =
                SharingStarted
                    .WhileSubscribed(5_000L),
            initialValue =
                CookingHistoryUiState()
        )
}
