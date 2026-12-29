package com.aurox.gotham.data.parking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.NextAlert
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import com.aurox.gotham.util.notification.NotificationHelper
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDateTime

/** Posts parking alerts, and restores the alarm after a reboot, update or clock change. */
class ParkingAlertReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun alerts(): AlertScheduler
        fun notifications(): NotificationHelper
        fun spots(): ParkedSpotRepository
        fun suspensions(): SuspensionRepository
        fun clock(): Clock
    }

    override fun onReceive(context: Context, intent: Intent) {
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, Dependencies::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val at = intent.getStringExtra(EXTRA_AT)?.let(LocalDateTime::parse)
                if (intent.action == ACTION && at != null) {
                    // The city can suspend the rules after the alarm was set
                    deps.suspensions().refresh()
                    val alert = NextAlert.find(
                        deps.spots().spots.first(), at.minusNanos(1), deps.suspensions().dates.first()
                    )
                    val now = LocalDateTime.now(deps.clock())
                    alert?.takeIf { it.at == at }?.due
                        ?.filter { it.window.start > now }
                        ?.forEach(deps.notifications()::showParkingAlert)
                }
                deps.alerts().reschedule()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "com.aurox.gotham.PARKING_ALERT"
        const val EXTRA_AT = "at"
    }
}
