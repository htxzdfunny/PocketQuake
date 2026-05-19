package top.qmqaq.pquake

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import top.qmqaq.pquake.core.service.PocketQuakeService
import top.qmqaq.pquake.ui.navigation.PocketQuakeNav
import top.qmqaq.pquake.ui.theme.PocketQuakeTheme

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        setContent {
            PocketQuakeTheme {
                PocketQuakeNav(
                    onStartService = ::startListeningService,
                    onStopService = ::stopListeningService,
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun startListeningService() {
        ContextCompat.startForegroundService(
            this,
            Intent(this, PocketQuakeService::class.java),
        )
    }

    private fun stopListeningService() {
        stopService(Intent(this, PocketQuakeService::class.java))
    }
}
