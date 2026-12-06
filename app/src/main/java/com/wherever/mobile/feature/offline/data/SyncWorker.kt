package com.wherever.mobile.feature.offline.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker.Result as WorkResult
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result as DataResult
import com.wherever.mobile.feature.offline.domain.OfflineRepository
import com.wherever.mobile.feature.offline.domain.SyncScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Sin `hilt-work`: el worker toma el repositorio del grafo de Hilt por un EntryPoint (D-81e). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface SyncEntryPoint {
    fun offlineRepository(): OfflineRepository
}

/** Manda la cola y trae los cambios cuando hay red; reintenta con espera creciente si la red falla. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): WorkResult {
        val repository = EntryPointAccessors.fromApplication(applicationContext, SyncEntryPoint::class.java)
            .offlineRepository()
        return when (val result = repository.sync()) {
            is DataResult.Success -> WorkResult.success()
            is DataResult.Failure -> if (result.error.isTransient()) WorkResult.retry() else WorkResult.success()
        }
    }
}

/** Red caída, servidor ocupado o límite de lotes: vale la pena reintentar. Lo demás no cambia solo. */
internal fun AppError.isTransient(): Boolean =
    this is AppError.Network || this is AppError.Timeout || this is AppError.Server || this is AppError.RateLimited

class WorkManagerSyncScheduler @Inject constructor(@ApplicationContext private val context: Context) : SyncScheduler {
    override fun schedule() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    private companion object {
        const val WORK_NAME = "wherever-sync"
        const val BACKOFF_SECONDS = 30L
    }
}
