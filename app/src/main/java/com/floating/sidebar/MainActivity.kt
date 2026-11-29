package com.floating.sidebar

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.floating.sidebar.data.model.ThemeMode
import com.floating.sidebar.ui.screens.home.HomeScreen
import com.floating.sidebar.ui.screens.onboarding.OnboardingScreen
import com.floating.sidebar.ui.screens.settings.SettingsScreen
import com.floating.sidebar.ui.theme.FloatingSidebarTheme
import com.floating.sidebar.utils.PermissionUtils

private enum class Screen { HOME, SETTINGS }

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var notificationAsked = false

    private val notificationLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refreshPermissions()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val apps by viewModel.apps.collectAsStateWithLifecycle()
            val recents by viewModel.recents.collectAsStateWithLifecycle()
            val permissions by viewModel.permissions.collectAsStateWithLifecycle()
            val serviceRunning by viewModel.serviceRunning.collectAsStateWithLifecycle()
            var screen by rememberSaveable { mutableStateOf(Screen.HOME) }

            val current = settings

            FloatingSidebarTheme(
                themeMode = current?.themeMode ?: ThemeMode.SYSTEM,
                accent = Color(current?.accentColor ?: 0xFF6750A4L)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when {
                        current == null -> Unit

                        !current.onboardingDone -> OnboardingScreen(
                            apps = apps,
                            favorites = current.favorites.toSet(),
                            side = current.side,
                            overlayGranted = permissions.overlay,
                            notificationsGranted = permissions.notifications,
                            onRequestOverlay = ::requestOverlay,
                            onRequestNotifications = ::requestNotifications,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onSideChange = viewModel::setSide,
                            onFinish = viewModel::finishOnboarding
                        )

                        screen == Screen.SETTINGS -> {
                            BackHandler { screen = Screen.HOME }
                            SettingsScreen(
                                settings = current,
                                onChange = viewModel::saveSettingsFromUi,
                                onBack = { screen = Screen.HOME },
                                onReopenOnboarding = {
                                    screen = Screen.HOME
                                    viewModel.reopenOnboarding()
                                }
                            )
                        }

                        else -> HomeScreen(
                            settings = current,
                            apps = apps,
                            recents = recents,
                            overlayGranted = permissions.overlay,
                            usageAccessGranted = permissions.usageAccess,
                            batteryUnrestricted = permissions.batteryUnrestricted,
                            serviceRunning = serviceRunning,
                            onToggleService = viewModel::setSidebarEnabled,
                            onRequestOverlay = ::requestOverlay,
                            onRequestUsageAccess = {
                                openSafely(PermissionUtils.usageAccessIntent())
                            },
                            onRequestBattery = {
                                openSafely(PermissionUtils.batterySettingsIntent())
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onLaunch = viewModel::launch,
                            onOpenSettings = { screen = Screen.SETTINGS }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
    }

    private fun requestOverlay() {
        openSafely(PermissionUtils.overlaySettingsIntent(this))
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationAsked) {
            notificationAsked = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // Ya se pidió (o el sistema no muestra diálogo): se abren los ajustes de la app.
            openSafely(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            )
        }
    }

    private fun openSafely(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Algunos fabricantes no tienen esta pantalla de ajustes.
        }
    }
}
