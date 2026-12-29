package com.aurox.gotham.data.parking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.usecase.parking.CheckSameDaySuspensionUseCase
import com.aurox.gotham.domain.usecase.parking.PostDueAlertsUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** Handles the parking alarms, and restores them after a reboot, update or clock change. */
class ParkingAlertReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun alerts(): AlertScheduler
        fun postDueAlerts(): PostDueAlertsUseCase
        fun checkSuspension(): CheckSameDaySuspensionUseCase
    }

    override fun onReceive(context: Context, intent: Intent) {
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, Dependencies::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                when (intent.action) {
                    ACTION_ALERT -> {
                        intent.getStringExtra(EXTRA_AT)?.let { deps.postDueAlerts()(LocalDateTime.parse(it)) }
                        deps.alerts().rescheduleAfterAlert()
                    }
                    ACTION_CHECK -> {
                        deps.checkSuspension()()
                        deps.alerts().reschedule()
                    }
                    else -> deps.alerts().reschedule()
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_ALERT = "com.aurox.gotham.PARKING_ALERT"
        const val ACTION_CHECK = "com.aurox.gotham.SUSPENSION_CHECK"
        const val EXTRA_AT = "at"
    }
}
