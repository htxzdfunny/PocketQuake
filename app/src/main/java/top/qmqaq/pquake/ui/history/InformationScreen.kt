package top.qmqaq.pquake.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.qmqaq.pquake.core.time.DeviceTimeFormatter
import top.qmqaq.pquake.data.history.HistoricalQuakeEvent
import top.qmqaq.pquake.data.history.HistorySourceStatus
import top.qmqaq.pquake.data.station.StationFrame
import top.qmqaq.pquake.data.station.StationSourceStatus
import top.qmqaq.pquake.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InformationScreen(
    viewModel: MainViewModel,
    onHistoryEventClick: (HistoricalQuakeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val history by viewModel.historyState.collectAsState()
    val station by viewModel.stationState.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("信息平台") })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                StationSummaryCard(
                    frame = station.frame,
                    statuses = station.statuses,
                    refreshing = station.refreshing,
                    onRefresh = viewModel::refreshStations,
                )
            }

            item {
                HistoryControlCard(
                    minMagnitude = history.minMagnitude,
                    sourceOptions = history.sourceOptions,
                    enabledSources = history.enabledSources,
                    refreshing = history.refreshing,
                    onToggleSource = viewModel::toggleHistorySource,
                    onMinMagnitude = viewModel::updateHistoryMinMagnitude,
                    onRefresh = viewModel::refreshHistory,
                )
            }

            item {
                SourceStatusText(statuses = history.statuses)
            }

            if (history.events.isEmpty()) {
                item {
                    Text(
                        text = if (history.refreshing) "正在刷新历史地震信息" else "暂无符合筛选条件的历史地震",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            } else {
                items(history.events, key = { it.id }) { event ->
                    HistoryEventCard(event = event, onClick = { onHistoryEventClick(event) })
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StationSummaryCard(
    frame: StationFrame?,
    statuses: List<StationSourceStatus>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "实时测站网",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedButton(onClick = onRefresh, enabled = !refreshing) {
                    Text(if (refreshing) "刷新中" else "刷新")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (frame == null) {
                Text("暂无测站数据", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("${frame.source} · ${frame.observations.size} 个测站 · 活动 ${frame.activeCount} 个")
                Text(
                    text = "最大实时强度 %.1f · %s".format(
                        frame.maxIntensity,
                        DeviceTimeFormatter.formatHomeTimestamp(frame.observedAtMillis),
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            statuses.forEach { status ->
                Text(
                    text = when (status) {
                        is StationSourceStatus.Updated -> "${status.sourceName} 已更新 ${status.observationCount} 个测站"
                        is StationSourceStatus.Error -> "${status.sourceName} 失败：${status.message}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HistoryControlCard(
    minMagnitude: Double,
    sourceOptions: Set<String>,
    enabledSources: Set<String>,
    refreshing: Boolean,
    onToggleSource: (String, Boolean) -> Unit,
    onMinMagnitude: (Double) -> Unit,
    onRefresh: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "历史地震",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Button(onClick = onRefresh, enabled = !refreshing) {
                    Text(if (refreshing) "刷新中" else "刷新")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "历史信息仅用于查询和辅助参考，不触发实时预警通知。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.0, 3.0, 5.0).forEach { value ->
                    FilterChip(
                        selected = minMagnitude == value,
                        onClick = { onMinMagnitude(value) },
                        label = { Text(if (value == 0.0) "全部" else "M$value+") },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sourceOptions.forEach { source ->
                    val enabled = source in enabledSources
                    FilterChip(
                        selected = enabled,
                        onClick = { onToggleSource(source, !enabled) },
                        label = { Text(source) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceStatusText(statuses: List<HistorySourceStatus>) {
    if (statuses.isEmpty()) return
    Column {
        statuses.forEach { status ->
            Text(
                text = when (status) {
                    is HistorySourceStatus.Updated ->
                        "${status.sourceName} 已刷新 ${status.itemCount} 条 · ${DeviceTimeFormatter.formatHomeTimestamp(status.refreshedAtMillis)}"
                    is HistorySourceStatus.Error ->
                        "${status.sourceName} 失败：${status.message}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HistoryEventCard(event: HistoricalQuakeEvent, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "${event.magnitude.label} · ${event.epicenter.placeName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "深度 ${event.depthKm} km · ${DeviceTimeFormatter.formatHomeTimestamp(event.occurredAtMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "来源：${event.source}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
