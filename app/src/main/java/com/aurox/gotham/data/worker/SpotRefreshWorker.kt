package com.aurox.gotham.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.aurox.gotham.domain.usecase.parking.RefreshSpotsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SpotRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val refreshSpots: RefreshSpotsUseCase
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = when {
        refreshSpots() -> Result.success()
        runAttemptCount < 3 -> Result.retry()
        else -> Result.failure()
    }

    companion object {
        const val WORK_NAME = "spot_refresh_work"
    }
}
