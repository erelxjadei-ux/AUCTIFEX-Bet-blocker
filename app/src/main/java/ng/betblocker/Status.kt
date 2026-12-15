package ng.betblocker

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

fun isBlockerOn(context: Context): Boolean {
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val mine = ComponentName(context, BlockerService::class.java)
    return enabled.split(":").any { ComponentName.unflattenFromString(it) == mine }
}

// True only when the switch is on in phone settings AND Android has connected the service.
fun isBlockerRunning(context: Context): Boolean = isBlockerOn(context) && BlockerService.connected

@Composable
fun StatusRow(label: String, on: Boolean, detail: String = "") {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                if (on) "ON" else "OFF",
                color = if (on) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleMedium
            )
        }
        if (detail.isNotEmpty()) {
            Text(
                detail,
                color = Color(0xFFB4B4BA),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}