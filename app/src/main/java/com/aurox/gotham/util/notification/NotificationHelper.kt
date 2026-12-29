package com.aurox.gotham.util.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.aurox.gotham.MainActivity
import com.aurox.gotham.R
import com.aurox.gotham.domain.model.Ticket
import com.aurox.gotham.domain.parking.DueAlert
import com.aurox.gotham.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    fun showNewTicketsNotification(tickets: List<Ticket>) {
        if (tickets.isEmpty()) return

        val title = if (tickets.size == 1) "New violation" else "New violations"
        val content = "Click to view in app"

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "ticket_list?statusFilter=UNPAID")
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_NEW_TICKETS_ID)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(Constants.NOTIFICATION_ID_NEW_TICKETS, notification)
    }

    fun showUnpaidReminderNotification(count: Int) {
        if (count <= 0) return

        val title = "Unpaid Ticket Reminder"
        val content = "You have $count unpaid ticket${if (count > 1) "s" else ""}"

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "ticket_list?statusFilter=UNPAID")
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_REMINDERS_ID)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(Constants.NOTIFICATION_ID_UNPAID_REMINDER, notification)
    }

    fun showDeadlineReminderNotification(count: Int, nearestDaysLeft: Int) {
        if (count <= 0) return

        val dayLabel = if (nearestDaysLeft == 1) "day" else "days"
        val title = "Payment Deadline Reminder"
        val content = "$count ticket${if (count > 1) "s are" else " is"} due within $nearestDaysLeft $dayLabel"

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "ticket_list?statusFilter=UNPAID")
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_REMINDERS_ID)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(Constants.NOTIFICATION_ID_DEADLINE_REMINDER, notification)
    }

    fun showParkingAlert(alert: DueAlert) {
        val vehicleId = alert.spot.vehicleId.toInt()
        val time = alert.window.start.format(DateTimeFormatter.ofPattern("h:mm a"))
        val title = if (alert.soon) "Move your car by $time" else "Move your car tomorrow by $time"
        val content = "Street cleaning on ${alert.spot.blockFace.street}"
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "spot/${alert.spot.vehicleId}")
        }
        val pendingIntent = PendingIntent.getActivity(
            context, PARKING_REQUEST_BASE + vehicleId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_PARKING_ID)
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        notificationManager.notify(PARKING_TAG, vehicleId, notification)
    }

    private companion object {
        const val PARKING_TAG = "parking"
        const val PARKING_REQUEST_BASE = 1000
    }
}
