package ng.betblocker

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val Soft = Color(0xFFC9B8E8)

@Composable
private fun Section(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(body, color = Color.White, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun CallRow(name: String, detail: String, number: String) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(name, color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text(detail, color = Soft, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        OutlinedButton(onClick = {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: Exception) {
            }
        }) { Text("Call $number") }
    }
}

@Composable
fun HelpScreen(padding: PaddingValues) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Help",
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.headlineSmall
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "If you are struggling right now",
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "You don't have to do this alone. These services were checked on 10 Dec 2026. Numbers can change, so if one doesn't connect, try the next.",
                        color = Soft,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    CallRow(
                        "Gamble Alert",
                        "Gambling support line (gamblealert.org)",
                        "+2349162957989"
                    )
                    CallRow(
                        "ARGN gambling helpline",
                        "National gambling-harm helpline, listed as toll-free",
                        "08000043 84357".filter { it.isDigit() }
                    )
                    CallRow(
                        "SURPIN",
                        "24-hour support for depression, anxiety and thoughts of self-harm",
                        "08000787746"
                    )
                    CallRow(
                        "MANI (Mentally Aware Nigeria Initiative)",
                        "Free, confidential emotional support",
                        "08091116264"
                    )
                    Text(
                        "If you or someone near you is in immediate danger, call your local emergency number.",
                        color = Soft,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        item {
            Section(
                "Stopping betting companies too",
                "This app blocks apps and websites on this phone. It does not close your accounts. Contact each betting company's customer support and ask to self-exclude, and tell a trusted person. Also consider asking your bank to block betting payments."
            )
        }
        item {
            Section(
                "How locks work",
                "Pick a brand in the Apps or Blocked sites tab and lock it for at least 30 days. A lock can be extended but never shortened. Locking a brand's apps and its websites are separate, with a shortcut to do both."
            )
        }
        item {
            Section(
                "Emergency exit",
                "If you really must unlock, open the lock and tap Emergency exit. Write a reason (at least 20 characters). The lock stays fully active for 36 hours, then one more hour before it lifts. You can cancel any time before that. If you cancel, you must wait 24 hours before asking again."
            )
        }
        item {
            Section(
                "Strict mode",
                "In Settings you can switch on Strict mode for at least 30 days. While it's on, the emergency exit is disabled. It cannot be switched off early, only extended. Only use it if you are sure."
            )
        }
        item {
            Section(
                "Trusted person",
                "In Settings you can save someone you trust. When you ask for an emergency exit, a text to them is ready to send. Your reason is never included. You still have to press send."
            )
        }
        item {
            Section(
                "Big betting-site list",
                "The app also covers over 400,000 more betting websites with one extra lock called Other betting sites. It comes with the app, cannot be turned off, and updates daily on Wi-Fi or mobile data."
            )
        }
        item {
            Section(
                "Reporting",
                "Use Report an app in the ☰ menu to tell us about a betting app or site that isn't blocked. If something was blocked by mistake, use Report wrong block on the locked screen."
            )
        }
        item {
            Section(
                "Privacy",
                "No account needed. Your locks, reasons and settings stay on this phone. The app sends only an anonymous install count, announcements it receives, and reports you choose to send."
            )
        }
        item {
            Section(
                "Credits",
                "The big betting-site list comes from HaGeZi's DNS blocklists (github.com/hagezi/dns-blocklists), licensed GPL-3.0."
            )
        }
    }
}