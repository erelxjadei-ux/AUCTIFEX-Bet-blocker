package ng.betblocker

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun AdminCard() {
    val context = LocalContext.current
    var active by remember { mutableStateOf(AdminHelper.isActive(context)) }
    var locked by remember { mutableStateOf(LockStore.anyLocked(context)) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        active = AdminHelper.isActive(context)
        if (!active) {
            Toast.makeText(
                context,
                "Not switched on. Use the second button and look for Device admin apps.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            AdminHelper.releaseIfIdle(context)
            active = AdminHelper.isActive(context)
            locked = LockStore.anyLocked(context)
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
                if (active) "Uninstall protection is ON" else "Uninstall protection is OFF",
                style = MaterialTheme.typography.titleMedium,
                color = if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                when {
                    active -> "The app can't be uninstalled while a lock is active."
                    locked -> "Your locks can be undone by uninstalling the app. Turn this on."
                    else -> "It switches on when you lock a brand."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFC9B8E8)
            )
            if (!active && locked) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        try {
                            launcher.launch(AdminHelper.requestIntent(context))
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                "Could not open the screen (" + e.javaClass.simpleName + ")",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) { Text("Turn on", color = Color.White) }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = {
                    try {
                        context.startActivity(AdminHelper.securitySettingsIntent())
                    } catch (e: Exception) {
                        Toast.makeText(context, "Open Settings and search for Device admin apps", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Open security settings") }
                Text(
                    "If Turn on does nothing, tap the second button, open Device admin apps, and switch on AUCTIFEX Bet Blocker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC9B8E8)
                )
            }
        }
    }
}