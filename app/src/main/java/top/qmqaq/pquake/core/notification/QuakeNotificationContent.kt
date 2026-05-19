package top.qmqaq.pquake.core.notification

import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.WarningLevel

data class QuakeNotificationContent(
    val title: String,
    val text: String,
    val warningLevel: WarningLevel,
) {
    companion object {
        fun from(event: QuakeEvent): QuakeNotificationContent {
            val sourceText = if (event.sourceReports.size >= 2) {
                "多来源确认（${event.sourceReports.size}个来源），"
            } else {
                "数据源：${event.source}，"
            }
            return QuakeNotificationContent(
                title = "${event.warningLevel.displayName} · ${event.magnitude.label}",
                text = "${event.epicenter.placeName}，震源深度 ${event.depthKm} km。${sourceText}仅供学习和辅助参考，一切以官方发布为准。",
                warningLevel = event.warningLevel,
            )
        }
    }
}