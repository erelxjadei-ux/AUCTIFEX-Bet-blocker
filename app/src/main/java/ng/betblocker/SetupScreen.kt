package ng.betblocker

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay

@Composable
private fun StepTitle(n: Int, title: String, done: Boolean) {
    Text(
        (if (done) "✔ " else "") + "Step $n: $title",
        color = if (done) MaterialTheme.colorScheme.primary else Color.White,
        style = MaterialTheme.typography.titleMedium
    )
}

@Composable
fun SetupScreen(padding: PaddingValues, onDone: () -> Unit) {
    val context = LocalContext.current
    val soft = Color(0xFFB4B4BA)
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    val notifOn = remember(tick) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val blockingOn = remember(tick) { isBlockerRunning(context) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Set up in 6 short steps",
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                "Each step turns on one protection. You can come back to this guide any time from the ☰ menu.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    StepTitle(1, "Notifications", notifOn)
                    Text(
                        "Lets the app warn you if protection stops, and tell you when a new betting app is found.",
                        color = soft,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!notifOn) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) { Text("Open notification settings", color = Color.White) }
                    }
                }
            }
        }
        item {
            StepTitle(2, "Blocking apps", blockingOn)
            Text(
                "Turn on the AUCTIFEX Bet Blocker accessibility service. If the switch is greyed out, open Settings, Apps, AUCTIFEX Bet Blocker, tap the three dots at the top, and choose Allow restricted settings. Then try again.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            AccessibilityCard()
        }
        item {
            StepTitle(3, "Uninstall protection", AdminHelper.isActive(context))
            Text(
                "This switches on when you press Protect me now or make your first lock. It stops the app being removed while a lock is active.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            AdminCard()
        }
        item {
            StepTitle(4, "Website filter", SiteFilterService.isRunning)
            Text(
                "Needed to block betting websites. It uses a private on-phone connection and sends nothing to us. Turn it on, then tap Open VPN settings (Always-on) below, tap the gear next to AUCTIFEX Bet Blocker and switch on Always-on VPN and Block connections without VPN. Do this BEFORE step 6.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            SiteFilterCard()
        }
        item {
            StepTitle(5, "Keep it running", false)
            Text(
                "Tecno, Infinix and itel phones close background apps to save battery. Open the app's settings below, then: Battery, choose No restrictions (or Unrestricted). In Phone Master or Settings, Auto-start, allow AUCTIFEX Bet Blocker. In the recent apps screen, pull the app card down or tap its lock icon so it is not cleared.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(android.net.Uri.parse("package:" + context.packageName))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                }
            }) { Text("Open app settings") }
        }
        item {
            StepTitle(6, "Protect me now", LockStore.masterActive(context))
            Text(
                "Scans this phone and locks every betting app and website for at least 30 days. New betting apps are locked as they appear.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            ProtectCard()
        }
        item {
            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) { Text("Done. Take me to the app", color = Color.Black) }
        }
    }
}