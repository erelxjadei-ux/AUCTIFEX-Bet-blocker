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

private val Soft = Color(0xFFB4B4BA)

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
                "Protect me now locks every betting app and website for at least 30 days, and any new betting app or site the app finds later is locked too. You can also lock one brand at a time, or use Lock all apps and Lock all websites. A lock can be extended but can never be shortened or lifted early, so only start one when you are ready."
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
                "Use Report an app in the ☰ menu to tell us about a betting app or site that isn't blocked. When 3 different phones report the same app or site, it is added to everyone's list automatically. You can also add your own under Settings, My own blocks."
            )
        }
        item {
            Section(
                "If you are struggling",
                "You do not have to do this alone. Gamble Alert: +234 916 295 7989. SURPIN: 0800 078 7746. MANI: 0809 111 6264. Numbers can change, so check them online too. This app blocks apps and websites on this phone only. Ask each betting company to self-exclude you, and tell someone you trust."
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