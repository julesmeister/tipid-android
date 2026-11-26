package com.julesmeister.tipid.data.repository

import com.julesmeister.tipid.data.local.dao.GroceryDao
import com.julesmeister.tipid.data.mapper.toDomain
import com.julesmeister.tipid.data.mapper.toEntity
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.repository.GroceryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomGroceryRepository @Inject constructor(
    private val groceryDao: GroceryDao
) : GroceryRepository {

    override fun observeAll(): Flow<List<GroceryItem>> {
        return groceryDao.observeAll().map { entities ->
            entities.map { entity ->
                entity.toDomain()
            }
        }
    }

    override fun observeRemaining(): Flow<List<GroceryItem>> {
        return groceryDao.observeRemaining().map { entities ->
            entities.map { entity ->
                entity.toDomain()
            }
        }
    }

    override fun observePurchased(): Flow<List<GroceryItem>> {
        return groceryDao.observePurchased().map { entities ->
            entities.map { entity ->
                entity.toDomain()
            }
        }
    }

    override fun search(
        query: String
    ): Flow<List<GroceryItem>> {
        return groceryDao.search(query.trim()).map { entities ->
            entities.map { entity ->
                entity.toDomain()
            }
        }
    }

    override fun observeRemainingEstimatedTotal(): Flow<Double> {
        return groceryDao.observeRemainingEstimatedTotal()
    }

    override fun observeActualSpentTotal(): Flow<Double> {
        return groceryDao.observeActualSpentTotal()
    }

    override suspend fun getById(
        id: String
    ): GroceryItem? {
        return groceryDao.getById(id)?.toDomain()
    }

    override suspend fun save(
        item: GroceryItem
    ) {
        groceryDao.upsert(item.toEntity())
    }

    override suspend fun saveAll(
        items: List<GroceryItem>
    ) {
        groceryDao.upsertAll(
            items.map(GroceryItem::toEntity)
        )
    }

    override suspend fun updatePurchaseStatus(
        id: String,
        isPurchased: Boolean,
        actualPrice: Double?,
        store: String?,
        addToPantry: Boolean,
        purchasedAtEpochMillis: Long?,
        updatedAtEpochMillis: Long
    ) {
        groceryDao.updatePurchaseStatus(
            id = id,
            isPurchased = isPurchased,
            actualPrice = actualPrice,
            store = store,
            addToPantry = addToPantry,
            purchasedAtEpochMillis = purchasedAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis
        )
    }

    override suspend fun deleteById(
        id: String
    ) {
        groceryDao.deleteById(id)
    }

    override suspend fun deletePurchased() {
        groceryDao.deletePurchased()
    }

    override suspend fun deleteAll() {
        groceryDao.deleteAll()
    }
}