package com.aurox.gotham.data.parking

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.PostedWindows
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDateTime
import java.time.LocalTime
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
        val after = LocalDateTime.now(clock)
        val spot = spots.spot.first()
        alarms.cancel(pendingIntent(null))
        if (spot == null) return
        val suspended = suspensions.suspendedDates()
        var from = after
        repeat(MAX_LOOKAHEAD) {
            val window = PostedWindows.find(spot.blockFace.rules, from, suspended) ?: return
            val alert = listOf(
                window.start.toLocalDate().minusDays(1).atTime(EVENING) to false,
                window.start.minusMinutes(LEAD_MINUTES) to true
            ).firstOrNull { it.first > after }
            if (alert != null) {
                set(alert.first, pendingIntent(Alert(window.start, alert.second)))
                return
            }
            from = window.end
        }
    }

    private fun set(at: LocalDateTime, intent: PendingIntent) {
        val millis = at.atZone(clock.zone).toInstant().toEpochMilli()
        if (canBeExact) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        }
    }

    private fun pendingIntent(alert: Alert?): PendingIntent {
        val intent = Intent(context, ParkingAlertReceiver::class.java).setAction(ParkingAlertReceiver.ACTION)
        alert?.let {
            intent.putExtra(ParkingAlertReceiver.EXTRA_START, it.start.toString())
            intent.putExtra(ParkingAlertReceiver.EXTRA_SOON, it.soon)
        }
        return PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private data class Alert(val start: LocalDateTime, val soon: Boolean)

    private companion object {
        val EVENING: LocalTime = LocalTime.of(20, 0)
        const val LEAD_MINUTES = 15L
        const val MAX_LOOKAHEAD = 3
    }
}
