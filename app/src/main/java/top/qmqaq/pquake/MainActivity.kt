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
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import top.qmqaq.pquake.core.location.AmapOneShotLocator
import top.qmqaq.pquake.core.location.AutoLocationResult
import top.qmqaq.pquake.core.location.toUserLocationOrNull
import top.qmqaq.pquake.core.service.PocketQuakeService
import top.qmqaq.pquake.ui.MainViewModel
import top.qmqaq.pquake.ui.navigation.PocketQuakeNav
import top.qmqaq.pquake.ui.theme.PocketQuakeTheme

class MainActivity : ComponentActivity() {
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
                    onStartService = ::startListeningService,
                    onStopService = ::stopListeningService,
                    onViewModelReady = { mainViewModel = it },
                    onAutoLocate = ::requestLocationPermissionAndLocate,
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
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