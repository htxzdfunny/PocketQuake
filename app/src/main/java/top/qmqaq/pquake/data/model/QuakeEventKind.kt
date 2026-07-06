package top.qmqaq.pquake.data.model

enum class QuakeEventKind(val displayName: String) {
    EEW("实时预警"),
    REPORT("地震速报"),
    HISTORY("历史地震"),
}
