package top.qmqaq.pquake.core.time

data class NtpSyncResult(
    val server: String,
    val offsetMillis: Long,
    val roundTripMillis: Long,
    val syncedAtMillis: Long,
)

data class NtpTimeStatus(
    val enabled: Boolean = true,
    val server: String = NtpDefaults.DEFAULT_SERVER,
    val synchronized: Boolean = false,
    val syncing: Boolean = false,
    val offsetMillis: Long = 0L,
    val roundTripMillis: Long? = null,
    val lastSyncAtMillis: Long? = null,
    val errorMessage: String? = null,
)

class NtpTimeSource(
    private val systemNowMillis: () -> Long = System::currentTimeMillis,
) {
    @Volatile
    private var offsetMillis: Long = 0L

    @Volatile
    var status: NtpTimeStatus = NtpTimeStatus()
        private set

    fun nowMillis(): Long {
        return if (status.enabled && status.synchronized) {
            systemNowMillis() + offsetMillis
        } else {
            systemNowMillis()
        }
    }

    fun markSyncing(server: String) {
        status = NtpTimeStatus(
            enabled = true,
            server = server.ifBlank { NtpDefaults.DEFAULT_SERVER },
            syncing = true,
        )
    }

    fun applySyncSuccess(result: NtpSyncResult) {
        offsetMillis = result.offsetMillis
        status = NtpTimeStatus(
            enabled = true,
            server = result.server.ifBlank { NtpDefaults.DEFAULT_SERVER },
            synchronized = true,
            offsetMillis = result.offsetMillis,
            roundTripMillis = result.roundTripMillis,
            lastSyncAtMillis = result.syncedAtMillis,
        )
    }

    fun applySyncFailure(server: String, message: String) {
        offsetMillis = 0L
        status = NtpTimeStatus(
            enabled = true,
            server = server.ifBlank { NtpDefaults.DEFAULT_SERVER },
            synchronized = false,
            errorMessage = message,
        )
    }

    fun disable(server: String) {
        offsetMillis = 0L
        status = NtpTimeStatus(
            enabled = false,
            server = server.ifBlank { NtpDefaults.DEFAULT_SERVER },
            synchronized = false,
        )
    }
}
