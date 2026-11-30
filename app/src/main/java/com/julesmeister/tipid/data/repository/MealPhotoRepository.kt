package com.julesmeister.tipid.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.julesmeister.tipid.data.local.TipidDatabase
import com.julesmeister.tipid.data.local.photo.MealPhotoCodec
import com.julesmeister.tipid.data.local.photo.MealPhotoEntity
import com.julesmeister.tipid.data.local.household.HouseholdIdentity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/** Meal photos stored offline: JPEG files in app storage, references in Room. */
@Singleton
class MealPhotoRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    database: TipidDatabase,
    private val identity: HouseholdIdentity
) {
    private val dao = database.mealPhotoDao()

    private fun folder(): File = File(context.filesDir, FOLDER).also { it.mkdirs() }

    fun fileFor(photo: MealPhotoEntity): File = File(folder(), photo.fileName)

    fun observeForRecipe(recipeId: String): Flow<List<MealPhotoEntity>> =
        dao.observeForRecipe(recipeId)

    fun observeAll(): Flow<List<MealPhotoEntity>> = dao.observeAll()

    /** Copies and compresses one image. Returns null when it cannot be read. */
    suspend fun importImage(recipeId: String, uri: Uri): MealPhotoEntity? = withContext(Dispatchers.IO) {
        val bitmap = MealPhotoCodec.decodeUri(context.contentResolver, uri, MAX_EDGE)
            ?: return@withContext null
        val id = UUID.randomUUID().toString()
        val name = "$id.jpg"
        val target = File(folder(), name)
        val written = runCatching {
            FileOutputStream(target).use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        }.getOrDefault(false)
        val width = bitmap.width
        val height = bitmap.height
        bitmap.recycle()
        if (!written || target.length() == 0L) {
            target.delete()
            return@withContext null
        }
        val existing = dao.listForRecipe(recipeId)
        val who = identity.current()
        val now = System.currentTimeMillis()
        val row = MealPhotoEntity(
            id = id,
            recipeId = recipeId,
            fileName = name,
            caption = "",
            position = (existing.maxOfOrNull { it.position } ?: -1) + 1,
            isCover = existing.none { it.isCover },
            width = width,
            height = height,
            syncState = SYNC_LOCAL,
            householdId = who.householdId,
            updatedByMemberId = who.memberId,
            revision = 1,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        dao.upsert(row)
        row
    }

    suspend fun setCover(photo: MealPhotoEntity) {
        val now = System.currentTimeMillis()
        val rows = dao.listForRecipe(photo.recipeId)
        dao.upsertAll(rows.map { it.copy(isCover = it.id == photo.id, updatedAtEpochMillis = now) })
    }

    suspend fun updateCaption(photo: MealPhotoEntity, caption: String) {
        val current = dao.getById(photo.id) ?: return
        val clean = caption.trim().take(120)
        dao.upsert(current.copy(caption = clean, updatedAtEpochMillis = System.currentTimeMillis()))
    }

    /** Moves a photo one place left (-1) or right (+1). */
    suspend fun move(photo: MealPhotoEntity, delta: Int) {
        val rows = dao.listForRecipe(photo.recipeId).toMutableList()
        val from = rows.indexOfFirst { it.id == photo.id }
        val to = from + delta
        if (from < 0 || to < 0 || to > rows.lastIndex) return
        val moved = rows.removeAt(from)
        rows.add(to, moved)
        val now = System.currentTimeMillis()
        dao.upsertAll(rows.mapIndexed { index, row -> row.copy(position = index, updatedAtEpochMillis = now) })
    }

    suspend fun delete(photo: MealPhotoEntity) {
        dao.deleteById(photo.id)
        withContext(Dispatchers.IO) { fileFor(photo).delete() }
        if (photo.isCover) {
            val next = dao.listForRecipe(photo.recipeId).firstOrNull()
            if (next != null) {
                dao.upsert(next.copy(isCover = true, updatedAtEpochMillis = System.currentTimeMillis()))
            }
        }
    }

    private companion object {
        const val FOLDER = "meal_photos"
        const val MAX_EDGE = 1600
        const val QUALITY = 86
        const val SYNC_LOCAL = "LOCAL"
    }
}
