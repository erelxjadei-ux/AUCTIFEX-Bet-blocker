package ng.betblocker

import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// Warns about "secure DNS" settings that can let websites slip past the filter.
@Composable
fun DnsNote() {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            tick++
        }
    }
    val mode = remember(tick) {
        try {
            Settings.Global.getString(context.contentResolver, "private_dns_mode")
        } catch (e: Exception) {
            null
        }
    }
    val strict = mode == "hostname"
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                if (strict) "Your phone's Private DNS is on" else "Close two loopholes",
                color = if (strict) MaterialTheme.colorScheme.secondary else Color.White,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            if (strict) {
                Text(
                    "Private DNS is set to a specific provider, so it can skip the website filter. Open Settings, search for Private DNS, and set it to Off or Automatic.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "1. Phone: Settings, search Private DNS, choose Off or Automatic.\n2. Chrome: Settings, Privacy and security, turn off Use secure DNS. Other browsers have a similar switch.",
                color = Color(0xFFC9B8E8),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}