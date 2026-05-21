package top.qmqaq.pquake

import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Test
import top.qmqaq.pquake.core.notification.FullScreenIntentPermission

class FullScreenIntentPermissionTest {
    @Test
    fun settingsIntentSpecTargetsCurrentPackageFullScreenPermissionPage() {
        val spec = FullScreenIntentPermission.settingsIntentSpec("top.qmqaq.pquake")

        assertEquals(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, spec.action)
        assertEquals("package:top.qmqaq.pquake", spec.dataUri)
    }

    @Test
    fun appDetailsIntentSpecTargetsCurrentPackageSettingsPage() {
        val spec = FullScreenIntentPermission.appDetailsIntentSpec("top.qmqaq.pquake")

        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, spec.action)
        assertEquals("package:top.qmqaq.pquake", spec.dataUri)
    }
}
