package com.julesmeister.tipid.feature.planner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.cooking.MealReactionDao
import com.julesmeister.tipid.data.local.cooking.MealReactionEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
@HiltViewModel
class MealReactionViewModel @Inject constructor(
    private val dao: MealReactionDao
) : ViewModel() {
    val reactions: StateFlow<Map<String, MealReactionEntity>> =
        dao.observeAll()
            .map { rows -> rows.associateBy { it.mealKey } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyMap())
    fun toggleFavorite(mealKey: String, title: String) {
        viewModelScope.launch {
            val cur = dao.find(mealKey)
            dao.upsert(MealReactionEntity(mealKey, title, cur?.favorite != true,
                cur?.stars ?: 0, cur?.review, System.currentTimeMillis()))
        }
    }
    fun rate(mealKey: String, title: String, stars: Int, review: String) {
        if (stars !in 1..5) return
        viewModelScope.launch {
            val cur = dao.find(mealKey)
            val note = review.trim().take(500).takeIf { it.isNotEmpty() }
            dao.upsert(MealReactionEntity(mealKey, title, cur?.favorite == true,
                stars, note, System.currentTimeMillis()))
        }
    }
    fun clearRating(mealKey: String) {
        viewModelScope.launch {
            val cur = dao.find(mealKey) ?: return@launch
            dao.upsert(cur.copy(stars = 0, review = null,
                updatedAtEpochMillis = System.currentTimeMillis()))
        }
    }
}
