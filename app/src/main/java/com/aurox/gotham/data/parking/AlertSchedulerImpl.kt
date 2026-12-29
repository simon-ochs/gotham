package com.aurox.gotham.data.parking

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.aurox.gotham.data.worker.WorkManagerScheduler
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.NextAlert
import com.aurox.gotham.domain.parking.SuspensionCheck
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlertSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val spots: ParkedSpotRepository,
    private val suspensions: SuspensionRepository,
    private val settings: ParkingSettingsRepository,
    private val workManagerScheduler: WorkManagerScheduler,
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock
) : AlertScheduler {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val pendingKey = stringPreferencesKey("next_alert_at")
    private val mutex = Mutex()

    override val canBeExact: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    override suspend fun reschedule() = schedule(handled = false)

    override suspend fun rescheduleAfterAlert() = schedule(handled = true)

    private suspend fun schedule(handled: Boolean) = mutex.withLock {
        val now = LocalDateTime.now(clock)
        val saved = spots.spots.first()
        val settings = settings.alerts.first()
        val suspensions = suspensions.suspensions.first()
        val missed = dataStore.data.first()[pendingKey]?.let(LocalDateTime::parse)?.takeIf { !handled && it <= now }

        val next = NextAlert.find(saved, settings, suspensions, after = missed?.minusNanos(1) ?: now, now = now)
        dataStore.edit { if (next == null) it.remove(pendingKey) else it[pendingKey] = next.at.toString() }
        set(ParkingAlertReceiver.ACTION_ALERT, next?.at)
        set(ParkingAlertReceiver.ACTION_CHECK, SuspensionCheck.next(saved, settings, suspensions, now))

        if (saved.isEmpty()) workManagerScheduler.cancelSpotRefresh() else workManagerScheduler.scheduleSpotRefresh()
    }

    private fun set(action: String, at: LocalDateTime?) {
        val intent = Intent(context, ParkingAlertReceiver::class.java)
            .setAction(action)
            .putExtra(ParkingAlertReceiver.EXTRA_AT, at?.toString())
        val pending = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val millis = at?.atZone(clock.zone)?.toInstant()?.toEpochMilli()
        when {
            millis == null -> alarms.cancel(pending)
            canBeExact -> alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
            else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
        }
    }
}
