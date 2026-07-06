package top.qmqaq.pquake.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.qmqaq.pquake.core.time.DeviceTimeFormatter
import top.qmqaq.pquake.data.history.FssnReceiveType
import top.qmqaq.pquake.data.history.HistoricalQuakeEvent
import top.qmqaq.pquake.data.history.HistorySourceStatus
import top.qmqaq.pquake.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InformationScreen(
    viewModel: MainViewModel,
    onHistoryEventClick: (HistoricalQuakeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val history by viewModel.historyState.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("信息平台") })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HistoryControlCard(
                    minMagnitude = history.minMagnitude,
                    sourceOptions = history.sourceOptions,
                    enabledSources = history.enabledSources,
                    fssnReceiveType = history.fssnReceiveType,
                    placeWhitelist = history.placeWhitelist,
                    refreshing = history.refreshing,
                    onToggleSource = viewModel::toggleHistorySource,
                    onMinMagnitude = viewModel::updateHistoryMinMagnitude,
                    onFssnReceiveType = viewModel::updateHistoryFssnReceiveType,
                    onPlaceWhitelist = viewModel::updateHistoryPlaceWhitelist,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryControlCard(
    minMagnitude: Double,
    sourceOptions: Set<String>,
    enabledSources: Set<String>,
    fssnReceiveType: FssnReceiveType,
    placeWhitelist: String,
    refreshing: Boolean,
    onToggleSource: (String, Boolean) -> Unit,
    onMinMagnitude: (Double) -> Unit,
    onFssnReceiveType: (FssnReceiveType) -> Unit,
    onPlaceWhitelist: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
                text = "震级阈值",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.0, 3.0, 5.0).forEach { value ->
                    FilterChip(
                        selected = minMagnitude == value,
                        onClick = { onMinMagnitude(value) },
                        label = { ChipLabel(if (value == 0.0) "全部" else "M$value+") },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "数据来源",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sourceOptions.forEach { source ->
                    val enabled = source in enabledSources
                    FilterChip(
                        selected = enabled,
                        onClick = { onToggleSource(source, !enabled) },
                        label = { ChipLabel(source) },
                    )
                }
            }

            if ("FAN-FSSN" in enabledSources) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "FSSN 接收类型",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = fssnReceiveType == FssnReceiveType.AUTOMATIC_AND_OFFICIAL,
                        onClick = { onFssnReceiveType(FssnReceiveType.AUTOMATIC_AND_OFFICIAL) },
                        label = { ChipLabel("自动和正式测定") },
                    )
                    FilterChip(
                        selected = fssnReceiveType == FssnReceiveType.OFFICIAL_ONLY,
                        onClick = { onFssnReceiveType(FssnReceiveType.OFFICIAL_ONLY) },
                        label = { ChipLabel("仅正式测定") },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            var whitelistInput by remember(placeWhitelist) { mutableStateOf(placeWhitelist) }
            OutlinedTextField(
                value = whitelistInput,
                onValueChange = { whitelistInput = it },
                label = { Text("地名白名单") },
                placeholder = { Text("如 成都|花莲，多个关键词用 | 分隔") },
                supportingText = { Text("震中地名包含关键词时始终显示，不受震级阈值限制") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { onPlaceWhitelist(whitelistInput) },
                enabled = whitelistInput != placeWhitelist,
            ) {
                Text("应用白名单")
            }
        }
    }
}

/** 筛选 chip 标签：强制单行，避免长来源名换行导致 chip 高度不一致。 */
@Composable
private fun ChipLabel(text: String) {
    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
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
