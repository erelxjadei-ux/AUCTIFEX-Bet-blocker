package ng.betblocker

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val DAY_MS = 24L * 60 * 60 * 1000

// Asks the person to confirm a lock that cannot be undone. Returns the chosen time in ms.
@Composable
fun ConfirmLockDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var days by remember { mutableStateOf(30) }
    var sure by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(message)
                Spacer(Modifier.height(12.dp))
                Text("How long?")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90, 180).forEach { d ->
                        if (d == days) Button(onClick = { days = d }) { Text("${d}d") }
                        else OutlinedButton(onClick = { days = d }) { Text("${d}d") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = sure, onCheckedChange = { sure = it })
                    Text("I understand it cannot be undone or shortened.")
                }
            }
        },
        confirmButton = {
            TextButton(enabled = sure, onClick = { onConfirm(days * DAY_MS) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// Lock All (apps) or Lock All (websites).
@Composable
fun LockAllButton(siteMode: Boolean, onDone: () -> Unit) {
    val context = LocalContext.current
    var show by remember { mutableStateOf(false) }
    Button(
        onClick = { show = true },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) { Text(if (siteMode) "Lock all websites" else "Lock all apps", color = Color.Black) }
    if (show) {
        ConfirmLockDialog(
            title = if (siteMode) "Lock all websites" else "Lock all apps",
            message = if (siteMode)
                "Locks the websites of every brand in the list, including the big list of over 400,000 sites."
            else
                "Locks every betting app brand in the list, whether or not it is installed yet.",
            confirmLabel = "Lock all",
            onDismiss = { show = false },
            onConfirm = { ms ->
                if (siteMode) LockStore.lockAllSites(context, ms) else LockStore.lockAllApps(context, ms)
                show = false
                onDone()
            }
        )
    }
}

// "Protect me now": finds betting apps on the phone, then locks every app and website.
@Composable
fun ProtectCard() {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    var show by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    val active = remember(tick) { LockStore.masterActive(context) }
    val left = remember(tick) { LockStore.masterRemainingMs(context) }
    val found = remember(tick, show) { AppScanner.foundCount(context) }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { r ->
        if (r.resultCode == Activity.RESULT_OK) SiteFilterService.start(context)
    }
    fun startFilter() {
        try {
            val i = VpnService.prepare(context)
            if (i != null) vpnLauncher.launch(i) else SiteFilterService.start(context)
        } catch (e: Exception) {
        }
    }
    val adminLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { startFilter() }
    fun finishSetup() {
        if (!AdminHelper.isActive(context)) {
            try {
                adminLauncher.launch(AdminHelper.requestIntent(context))
            } catch (e: Exception) {
                startFilter()
            }
        } else {
            startFilter()
        }
    }

    LaunchedEffect(show) {
        if (show) withContext(Dispatchers.Default) { AppScanner.scan(context) }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                if (active) "Protection is ON" else "Protect me now",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (active)
                    "Every betting app and website is locked for ${timeLeft(left)}. Anything new the app finds is locked too."
                else
                    "One button: the app scans this phone and locks every betting app and website. It cannot be undone, so only press it when you are ready.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB4B4BA)
            )
            if (message.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (!isBlockerOn(context)) {
                        message = "First turn on Blocking apps (the Accessibility page in the Setup guide), then press this again."
                    } else {
                        message = ""
                        show = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text(if (active) "Add more time" else "Protect me now", color = Color.Black) }
        }
    }

    if (show) {
        ConfirmLockDialog(
            title = if (active) "Add more time" else "Protect me now",
            message = (if (found > 0) "Found $found betting app" + (if (found == 1) "" else "s") + " on this phone. " else "") +
                "This locks ${Blocklist.brands.size} brands (apps and websites) plus the big list of over 400,000 sites. " +
                "Apps found later are locked too." +
                (if (!VpnGuard.alwaysOn(context))
                    "\n\nTip: switch on Always-on VPN first (Blocked sites tab), so the website filter can't be switched off or replaced. It is easier before locking."
                else ""),
            confirmLabel = if (active) "Add time" else "Lock everything",
            onDismiss = { show = false },
            onConfirm = { ms ->
                val ok = LockStore.protectEverything(context, ms)
                show = false
                message = if (ok) "Done. Everything is locked." else "That is too short."
                if (ok) finishSetup()
            }
        )
    }
}
