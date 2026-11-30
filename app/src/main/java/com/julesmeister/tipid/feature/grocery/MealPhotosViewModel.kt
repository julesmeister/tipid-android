package com.julesmeister.tipid.feature.grocery

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.photo.MealPhotoCover
import com.julesmeister.tipid.data.local.photo.MealPhotoEntity
import com.julesmeister.tipid.data.repository.MealPhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MealPhotosViewModel @Inject constructor(
    private val repository: MealPhotoRepository
) : ViewModel() {
    private val recipeId = MutableStateFlow<String?>(null)
    private val busyState = MutableStateFlow(false)
    private val messageState = MutableStateFlow<String?>(null)
    val busy: StateFlow<Boolean> = busyState.asStateFlow()
    val message: StateFlow<String?> = messageState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val photos: StateFlow<List<MealPhotoEntity>> = recipeId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeForRecipe(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val covers: StateFlow<Map<String, MealPhotoCover>> =
        repository.observeAll().map { rows ->
            rows.groupBy { it.recipeId }.mapValues { entry ->
                val cover = entry.value.firstOrNull { it.isCover } ?: entry.value.first()
                MealPhotoCover(
                    repository.fileFor(cover), entry.value.size, cover.updatedAtEpochMillis
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyMap())

    fun open(id: String) {
        if (recipeId.value != id) recipeId.value = id
    }

    fun fileFor(photo: MealPhotoEntity): File = repository.fileFor(photo)

    fun notify(text: String) {
        messageState.value = text
    }

    fun clearMessage() {
        messageState.value = null
    }

    fun add(uris: List<Uri>) {
        val id = recipeId.value ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            busyState.value = true
            var added = 0
            var failed = 0
            try {
                for (uri in uris.take(12)) {
                    if (repository.importImage(id, uri) != null) added++ else failed++
                }
                messageState.value = when {
                    added == 0 -> "Tipid could not read that image. Try another one."
                    failed > 0 -> "Added $added photos. $failed could not be read."
                    added == 1 -> "Photo added. It stays on this device, even offline."
                    else -> "Added $added photos. They stay on this device, even offline."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                messageState.value = "Could not save the photo. Try again."
            } finally {
                busyState.value = false
            }
        }
    }

    fun setCover(photo: MealPhotoEntity) =
        perform("Cover photo updated.") { repository.setCover(photo) }

    fun updateCaption(photo: MealPhotoEntity, caption: String) =
        perform("Caption saved.") { repository.updateCaption(photo, caption) }

    fun move(photo: MealPhotoEntity, delta: Int) =
        perform(null) { repository.move(photo, delta) }

    fun delete(photo: MealPhotoEntity) =
        perform("Photo deleted.") { repository.delete(photo) }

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
