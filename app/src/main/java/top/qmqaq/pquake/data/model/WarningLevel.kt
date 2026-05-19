package top.qmqaq.pquake.data.model

enum class WarningLevel(val displayName: String) {
    INFO("信息"),
    WATCH("注意"),
    WARNING("预警"),
    SEVERE("强预警");

    companion object {
        fun fromMagnitude(magnitude: Double): WarningLevel = when {
            magnitude >= 6.0 -> SEVERE
            magnitude >= 5.0 -> WARNING
            magnitude >= 3.0 -> WATCH
            else -> INFO
        }
    }
}