package top.qmqaq.pquake.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.WarningLevel
import top.qmqaq.pquake.data.source.SourceStatus
import top.qmqaq.pquake.ui.MainViewModel
import top.qmqaq.pquake.ui.theme.InfoBlue
import top.qmqaq.pquake.ui.theme.SafeGreen
import top.qmqaq.pquake.ui.theme.SevereRed
import top.qmqaq.pquake.ui.theme.WarningOrange
import top.qmqaq.pquake.ui.theme.WatchAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onEventClick: (QuakeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRunning by viewModel.isServiceRunning.collectAsState()
    val sourceStatus by viewModel.sourceStatus.collectAsState()
    val sourceStates by viewModel.sourceStates.collectAsState()
    val latestEvent by viewModel.latestEvent.collectAsState()
    val eventHistory by viewModel.eventHistory.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("PocketQuake") })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ServiceStatusCard(
                    isRunning = isRunning,
                    onStart = onStartService,
                    onStop = onStopService,
                )
            }

            item {
                SourceStatusCard(status = sourceStatus, sourceStates = sourceStates)
            }

            item {
                LatestEventCard(
                    event = latestEvent,
                    onClick = { latestEvent?.let(onEventClick) },
                )
            }

            if (eventHistory.isNotEmpty()) {
                item {
                    Text(
                        text = "最近事件",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(eventHistory, key = { it.canonicalId }) { event ->
                    QuakeEventCard(
                        event = event,
                        onClick = { onEventClick(event) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ServiceStatusCard(
    isRunning: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isRunning)
                SafeGreen.copy(alpha = 0.08f)
            else
                MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (isRunning) SafeGreen else Color.Gray),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isRunning) "监听服务运行中" else "监听服务已停止",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = if (isRunning) "后台持续接收地震预警信息" else "点击按钮启动后台监听",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = if (isRunning) onStop else onStart,
                colors = if (isRunning)
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                    )
                else
                    ButtonDefaults.buttonColors(),
            ) {
                Text(if (isRunning) "停止" else "启动")
            }
        }
    }
}

@Composable
private fun SourceStatusCard(
    status: SourceStatus?,
    sourceStates: Map<String, SourceStatus> = emptyMap(),
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "数据源状态",
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))

            if (sourceStates.isNotEmpty()) {
                sourceStates.forEach { (name, state) ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val (label, color) = sourceStateLabel(state)
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$name · $label",
                            style = MaterialTheme.typography.bodySmall,
                            color = color,
                        )
                    }
                }
            } else {
                val (statusText, statusColor) = when (status) {
                    is SourceStatus.Connected -> "已连接 · ${status.sourceName}" to SafeGreen
                    is SourceStatus.Connecting -> "连接中 · ${status.sourceName}" to WatchAmber
                    is SourceStatus.Disconnected -> "已断开 · ${status.sourceName}" to Color.Gray
                    is SourceStatus.Reconnecting -> "重连中(${status.attempt}) · ${status.sourceName}" to WarningOrange
                    is SourceStatus.Error -> "错误 · ${status.sourceName}: ${status.message}" to SevereRed
                    null -> "等待服务启动" to Color.Gray
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColor,
                )
            }
        }
    }
}

private fun sourceStateLabel(status: SourceStatus): Pair<String, Color> = when (status) {
    is SourceStatus.Connected -> "已连接" to SafeGreen
    is SourceStatus.Connecting -> "连接中" to WatchAmber
    is SourceStatus.Disconnected -> "已断开" to Color.Gray
    is SourceStatus.Reconnecting -> "重连中(${status.attempt})" to WarningOrange
    is SourceStatus.Error -> "错误" to SevereRed
}

@Composable
private fun LatestEventCard(
    event: QuakeEvent?,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (event != null) Modifier.clickable(onClick = onClick)
                else Modifier
            ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "最近一次预警",
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (event != null) {
                EventSummary(event)
            } else {
                Text(
                    text = "暂无预警事件",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QuakeEventCard(
    event: QuakeEvent,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        EventSummary(event, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun EventSummary(event: QuakeEvent, modifier: Modifier = Modifier) {
    val warningColor = warningLevelColor(event.warningLevel)
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = event.magnitude.label,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = warningColor,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = event.warningLevel.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = warningColor,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = event.epicenter.placeName,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row {
            Text(
                text = "深度 ${event.depthKm} km",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = formatTimestamp(event.occurredAtMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "来源：${event.source}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

fun warningLevelColor(level: WarningLevel): Color = when (level) {
    WarningLevel.SEVERE -> SevereRed
    WarningLevel.WARNING -> WarningOrange
    WarningLevel.WATCH -> WatchAmber
    WarningLevel.INFO -> InfoBlue
}

private fun formatTimestamp(epochMillis: Long): String {
    val sdf = java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(epochMillis))
}
