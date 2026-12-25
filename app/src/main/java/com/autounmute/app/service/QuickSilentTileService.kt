package com.autounmute.app.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.autounmute.app.AutoUnmuteApp
import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.TimerSource
import com.autounmute.app.util.ScheduleCalculator

/**
 * Quick Settings Tile letting users toggle a temporary silent timer with a single tap.
 */
class QuickSilentTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val coordinator = (application as AutoUnmuteApp).coordinator
        val active = coordinator.prefs.activeTimer
        if (active != null && active.endTimeMillis > System.currentTimeMillis()) {
            coordinator.restoreNormalNow(showAlert = false)
        } else {
            val ok = coordinator.startManualSilent(
                durationMinutes = coordinator.prefs.defaultManualMinutes,
                mode = coordinator.prefs.defaultSilentMode,
                restoreVolumePercent = coordinator.prefs.defaultRestoreVolumePercent,
                source = TimerSource.QUICK_TILE
            )
            if (!ok) {
                refreshTile()
                return
            }
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val coordinator = (application as AutoUnmuteApp).coordinator
        val isUrdu = coordinator.prefs.language == AppLanguage.URDU
        val active = coordinator.prefs.activeTimer
        val isActive = active != null && active.endTimeMillis > System.currentTimeMillis()

        if (isActive && active != null) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = if (isUrdu) "عارضی سائلنٹ" else "Temp Silent"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = ScheduleCalculator.formatTimestampClock(active.endTimeMillis)
            }
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = if (isUrdu) "عارضی سائلنٹ" else "Temp Silent"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "${coordinator.prefs.defaultManualMinutes}m"
            }
        }
        tile.updateTile()
    }
}
