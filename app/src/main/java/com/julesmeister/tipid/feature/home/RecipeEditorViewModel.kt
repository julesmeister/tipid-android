package com.julesmeister.tipid.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.repository.RecipeRepository
import com.julesmeister.tipid.domain.repository.RecipeSource
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RecipeEditorUiState(val saving: Boolean = false, val error: String? = null)

@HiltViewModel
class RecipeEditorViewModel @Inject constructor(
    private val repository: RecipeRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(RecipeEditorUiState())
    val state: StateFlow<RecipeEditorUiState> = mutableState.asStateFlow()

    fun save(recipe: PantryRecipe, onSaved: () -> Unit) {
        if (mutableState.value.saving) return
        mutableState.value = RecipeEditorUiState(saving = true)
        viewModelScope.launch {
            try {
                repository.upsertAll(listOf(recipe), RecipeSource.USER)
                mutableState.value = RecipeEditorUiState()
                onSaved()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = RecipeEditorUiState(error = "Could not save the recipe. Try again.")
            }
        }
    }

    fun archive(recipeId: String) {
        viewModelScope.launch {
            try {
                repository.archive(recipeId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = RecipeEditorUiState(error = "Could not archive the recipe.")
            }
        }
    }

    fun clearError() {
        mutableState.value = RecipeEditorUiState()
    }
}
