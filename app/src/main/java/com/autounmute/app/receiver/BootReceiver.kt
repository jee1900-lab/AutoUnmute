package com.autounmute.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.autounmute.app.AutoUnmuteApp

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                val coordinator = (context.applicationContext as AutoUnmuteApp).coordinator
                coordinator.restoreAllAfterBootOrTimeChange()
            }
        }
    }
}
