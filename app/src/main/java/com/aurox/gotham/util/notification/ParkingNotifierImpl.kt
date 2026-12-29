package com.aurox.gotham.util.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.aurox.gotham.MainActivity
import com.aurox.gotham.R
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.parking.DueAlert
import com.aurox.gotham.domain.parking.ParkingNotifier
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.presentation.navigation.Screen
import com.aurox.gotham.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ParkingNotifierImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: ParkingSettingsRepository,
    private val clock: Clock
) : ParkingNotifier {
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    override suspend fun alert(alert: DueAlert) = show(
        ALERT_TAG,
        ParkingAlertText.title(alert, LocalDate.now(clock)),
        ParkingAlertText.body(alert, settings.riskLevel.first())
    )

    override suspend fun hoursChanged(spot: ParkedSpot) =
        show(HOURS_TAG, "Posted parking hours changed", ParkingAlertText.hoursChanged(spot))

    /** A newer notification replaces an older one of the same kind. */
    private suspend fun show(tag: String, title: String, body: String) {
        if (!settings.alerts.first().enabled) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", Screen.Parking.route)
        }
        val open = PendingIntent.getActivity(
            context, ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_PARKING_ID)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        notificationManager.notify(tag, ID, notification)
    }

    private companion object {
        const val ALERT_TAG = "parking"
        const val HOURS_TAG = "parking_hours"
        const val ID = 1000
    }
}
