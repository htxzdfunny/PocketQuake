package top.qmqaq.pquake.data.history

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.qmqaq.pquake.data.history.parser.WolfxCencHistoryParser
import java.util.concurrent.TimeUnit

/**
 * Wolfx 中国地震台网地震信息历史列表源（HTTP GET cenc_eqlist.json，最多 50 条）。
 */
class WolfxHttpHistorySource(
    private val url: String = WolfxCencHistoryParser.SOURCE_URL,
    private val client: OkHttpClient = defaultClient,
    private val parser: WolfxCencHistoryParser = WolfxCencHistoryParser(),
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : EarthquakeHistorySource {
    override val name: String = WolfxCencHistoryParser.SOURCE_NAME

    override suspend fun refresh(): HistorySourceResult = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                val body = response.body?.string().orEmpty()
                check(body.isNotBlank()) { "Empty Wolfx history response" }
                HistorySourceResult.Success(name, parser.parse(body), nowMillis())
            }
        }.getOrElse { error ->
            HistorySourceResult.Failure(name, error.message ?: "Wolfx history refresh failed")
        }
    }

    companion object {
        private val defaultClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }
}
