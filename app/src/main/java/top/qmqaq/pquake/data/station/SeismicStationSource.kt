package top.qmqaq.pquake.data.station

/**
 * 回放查询参数：按目标时间（可选按邻近震中）查询历史观测帧。
 */
data class StationReplayQuery(
    val targetTimeMillis: Long,
    val toleranceMillis: Long = DEFAULT_TOLERANCE_MILLIS,
    val nearLatitude: Double = Double.NaN,
    val nearLongitude: Double = Double.NaN,
) {
    val hasLocation: Boolean get() = !nearLatitude.isNaN() && !nearLongitude.isNaN()

    companion object {
        const val DEFAULT_TOLERANCE_MILLIS: Long = 30 * 60_000L
    }
}

/**
 * 测站观测数据来源抽象：仅提供“事件观测点回放”能力。
 * CENC 烈度速报等来源属于震后事件详情数据，不是持续实时测站网，
 * 因此不暴露实时帧接口，避免把震后快照误用作实时观测。
 */
interface SeismicStationSource {
    val name: String

    /** 按事件时间/震中匹配对应的观测帧；无匹配返回 null。 */
    suspend fun fetchReplayFrame(query: StationReplayQuery): StationFrame?
}
