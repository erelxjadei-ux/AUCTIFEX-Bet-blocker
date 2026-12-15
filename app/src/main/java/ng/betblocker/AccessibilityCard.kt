package ng.betblocker

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private fun isServiceOn(context: Context): Boolean {
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val mine = ComponentName(context, BlockerService::class.java)
    return enabled.split(":").any { ComponentName.unflattenFromString(it) == mine }
}

@Composable
fun AccessibilityCard() {
    val context = LocalContext.current
    var on by remember { mutableStateOf(isServiceOn(context)) }
    var running by remember { mutableStateOf(BlockerService.connected) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            on = isServiceOn(context)
            running = BlockerService.connected
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                if (on && running) "Blocking is ON" else if (on) "Switched on but NOT running" else "Blocking is OFF",
                style = MaterialTheme.typography.titleMedium,
                color = if (on && running) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (on && running) "Locked apps will be closed when opened."
                else if (on) "Android has not started it. Turn the switch off and on again in Accessibility settings."
                else "Turn on the AUCTIFEX Bet Blocker accessibility service so locks can work.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB4B4BA)
            )
            if (!on || !running) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) { Text("Turn on", color = Color.White) }
            }
        }
    }
}