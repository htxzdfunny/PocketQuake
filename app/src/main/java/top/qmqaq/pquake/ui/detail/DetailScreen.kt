package top.qmqaq.pquake.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.qmqaq.pquake.core.time.DeviceTimeFormatter
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.station.StationFrame
import top.qmqaq.pquake.domain.SeismicWaveCalculator
import top.qmqaq.pquake.domain.UserLocation
import top.qmqaq.pquake.domain.station.StationIntensityDescriber
import top.qmqaq.pquake.ui.home.warningLevelColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    event: QuakeEvent,
    onBack: () -> Unit,
    userLatitude: Double = Double.NaN,
    userLongitude: Double = Double.NaN,
    stationFrame: StationFrame? = null,
    modifier: Modifier = Modifier,
) {
    val warningColor = warningLevelColor(event.warningLevel)
    val userLocation = UserLocation(userLatitude, userLongitude)
    val waveResult = remember(event, userLatitude, userLongitude) {
        if (userLocation.isValid) {
            SeismicWaveCalculator.calculate(
                userLocation = userLocation,
                epicenterLat = event.epicenter.latitude,
                epicenterLng = event.epicenter.longitude,
                depthKm = event.depthKm,
                magnitude = event.magnitude.value,
            )
        } else null
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("事件详情") },
            navigationIcon = {
                Text(
                    text = "← 返回",
                    modifier = Modifier
                        .clickable(onClick = onBack)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = event.magnitude.label,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = warningColor,
                    )
                    Text(
                        text = event.warningLevel.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = warningColor,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DetailRow("震中位置", event.epicenter.placeName)
                    DetailRow("纬度", "${event.epicenter.latitude}°")
                    DetailRow("经度", "${event.epicenter.longitude}°")
                    DetailRow("震源深度", "${event.depthKm} km")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (waveResult != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "地震波到达预测",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = warningColor,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        DetailRow("震中距离", "%.0f km".format(waveResult.distanceKm))
                        DetailRow("P波到达", waveResult.pWaveArrivalFormatted)
                        DetailRow("S波到达", waveResult.sWaveArrivalFormatted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "预估本地烈度：${waveResult.intensityDescription}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = warningColor,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DetailRow("发震时间", formatDetailTimestamp(event.occurredAtMillis))
                    DetailRow("接收时间", formatDetailTimestamp(event.receivedAtMillis))
                    DetailRow("信息类型", event.kind.displayName)
                    if (event.isMerged) {
                        DetailRow("数据来源", "多来源确认（${event.sourceReports.size}个来源）")
                        event.sourceReports.forEach { report ->
                            DetailRow("  ${report.sourceName}", "ID: ${report.rawEventId}")
                        }
                    } else {
                        DetailRow("数据来源", event.source)
                    }
                    DetailRow("规范事件 ID", event.canonicalId)
                }
            }

            if (stationFrame != null && stationFrame.observations.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "烈度速报测站观测",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${stationFrame.source} · ${stationFrame.observations.size} 个测站 · " +
                                    StationIntensityDescriber.scaleName(stationFrame.source),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        stationFrame.observations
                            .sortedByDescending { it.intensity }
                            .take(MAX_DETAIL_STATIONS)
                            .forEach { observation ->
                                DetailRow(
                                    observation.station.name,
                                    "%s (%.2f°, %.2f°)".format(
                                        StationIntensityDescriber.describe(stationFrame.source, observation.intensity),
                                        observation.station.latitude,
                                        observation.station.longitude,
                                    ),
                                )
                            }
                        if (stationFrame.observations.size > MAX_DETAIL_STATIONS) {
                            Text(
                                text = "仅展示强度最高的 $MAX_DETAIL_STATIONS 个测站",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "免责声明",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "PocketQuake 为公益开源项目，所有地震预警信息均来自公开第三方数据源，" +
                                "仅供学习和辅助参考，不保证信息的实时性、准确性和完整性。" +
                                "一切以中国地震局或相关权威机构官方发布为准。" +
                                "因使用本应用信息造成的任何损失，开发者不承担任何责任。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private fun formatDetailTimestamp(epochMillis: Long): String {
    return DeviceTimeFormatter.formatDetailTimestamp(epochMillis)
}

private const val MAX_DETAIL_STATIONS = 10
