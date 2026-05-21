package top.qmqaq.pquake.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import top.qmqaq.pquake.core.time.NtpTimeStatus
import top.qmqaq.pquake.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    canUseFullScreenIntent: () -> Boolean,
    onOpenFullScreenIntentSettings: () -> Unit,
    onAutoLocate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settingsState.collectAsState()
    val ntpTimeStatus by viewModel.ntpTimeStatus.collectAsState()
    val autoLocationState by viewModel.autoLocationState.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("设置") })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    SettingsSwitch(
                        title = "模拟数据源",
                        subtitle = "使用 Mock 数据源生成模拟地震事件用于测试。关闭后连接 Wolfx/FAN 实时数据源",
                        checked = settings.mockMode,
                        onCheckedChange = { viewModel.updateMockMode(it) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitch(
                        title = "预警通知",
                        subtitle = "接收地震预警推送通知",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { viewModel.updateNotifications(it) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitch(
                        title = "震动提醒",
                        subtitle = "收到预警时设备震动",
                        checked = settings.vibrationEnabled,
                        onCheckedChange = { viewModel.updateVibration(it) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitch(
                        title = "声音提醒",
                        subtitle = "收到预警时播放提示音",
                        checked = settings.soundEnabled,
                        onCheckedChange = { viewModel.updateSound(it) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    FullScreenIntentPermissionRow(
                        canUseFullScreenIntent = canUseFullScreenIntent,
                        onOpenSettings = onOpenFullScreenIntentSettings,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitch(
                        title = "调试模式",
                        subtitle = "",
                        checked = settings.debugMode,
                        onCheckedChange = { viewModel.updateDebugMode(it) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "时间同步",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "用于判断事件是否仍处于实时告警窗口。NTP 同步失败时会回退系统时间。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "启用 NTP",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = formatNtpStatus(ntpTimeStatus),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.ntpEnabled,
                            onCheckedChange = { viewModel.updateNtpEnabled(it) },
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    var ntpServerInput by remember(settings.ntpServer) {
                        mutableStateOf(settings.ntpServer)
                    }
                    OutlinedTextField(
                        value = ntpServerInput,
                        onValueChange = { ntpServerInput = it },
                        label = { Text("NTP 服务器") },
                        placeholder = { Text("ntp.aliyun.com") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.updateNtpServer(ntpServerInput) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("保存 NTP 服务器")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "我的位置",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "设置你所在的经纬度，用于计算地震波到达时间和预估本地烈度。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onAutoLocate,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !autoLocationState.locating,
                    ) {
                        Text(if (autoLocationState.locating) "正在定位..." else "自动定位当前位置")
                    }
                    val autoLocationMessage = autoLocationState.message ?: autoLocationState.error
                    if (autoLocationMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = autoLocationMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (autoLocationState.error != null)
                                MaterialTheme.colorScheme.error
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    val latStr = if (settings.userLatitude.isNaN()) "" else settings.userLatitude.toString()
                    val lngStr = if (settings.userLongitude.isNaN()) "" else settings.userLongitude.toString()

                    var latInput by remember(latStr) { mutableStateOf(latStr) }
                    var lngInput by remember(lngStr) { mutableStateOf(lngStr) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = latInput,
                            onValueChange = { latInput = it },
                            label = { Text("纬度") },
                            placeholder = { Text("如 30.67") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedTextField(
                            value = lngInput,
                            onValueChange = { lngInput = it },
                            label = { Text("经度") },
                            placeholder = { Text("如 104.06") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val lat = latInput.toDoubleOrNull()
                            val lng = lngInput.toDoubleOrNull()
                            if (lat != null && lng != null &&
                                lat in -90.0..90.0 && lng in -180.0..180.0
                            ) {
                                viewModel.updateUserLocation(lat, lng)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("保存位置")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "后台保活提示",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "为确保熄屏时能持续接收地震预警信息，PocketQuake 使用前台服务保持后台运行。" +
                                "如果发现服务被系统停止，请尝试以下操作：\n\n" +
                                "1. 在系统设置中关闭 PocketQuake 的电池优化限制\n" +
                                "2. 在最近任务列表中锁定本应用\n" +
                                "3. 允许应用自启动（部分手机厂商）\n\n" +
                                "注：不同 Android 厂商的后台管理策略存在差异，无法保证 100% 后台存活。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun formatNtpStatus(status: NtpTimeStatus): String = when {
    !status.enabled -> "已关闭，使用系统时间"
    status.syncing -> "正在同步：${status.server}"
    status.synchronized -> {
        val offset = if (status.offsetMillis >= 0) "+${status.offsetMillis}" else "${status.offsetMillis}"
        "已同步：${status.server}，偏移 ${offset} ms"
    }
    status.errorMessage != null -> "未同步：${status.errorMessage}，回退系统时间"
    else -> "未同步，等待服务启动"
}

@Composable
private fun FullScreenIntentPermissionRow(
    canUseFullScreenIntent: () -> Boolean,
    onOpenSettings: () -> Unit,
) {
    val required = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    val granted = canUseFullScreenIntent()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "强预警弹出权限",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = when {
                    !required -> "当前 Android 版本不需要额外授权"
                    granted -> "已允许强预警全屏弹出"
                    else -> "未开启时，强预警会降级为高优先级通知"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (required && !granted) {
            Button(onClick = onOpenSettings) {
                Text("去授权")
            }
        }
    }
}

@Composable
private fun SettingsSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
