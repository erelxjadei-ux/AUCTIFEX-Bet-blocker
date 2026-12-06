package ng.betblocker

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress

private fun privateDnsMode(c: Context): String =
    try {
        Settings.Global.getString(c.contentResolver, "private_dns_mode") ?: ""
    } catch (e: Exception) {
        ""
    }

@Composable
fun SiteFilterCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val soft = Color(0xFFC9B8E8)
    var running by remember { mutableStateOf(SiteFilterService.isRunning) }
    var siteLocked by remember { mutableStateOf(LockStore.anySiteLocked(context)) }
    var privateDns by remember { mutableStateOf(privateDnsMode(context)) }
    var testResult by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { r ->
        if (r.resultCode == Activity.RESULT_OK) SiteFilterService.start(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            running = SiteFilterService.isRunning
            siteLocked = LockStore.anySiteLocked(context)
            privateDns = privateDnsMode(context)
            delay(1000)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (running) "Website filter is ON" else "Website filter is OFF",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (running) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        running -> "Locked betting websites are blocked on this phone."
                        siteLocked -> "Your locked websites are NOT blocked yet. Turn this on."
                        else -> "It switches on when you lock a brand's websites."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = soft
                )
                Spacer(Modifier.height(8.dp))
                if (!running) {
                    Button(
                        onClick = {
                            try {
                                val i = VpnService.prepare(context)
                                if (i != null) launcher.launch(i)
                                else SiteFilterService.start(context)
                            } catch (e: Exception) {
                                testResult = "Could not start the filter."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) { Text("Turn on", color = Color.White) }
                } else if (!siteLocked) {
                    OutlinedButton(onClick = { SiteFilterService.stop(context) }) {
                        Text("Turn off")
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = {
                    val domain = LockStore.lockedSiteDomains(context).firstOrNull()
                    if (domain == null) {
                        testResult = "Lock a brand's websites first, then test."
                    } else {
                        testResult = "Testing $domain ..."
                        scope.launch {
                            val blocked = withContext(Dispatchers.IO) {
                                try {
                                    InetAddress.getByName(domain)
                                    false
                                } catch (e: Exception) {
                                    true
                                }
                            }
                            testResult =
                                if (blocked) "Working: $domain is blocked."
                                else "Not working: $domain still opens. Check the warnings below."
                        }
                    }
                }) { Text("Test the filter") }
                if (testResult.isNotEmpty()) {
                    Text(
                        testResult,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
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
                    "Two phone settings can let sites through",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "1. Chrome: open Chrome, tap the three dots, Settings, Privacy and security, Use secure DNS, and turn it off.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = soft
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (privateDns == "hostname")
                        "2. Private DNS is ON in your phone settings, and it lets sites through. Set it to Off or Automatic (search \"Private DNS\" in Settings)."
                    else
                        "2. Private DNS: fine, it is not set to a custom provider.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (privateDns == "hostname")
                        MaterialTheme.colorScheme.secondary else soft
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tip: to keep the filter after a restart, open VPN settings and switch on Always-on VPN for AUCTIFEX Bet Blocker. Do this while the filter is OFF, because the Settings guard keeps VPN settings closed once it is running.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = soft
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_VPN_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                    }
                }) { Text("Open VPN settings") }
            }
        }
    }
}