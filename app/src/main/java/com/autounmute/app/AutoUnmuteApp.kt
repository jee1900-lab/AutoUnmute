package com.autounmute.app

import android.app.Application
import com.autounmute.app.system.TimerCoordinator

class AutoUnmuteApp : Application() {

    lateinit var coordinator: TimerCoordinator
        private set

    override fun onCreate() {
        super.onCreate()
        coordinator = TimerCoordinator(this)
        coordinator.notifications.ensureChannels()
        coordinator.alarms.rescheduleAll(coordinator.getAllSchedules())
    }
}
