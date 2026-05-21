package top.qmqaq.pquake

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import top.qmqaq.pquake.core.location.AmapOneShotLocator
import top.qmqaq.pquake.core.location.AutoLocationResult
import top.qmqaq.pquake.core.location.toUserLocationOrNull
import top.qmqaq.pquake.core.notification.FullScreenIntentPermission
import top.qmqaq.pquake.core.service.PocketQuakeService
import top.qmqaq.pquake.ui.MainViewModel
import top.qmqaq.pquake.ui.navigation.PocketQuakeNav
import top.qmqaq.pquake.ui.theme.PocketQuakeTheme

class MainActivity : ComponentActivity() {
    private var showFullScreenIntentPermissionDialog by mutableStateOf(false)
    private var mainViewModel: MainViewModel? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            locateOnce()
        } else {
            mainViewModel?.markAutoLocationFailure("定位权限未开启，无法自动获取当前位置")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        setContent {
            PocketQuakeTheme {
                PocketQuakeNav(
                    onStartService = ::requestFullScreenPermissionBeforeStart,
                    onStopService = ::stopListeningService,
                    canUseFullScreenIntent = { FullScreenIntentPermission.canUse(this) },
                    onOpenFullScreenIntentSettings = ::openFullScreenIntentSettings,
                    onViewModelReady = { mainViewModel = it },
                    onAutoLocate = ::requestLocationPermissionAndLocate,
                )
                if (showFullScreenIntentPermissionDialog) {
                    FullScreenIntentPermissionDialog(
                        onOpenSettings = {
                            showFullScreenIntentPermissionDialog = false
                            openFullScreenIntentSettings()
                        },
                        onContinue = {
                            showFullScreenIntentPermissionDialog = false
                            startListeningService()
                        },
                        onDismiss = {
                            showFullScreenIntentPermissionDialog = false
                        },
                    )
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestFullScreenPermissionBeforeStart() {
        if (FullScreenIntentPermission.canUse(this)) {
            startListeningService()
        } else {
            showFullScreenIntentPermissionDialog = true
        }
    }

    private fun openFullScreenIntentSettings() {
        val settingsIntent = FullScreenIntentPermission.settingsIntent(packageName)
        val fallbackIntent = FullScreenIntentPermission.appDetailsIntent(packageName)
        val intent = if (canResolve(settingsIntent)) settingsIntent else fallbackIntent
        startActivity(intent)
    }

    private fun canResolve(intent: Intent): Boolean {
        return intent.resolveActivity(packageManager) != null
    }

    private fun requestLocationPermissionAndLocate() {
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            locateOnce()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    private fun locateOnce() {
        val viewModel = mainViewModel ?: return
        viewModel.markAutoLocationStarted()
        lifecycleScope.launch {
            when (val result = AmapOneShotLocator(this@MainActivity).locate()) {
                is AutoLocationResult.Success -> {
                    val location = result.toUserLocationOrNull()
                    if (location != null) {
                        viewModel.markAutoLocationSuccess(
                            latitude = location.latitude,
                            longitude = location.longitude,
                            accuracyMeters = result.accuracyMeters,
                            address = result.address,
                        )
                    } else {
                        viewModel.markAutoLocationFailure("定位结果经纬度无效")
                    }
                }
                is AutoLocationResult.Failure -> {
                    viewModel.markAutoLocationFailure("定位失败(${result.code})：${result.message}")
                }
            }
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

@Composable
private fun FullScreenIntentPermissionDialog(
    onOpenSettings: () -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("开启强预警弹出权限") },
        text = {
            Text(
                "Android 14 及以上需要额外授权，PocketQuake 才能在强预警时尝试全屏弹出。" +
                    "未开启时仍会启动监听，并通过高优先级通知、声音和震动提醒。",
            )
        },
        confirmButton = {
            TextButton(onClick = onOpenSettings) {
                Text("去授权")
            }
        },
        dismissButton = {
            TextButton(onClick = onContinue) {
                Text("暂不开启")
            }
        },
    )
}
