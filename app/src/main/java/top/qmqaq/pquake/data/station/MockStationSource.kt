package top.qmqaq.pquake.data.station

class MockStationSource(
    override val name: String = "China-Station-Mock",
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : SeismicStationSource {
    override suspend fun fetchFrame(): StationFrame {
        val observedAt = nowMillis()
        val stations = listOf(
            SeismicStation("mock-chengdu", name, 30.5728, 104.0668, "成都"),
            SeismicStation("mock-taipei", name, 25.0330, 121.5654, "台北"),
            SeismicStation("mock-hongkong", name, 22.3193, 114.1694, "香港"),
        )
        val intensities = listOf(0.6, 1.2, 2.4)
        return StationFrame(
            source = name,
            observedAtMillis = observedAt,
            observations = stations.zip(intensities).map { (station, intensity) ->
                StationObservation(
                    station = station,
                    observedAtMillis = observedAt,
                    rawValue = intensity.toString(),
                    intensity = intensity,
                    isActive = intensity >= 2.0,
                )
            },
        )
    }
}
