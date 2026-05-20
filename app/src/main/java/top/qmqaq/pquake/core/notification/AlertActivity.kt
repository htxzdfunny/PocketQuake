package top.qmqaq.pquake.core.notification

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.qmqaq.pquake.ui.theme.PocketQuakeTheme

class AlertActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLockedCompat()
        setTurnScreenOnCompat()

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "强预警"
        val text = intent.getStringExtra(EXTRA_TEXT) ?: "收到地震预警，请立即关注周边安全。"

        setContent {
            PocketQuakeTheme {
                SevereAlertScreen(
                    title = title,
                    text = text,
                    onDismiss = { finish() },
                )
            }
        }
    }

    private fun setShowWhenLockedCompat() {
        setShowWhenLocked(true)
    }

    private fun setTurnScreenOnCompat() {
        setTurnScreenOn(true)
    }

    companion object {
        const val EXTRA_TITLE = "top.qmqaq.pquake.extra.ALERT_TITLE"
        const val EXTRA_TEXT = "top.qmqaq.pquake.extra.ALERT_TEXT"
        const val EXTRA_CANONICAL_ID = "top.qmqaq.pquake.extra.CANONICAL_ID"
    }
}

@Composable
private fun SevereAlertScreen(
    title: String,
    text: String,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFB3261E)),
        color = Color(0xFFB3261E),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = text,
                color = Color.White,
                fontSize = 18.sp,
                lineHeight = 26.sp,
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss,
            ) {
                Text(
                    text = "我已知晓",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
