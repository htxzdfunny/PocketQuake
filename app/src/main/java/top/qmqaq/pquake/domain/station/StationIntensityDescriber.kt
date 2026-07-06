package top.qmqaq.pquake.domain.station

/**
 * 按来源规则把测站原始强度值换算为用户可读的震度/烈度描述。
 *
 * - CENC 烈度速报（FAN-CENC-IR）：原始值即中国地震烈度表（CSIS）仪器烈度。
 * - 其它来源：仅展示数值。
 */
object StationIntensityDescriber {
    fun describe(source: String, intensity: Double): String = when {
        source.startsWith("FAN-CENC-IR") -> "烈度 ${formatValue(intensity)}（${csisText(intensity)}）"
        else -> "强度 ${formatValue(intensity)}"
    }

    fun scaleName(source: String): String = when {
        source.startsWith("FAN-CENC-IR") -> "仪器烈度（CSIS）"
        else -> "原始强度"
    }

    private fun formatValue(value: Double): String = "%.1f".format(value)

    private fun csisText(intensity: Double): String = when {
        intensity >= 9.0 -> "毁灭性震动"
        intensity >= 7.0 -> "强烈震动"
        intensity >= 5.0 -> "明显震动"
        intensity >= 3.0 -> "轻微震动"
        intensity >= 1.0 -> "微弱"
        else -> "无感"
    }
}
