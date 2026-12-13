package ng.betblocker

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun BlocklistCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val soft = Color(0xFFC9B8E8)
    var message by remember { mutableStateOf("") }
    var tick by remember { mutableStateOf(0) }
    val version = remember(tick) { RemoteList.version(context) }
    val count = remember(tick) { Blocklist.brands.size }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Blocklist",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (version > 0) "Online list version $version, $count brands"
                else "Using the list built into the app, $count brands",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "The app checks for new brands and websites every few hours.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                message = "Checking..."
                scope.launch {
                    val r = RemoteList.refresh(context, true)
                    message = when {
                        r == "updated" -> "Updated."
                        r == "failed" -> "Could not reach the list. Check your internet."
                        r == "empty" -> "The online list is empty."
                        r.startsWith("http") -> "The online list was not found. Check that GitHub Pages is switched on."
                        else -> "Already up to date."
                    }
                    tick++
                }
            }) { Text("Check for updates") }
            if (message.isNotEmpty()) {
                Text(
                    message,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    padding: PaddingValues,
    useDeviceFont: Boolean,
    onFontChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val soft = Color(0xFFC9B8E8)
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            tick++
        }
    }
    val notifOn = remember(tick) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val blockingOn = remember(tick) { isBlockerOn(context) }
    val adminOn = remember(tick) { AdminHelper.isActive(context) }
    val filterOn = remember(tick) { SiteFilterService.isRunning }
    val devPrefs = remember { context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE) }
    var devTaps by remember { mutableStateOf(0) }
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Use my device font",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Off keeps the AUCTIFEX style fonts",
                            color = soft,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(
                        checked = useDeviceFont,
                        onCheckedChange = onFontChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.secondary,
                            checkedTrackColor =
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                        )
                    )
                }
            }
        }
        item { BlocklistCard() }\n        item { DiscoveredDomainsCard() }
        item { BigListCard() }
        item { StrictCard() }
        item { TrustedCard() }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Status",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    StatusRow("Notifications", notifOn)
                    StatusRow("Blocking apps", blockingOn)
                    StatusRow("Uninstall protection", adminOn)
                    StatusRow("Website filter", filterOn)
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "About",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Version $version",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.clickable {
                            devTaps++
                            if (devTaps >= 7) {
                                devTaps = 0
                                val now = !devPrefs.getBoolean("dev_mode", false)
                                devPrefs.edit().putBoolean("dev_mode", now).apply()
                                Toast.makeText(
                                    context,
                                    if (now) "Developer tools on" else "Developer tools off",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "No account needed. Your locks, reasons and settings stay on this phone. The app sends only an anonymous install count, announcements it receives, and any report you choose to send. The website filter passes ordinary name lookups on to Google DNS (8.8.8.8), as your phone normally does.",
                        color = soft,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}