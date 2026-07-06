package top.qmqaq.pquake.data.station

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 事件观测点数据入口：按事件时间/震中匹配震后观测帧（如 CENC 烈度速报详情）。
 * 属于事件详情数据，失败或无匹配时返回 null，不影响实时告警链路。
 */
class StationRepository(
    private val sources: List<SeismicStationSource>,
) {
    suspend fun fetchEventObservations(query: StationReplayQuery): StationFrame? =
        withContext(Dispatchers.IO) {
            for (source in sources) {
                val frame = runCatching { source.fetchReplayFrame(query) }.getOrNull()
                if (frame != null && frame.observations.isNotEmpty()) return@withContext frame
            }
            null
        }
}
