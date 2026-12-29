package com.aurox.gotham.data.parking

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.NextAlert
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlertSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val spots: ParkedSpotRepository,
    private val suspensions: SuspensionRepository,
    private val clock: Clock
) : AlertScheduler {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    override val canBeExact: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    override suspend fun reschedule() {
        val next = NextAlert.find(spots.spots.first(), LocalDateTime.now(clock), suspensions.dates.first())
        if (next == null) alarms.cancel(pendingIntent(null)) else set(next.at)
    }

    private fun set(at: LocalDateTime) {
        val millis = at.atZone(clock.zone).toInstant().toEpochMilli()
        if (canBeExact) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pendingIntent(at))
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pendingIntent(at))
        }
    }

    private fun pendingIntent(at: LocalDateTime?): PendingIntent {
        val intent = Intent(context, ParkingAlertReceiver::class.java)
            .setAction(ParkingAlertReceiver.ACTION)
            .putExtra(ParkingAlertReceiver.EXTRA_AT, at?.toString())
        return PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
