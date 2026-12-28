package com.aurox.gotham.data.parking

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.aurox.gotham.domain.parking.NextCleaning
import com.aurox.gotham.domain.repository.ParkingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ParkingAlerts @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: ParkingRepository
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    val canBeExact: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    /** Replaces any pending alert with the next one due for the saved spot. */
    suspend fun reschedule(after: LocalDateTime = LocalDateTime.now()) {
        val spot = repository.spot.first()
        alarms.cancel(pendingIntent(null))
        if (spot == null) return
        val suspended = repository.suspendedDates()
        var from = after
        repeat(MAX_LOOKAHEAD) {
            val cleaning = NextCleaning.find(spot.blockFace.rules, from, suspended) ?: return
            val alert = listOf(
                cleaning.start.toLocalDate().minusDays(1).atTime(EVENING) to false,
                cleaning.start.minusMinutes(LEAD_MINUTES) to true
            ).firstOrNull { it.first > after }
            if (alert != null) {
                set(alert.first, pendingIntent(Alert(cleaning.start, alert.second)))
                return
            }
            from = cleaning.end
        }
    }

    private fun set(at: LocalDateTime, intent: PendingIntent) {
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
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
