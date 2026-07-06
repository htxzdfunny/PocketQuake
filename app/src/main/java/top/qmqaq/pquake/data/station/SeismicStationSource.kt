package top.qmqaq.pquake.data.station

interface SeismicStationSource {
    val name: String
    suspend fun fetchFrame(): StationFrame
}

