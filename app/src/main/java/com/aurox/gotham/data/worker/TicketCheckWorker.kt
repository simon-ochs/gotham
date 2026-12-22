package com.aurox.gotham.data.worker

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.aurox.gotham.domain.usecase.sync.CheckForNewTicketsUseCase
import com.aurox.gotham.domain.usecase.location.EnrichTicketLocationsUseCase
import com.aurox.gotham.util.Constants
import com.aurox.gotham.util.notification.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@HiltWorker
class TicketCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val checkForNewTicketsUseCase: CheckForNewTicketsUseCase,
    private val enrichTicketLocationsUseCase: EnrichTicketLocationsUseCase,
    private val notificationHelper: NotificationHelper,
    private val dataStore: DataStore<Preferences>
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            when (val result = checkForNewTicketsUseCase()) {
                is com.aurox.gotham.domain.util.Result.Success -> {
                    val newTickets = result.data
                    val notificationsKey = booleanPreferencesKey(Constants.PREF_NOTIFICATIONS_ENABLED)
                    val notificationsEnabled = dataStore.data
                        .map { prefs -> prefs[notificationsKey] != false }
                        .first()

                    if (newTickets.isNotEmpty() && notificationsEnabled) {
                        notificationHelper.showNewTicketsNotification(newTickets)
                    }

                    runCatching { enrichTicketLocationsUseCase() }
                        .onFailure { if (it is CancellationException) throw it }

                    Result.success()
                }
                is com.aurox.gotham.domain.util.Result.Error -> {
                    if (runAttemptCount < 3) {
                        Result.retry()
                    } else {
                        Result.failure()
                    }
                }
                is com.aurox.gotham.domain.util.Result.Loading -> {
                    Result.success()
                }
            }
        } catch (_: Exception) {
            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    companion object {
        const val WORK_NAME = "ticket_check_work"
    }
}
