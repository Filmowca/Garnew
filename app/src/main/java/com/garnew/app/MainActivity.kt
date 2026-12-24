package com.garnew.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garnew.app.ui.navigation.GarnewAppRoot
import com.garnew.app.ui.theme.GarnewTheme
import com.garnew.app.ui.viewmodel.GarnewViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_START_ROUTE = "extra_start_route"
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled by system */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        val initialRoute = intent?.getStringExtra(EXTRA_START_ROUTE)

        setContent {
            val viewModel: GarnewViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            GarnewTheme(
                themeMode = state.preferences.themeMode,
                colorPalette = state.preferences.colorPalette,
                amoledTrueBlack = state.preferences.amoledTrueBlack
            ) {
                GarnewAppRoot(
                    viewModel = viewModel,
                    initialExternalRoute = initialRoute
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
