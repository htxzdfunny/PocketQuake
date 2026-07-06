package top.qmqaq.pquake.domain

import top.qmqaq.pquake.data.model.QuakeEvent
import top.qmqaq.pquake.data.model.QuakeEventKind

data class WarningDecision(
    val shouldNotify: Boolean,
    val reason: String,
)

class WarningDecisionEngine(
    private val maxAlertAgeMillis: Long = 5 * 60 * 1000L,
    private val maxFutureClockSkewMillis: Long = 60 * 1000L,
) {
    fun evaluate(
        event: QuakeEvent,
        nowMillis: Long = System.currentTimeMillis(),
    ): WarningDecision {
        if (event.kind == QuakeEventKind.HISTORY) {
            return WarningDecision(
                shouldNotify = false,
                reason = "历史地震信息不进入实时预警通知链路",
            )
        }

        val ageMillis = nowMillis - event.occurredAtMillis

        if (ageMillis < -maxFutureClockSkewMillis) {
            return WarningDecision(
                shouldNotify = false,
                reason = "事件时间晚于当前时间 ${-ageMillis / 1000} 秒，疑似数据源或设备时钟异常",
            )
        }

        if (ageMillis > maxAlertAgeMillis) {
            return WarningDecision(
                shouldNotify = false,
                reason = "事件已超过实时告警窗口 ${ageMillis / 1000} 秒",
            )
        }

        return WarningDecision(
            shouldNotify = true,
            reason = "事件处于实时告警窗口内",
        )
    }
}
