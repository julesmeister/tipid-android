package com.julesmeister.tipid.data.repository

import com.julesmeister.tipid.data.local.dao.PantryDao
import com.julesmeister.tipid.data.mapper.toDomain
import com.julesmeister.tipid.data.mapper.toEntity
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.repository.PantryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomPantryRepository @Inject constructor(
    private val pantryDao: PantryDao
) : PantryRepository {

    override fun observeAll(): Flow<List<PantryItem>> {
        return pantryDao.observeAll().map { entities ->
            entities.map { entity ->
                entity.toDomain()
            }
        }
    }

    override fun search(
        query: String
    ): Flow<List<PantryItem>> {
        return pantryDao.search(query.trim()).map { entities ->
            entities.map { entity ->
                entity.toDomain()
            }
        }
    }

    override fun observeExpiringBetween(
        startEpochDay: Long,
        endEpochDay: Long
    ): Flow<List<PantryItem>> {
        return pantryDao.observeExpiringBetween(
            startEpochDay = startEpochDay,
            endEpochDay = endEpochDay
        ).map { entities ->
            entities.map { entity ->
                entity.toDomain()
            }
        }
    }

    override fun observeItemCount(): Flow<Int> {
        return pantryDao.observeItemCount()
    }

    override suspend fun getById(
        id: String
    ): PantryItem? {
        return pantryDao.getById(id)?.toDomain()
    }

    override suspend fun save(
        item: PantryItem
    ) {
        pantryDao.upsert(item.toEntity())
    }

    override suspend fun saveAll(
        items: List<PantryItem>
    ) {
        pantryDao.upsertAll(
            items.map(PantryItem::toEntity)
        )
    }

    override suspend fun deleteById(
        id: String
    ) {
        pantryDao.deleteById(id)
    }

    override suspend fun deleteAll() {
        pantryDao.deleteAll()
    }
}