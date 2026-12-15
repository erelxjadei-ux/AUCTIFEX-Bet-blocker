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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun Stat(value: String, label: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB4B4BA))
    }
}

@Composable
fun HomeScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val soft = Color(0xFFB4B4BA)
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            tick++
        }
    }
    val active = remember(tick) {
        LockStore.allIds()
            .map { it to LockStore.remainingMs(context, it) }
            .filter { it.second > 0 }
            .sortedBy { it.second }
    }
    val enabled = remember(tick) { isBlockerOn(context) }
    val blockingOn = remember(tick) { isBlockerRunning(context) }
    val adminOn = remember(tick) { AdminHelper.isActive(context) }
    val filterOn = remember(tick) { SiteFilterService.isRunning }
    val siteLocked = remember(tick) { LockStore.anySiteLocked(context) }
    val master = remember(tick) { LockStore.masterActive(context) }
    val appBrands = remember(tick) { LockStore.lockedAppBrands(context) }
    val siteBrands = remember(tick) { LockStore.lockedSiteBrands(context) }
    val foundApps = remember(tick) { AppScanner.foundCount(context) }
    val newApps = remember(tick) { AppScanner.newTotal(context) }
    val lastScan = remember(tick) { AppScanner.lastScan(context) }
    val bigCount = remember(tick) { BigList.count(context) }
    val listed = remember(tick) { Blocklist.brands.sumOf { it.domains.size } + bigCount }
    val allOk = blockingOn && adminOn && (filterOn || !siteLocked)
    val dateFormat = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ProtectCard() }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        when {
                            active.isEmpty() -> "Not protected yet"
                            allOk -> "Protected"
                            else -> "Locks are set, but protection is not fully running"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    if (active.isNotEmpty()) {
                        Text(
                            "${active.size} lock" + (if (active.size == 1) "" else "s") +
                                " active. Next to end: ${LockStore.display(active.first().first)}, ${timeLeft(active.first().second)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = soft
                        )
                    } else {
                        Text(
                            "Press Protect me now above, or lock single brands in the Apps and Blocked sites tabs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = soft
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Stat("$foundApps", "betting apps on this phone")
                        Stat("$appBrands", "app brands locked")
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Stat("$siteBrands", "website brands locked")
                        Stat("$listed", "websites listed")
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Stat("$newApps", "new apps found since install")
                        Stat(
                            if (lastScan == 0L) "-" else dateFormat.format(Date(lastScan)),
                            "last scan"
                        )
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Protection",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatusRow(
                        "Blocking apps",
                        blockingOn,
                        if (enabled && !blockingOn)
                            "Switched on, but Android is not running it. In phone Settings, Accessibility, turn AUCTIFEX Bet Blocker off and on again."
                        else ""
                    )
                    if (enabled && !blockingOn) {
                        OutlinedButton(onClick = {
                            try {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (e: Exception) {
                            }
                        }) { Text("Open accessibility settings") }
                    }
                    StatusRow("Uninstall protection", adminOn)
                    StatusRow(
                        "Website filter",
                        filterOn,
                        if (siteLocked && !filterOn)
                            "Locked websites are not blocked yet. Open Blocked sites and turn it on."
                        else ""
                    )
                    if (siteLocked) {
                        StatusRow(
                            "Always-on VPN",
                            VpnGuard.alwaysOn(context),
                            if (VpnGuard.alwaysOn(context)) "" else "Not detected. Switch it on in Blocked sites so the filter survives restarts."
                        )
                    }
                    if (master) {
                        Text(
                            "Master lock: ${timeLeft(LockStore.masterRemainingMs(context))}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = soft
                        )
                    }
                }
            }
        }
    }
}
