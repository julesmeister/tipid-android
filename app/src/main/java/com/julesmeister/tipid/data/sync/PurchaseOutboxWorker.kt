package com.julesmeister.tipid.data.sync

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import androidx.work.*
import com.julesmeister.tipid.core.auth.AuthRepository
import com.julesmeister.tipid.data.local.TipidDatabase
import com.julesmeister.tipid.data.repository.PurchaseSyncGraph
import com.julesmeister.tipid.data.repository.PurchaseSyncRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

internal object PurchaseOutboxPolicy {
    fun maySend(owner: String, active: String?, credential: String?): Boolean =
        owner.isNotBlank() && owner == active && owner == credential

    fun fitsTransaction(items: Int, observations: Int): Boolean =
        items > 0 && observations >= 0 && items.toLong() + observations.toLong() <= 99L
}

@Singleton
class PurchaseSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val auth: AuthRepository
) {
    fun ownerOf(token: String?): String? {
        val parts = token?.split('.') ?: return null
        if (parts.size != 3) return null
        return runCatching {
            val bytes = java.util.Base64.getUrlDecoder().decode(parts[1])
            val claims = JSONObject(bytes.toString(Charsets.UTF_8))
            (claims.opt("sub") as? String)?.takeIf {
                it.isNotBlank() && claims.optString("token_use") == "access"
            }
        }.getOrNull()
    }

    fun currentOwner(): String? =
        auth.session.value.takeIf { it.isAuthenticated }?.accessToken?.let(::ownerOf)

    private val connected = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun kick() = schedule {
        enqueueUniqueWork("tipid-purchase-outbox-immediate", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<PurchaseOutboxWorker>().setConstraints(connected)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS).build())
    }

    fun scheduleRecovery() = schedule {
        enqueueUniquePeriodicWork("tipid-purchase-outbox-recovery", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<PurchaseOutboxWorker>(15, TimeUnit.MINUTES)
                .setConstraints(connected).build())
    }

    private fun schedule(action: WorkManager.() -> Unit) {
        try {
            WorkManager.getInstance(context).action()
        } catch (_: IllegalStateException) {
            Log.w("TipidPurchaseSync", "WorkManager unavailable; purchases remain queued.")
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PurchaseOutboxDependencies {
    fun database(): TipidDatabase
    fun authRepository(): AuthRepository
    fun purchaseSyncRepository(): PurchaseSyncRepository
    fun purchaseSyncScheduler(): PurchaseSyncScheduler
}

class PurchaseOutboxWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = try {
        drainLock.withLock { drain() }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        Log.w("TipidPurchaseSync", "Could not drain purchase outbox; retry scheduled.")
        Result.retry()
    }

    private suspend fun drain(): Result {
        val deps = EntryPointAccessors.fromApplication(
            applicationContext, PurchaseOutboxDependencies::class.java)
        val scheduler = deps.purchaseSyncScheduler()
        val owner = scheduler.currentOwner() ?: return Result.success()
        val db = deps.database()
        val outbox = db.purchaseSyncOutboxDao()
        val purchases = db.purchaseDao()
        val batch = outbox.pending(owner, 10)
        var retry = batch.size == 10
        for (row in batch) {
            currentCoroutineContext().ensureActive()
            if (scheduler.currentOwner() != owner) return Result.success()
            val graph = db.withTransaction {
                outbox.purchase(row.purchaseId)?.let { purchase ->
                    PurchaseSyncGraph(purchase, purchases.getPurchaseItems(purchase.id),
                        purchases.getPurchaseObservations(purchase.id))
                }
            } ?: continue
            if (!PurchaseOutboxPolicy.fitsTransaction(graph.items.size, graph.observations.size)) {
                outbox.finishAttempt(row.purchaseId, owner, "FAILED_PERMANENT", "UNSUPPORTED_GRAPH_SIZE")
                continue
            }
            val token = deps.authRepository().freshAccessToken() ?: return Result.retry()
            if (!PurchaseOutboxPolicy.maySend(row.ownerSubject, scheduler.currentOwner(),
                    scheduler.ownerOf(token))) return Result.success()
            val uploaded = withTimeoutOrNull(30_000L) {
                val result = deps.purchaseSyncRepository().push(graph, token)
                val error = result.exceptionOrNull()
                if (error is CancellationException) throw error
                result.isSuccess
            } ?: false
            currentCoroutineContext().ensureActive()
            if (uploaded) {
                outbox.finishAttempt(row.purchaseId, owner, "SYNCED", null)
            } else {
                outbox.finishAttempt(row.purchaseId, owner, "FAILED_RETRYABLE", "UPLOAD_NOT_ACKNOWLEDGED")
                retry = true
            }
        }
        return if (retry) Result.retry() else Result.success()
    }

    private companion object { val drainLock = Mutex() }
}
