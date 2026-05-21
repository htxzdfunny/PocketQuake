package top.qmqaq.pquake.core.notification

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

data class IntentSpec(
    val action: String,
    val dataUri: String,
)

object FullScreenIntentPermission {
    fun isRequired(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    fun canUse(context: Context): Boolean {
        if (!isRequired()) return true
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.canUseFullScreenIntent()
    }

    fun settingsIntentSpec(packageName: String): IntentSpec = IntentSpec(
        action = Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
        dataUri = packageUri(packageName),
    )

    fun appDetailsIntentSpec(packageName: String): IntentSpec = IntentSpec(
        action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        dataUri = packageUri(packageName),
    )

    fun settingsIntent(packageName: String): Intent = settingsIntentSpec(packageName).toIntent()

    fun appDetailsIntent(packageName: String): Intent = appDetailsIntentSpec(packageName).toIntent()

    private fun IntentSpec.toIntent(): Intent = Intent(action).apply {
        data = Uri.parse(dataUri)
    }

    private fun packageUri(packageName: String): String = "package:$packageName"
}
