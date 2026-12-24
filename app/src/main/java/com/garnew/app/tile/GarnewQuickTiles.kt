package com.garnew.app.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.garnew.app.MainActivity
import com.garnew.app.data.repository.GarnewRepository
import com.garnew.app.ui.navigation.BREATHING_ROUTE
import com.garnew.app.widget.GarnewGlanceWidget
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface GarnewTileEntryPoint {
    fun repository(): GarnewRepository
}

/**
 * Quick Settings Tile 1: Instant "+250 ml" water logging directly from the Android QS shade,
 * showing live progress in the tile subtitle (`1500 / 2200 ml`) and refreshing Glance widgets.
 */
class AddWaterTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            runCatching {
                val repo = EntryPointAccessors.fromApplication(applicationContext, GarnewTileEntryPoint::class.java).repository()
                val total = repo.addWaterMl(250)
                val goal = repo.getSnapshotPreferences().waterBaseGoalMl
                updateSubtitle("$total / $goal ml")
                GarnewGlanceWidget.refreshAll(applicationContext)
            }
        }
    }

    private fun refreshTileState() {
        scope.launch {
            runCatching {
                val repo = EntryPointAccessors.fromApplication(applicationContext, GarnewTileEntryPoint::class.java).repository()
                val total = repo.getTodayWaterTotalMl()
                val goal = repo.getSnapshotPreferences().waterBaseGoalMl
                updateSubtitle("$total / $goal ml")
            }
        }
    }

    private fun updateSubtitle(text: String) {
        val t = qsTile ?: return
        t.state = Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            t.subtitle = text
        }
        t.updateTile()
    }
}

/**
 * Quick Settings Tile 2: Launches the 2-minute Breathing Exercise screen directly,
 * using Android 14+ PendingIntent overload of `startActivityAndCollapse`.
 */
class QuickBreatheTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_ROUTE, BREATHING_ROUTE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                401,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

/**
 * Quick Settings Tile 3: Toggles global Privacy Mode (`STATE_ACTIVE` / `STATE_INACTIVE`)
 * and syncs immediately with the app and all Glance widgets.
 */
class PrivacyModeTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            runCatching {
                val repo = EntryPointAccessors.fromApplication(applicationContext, GarnewTileEntryPoint::class.java).repository()
                val enabled = repo.getSnapshotPreferences().privacyModeEnabled
                applyState(enabled)
            }
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            runCatching {
                val repo = EntryPointAccessors.fromApplication(applicationContext, GarnewTileEntryPoint::class.java).repository()
                val next = !repo.getSnapshotPreferences().privacyModeEnabled
                repo.setPrivacyMode(next)
                applyState(next)
                GarnewGlanceWidget.refreshAll(applicationContext)
            }
        }
    }

    private fun applyState(active: Boolean) {
        val t = qsTile ?: return
        t.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        t.updateTile()
    }
}
