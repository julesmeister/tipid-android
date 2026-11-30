package com.julesmeister.tipid.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.repository.MealPhotoRepository
import com.julesmeister.tipid.domain.repository.PantryRepository
import com.julesmeister.tipid.domain.repository.RecipeRepository
import com.julesmeister.tipid.domain.repository.RecipeSource
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MealIdeaImportState(
    val ideas: List<MealIdeaDraft> = emptyList(),
    val selected: Set<Int> = emptySet(),
    val error: String? = null,
    val saving: Boolean = false
)

data class ArchivedMealIdea(val id: String, val name: String)

/** Built-in catalog recipes are reseeded, so only user and AI recipes can be changed. */
internal fun isEditableMealIdea(id: String): Boolean =
    DevelopmentRecipeCatalog.recipes.none { it.id == id }

internal fun mealIdeaToRecipe(draft: MealIdeaDraft, id: String): PantryRecipe = PantryRecipe(
    id = id,
    name = draft.name.trim(),
    category = draft.category.ifBlank { "Dinner" },
    servings = draft.servings.coerceIn(1, RecipeDraftLogic.MAX_SERVINGS),
    ingredients = draft.ingredients.take(RecipeDraftLogic.MAX_INGREDIENTS).map {
        PantryRecipeIngredient(
            RecipeDraftLogic.productKey(it.name), it.name.trim(), it.quantity, it.unit, it.optional
        )
    },
    steps = draft.steps,
    artworkSeed = RecipeDraftLogic.artworkSeed(draft.name)
)

@HiltViewModel
class MealIdeasViewModel @Inject constructor(
    private val recipes: RecipeRepository,
    private val pantryRepository: PantryRepository,
    private val photos: MealPhotoRepository
) : ViewModel() {
    val archived: StateFlow<List<PantryRecipe>> = recipes.observeArchived()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val importState = MutableStateFlow(MealIdeaImportState())
    val importing: StateFlow<MealIdeaImportState> = importState.asStateFlow()
    private val messageState = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = messageState.asStateFlow()
    private val lastArchivedState = MutableStateFlow<ArchivedMealIdea?>(null)
    val lastArchived: StateFlow<ArchivedMealIdea?> = lastArchivedState.asStateFlow()

    /** Builds the AI prompt from the latest Pantry and meal ideas. */
    fun preparePrompt(options: MealIdeaPromptOptions, onReady: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val pantry = pantryRepository.observeAll().first()
                val existing = recipes.observeAll().first()
                onReady(buildMealIdeasPrompt(options, pantry, existing))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                messageState.value = "Could not build the prompt. Try again."
            }
        }
    }

    fun readImport(raw: String) {
        viewModelScope.launch {
            val names = runCatching { recipes.observeAll().first().map { it.name } }
                .getOrDefault(emptyList())
            val result = MealIdeasImport.parse(raw, names)
            importState.value = MealIdeaImportState(
                ideas = result.ideas,
                selected = result.ideas.indices.filter { !result.ideas[it].duplicate }.toSet(),
                error = result.error
            )
        }
    }

    fun toggleImport(index: Int) {
        val state = importState.value
        val next = if (index in state.selected) state.selected - index else state.selected + index
        importState.value = state.copy(selected = next)
    }

    fun clearImport() {
        importState.value = MealIdeaImportState()
    }

    fun saveImport() {
        val state = importState.value
        if (state.saving || state.selected.isEmpty()) return
        importState.value = state.copy(saving = true)
        viewModelScope.launch {
            try {
                val chosen = state.selected.sorted().mapNotNull { state.ideas.getOrNull(it) }
                val rows = chosen.map { mealIdeaToRecipe(it, "ai-" + UUID.randomUUID().toString()) }
                recipes.upsertAll(rows, RecipeSource.AI)
                importState.value = MealIdeaImportState()
                messageState.value = if (rows.size == 1) "Saved 1 meal idea." else
                    "Saved " + rows.size + " meal ideas."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                importState.value = state.copy(saving = false, error = "Could not save these ideas. Try again.")
            }
        }
    }

    fun archive(recipe: PantryRecipe) {
        if (!isEditableMealIdea(recipe.id)) return
        perform(null) {
            recipes.archive(recipe.id)
            lastArchivedState.value = ArchivedMealIdea(recipe.id, recipe.name)
        }
    }

    fun undoArchive() {
        val last = lastArchivedState.value ?: return
        lastArchivedState.value = null
        perform(null) { recipes.restore(last.id) }
    }

    fun dismissArchived() {
        lastArchivedState.value = null
    }

    fun restore(recipe: PantryRecipe) {
        perform(recipe.name + " is back in your meal ideas.") { recipes.restore(recipe.id) }
    }

    /** Permanently deletes the recipe and its photos. Planned meals keep their own name. */
    fun delete(recipe: PantryRecipe) {
        if (!isEditableMealIdea(recipe.id)) return
        perform(recipe.name + " was deleted.") {
            photos.observeForRecipe(recipe.id).first().forEach { photos.delete(it) }
            recipes.delete(recipe.id)
        }
    }

    fun toggleFavorite(recipeId: String) {
        perform(null) { recipes.toggleFavorite(recipeId) }
    }

    fun notify(text: String) {
        messageState.value = text
    }

    fun clearMessage() {
        messageState.value = null
    }

    private fun perform(done: String?, action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                if (done != null) messageState.value = done
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                messageState.value = "Something went wrong. Try again."
            }
        }
    }
}
