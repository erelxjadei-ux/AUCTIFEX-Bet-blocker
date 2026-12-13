package ng.betblocker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val soft = Color(0xFFC9B8E8)
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            tick++
        }
    }
    val active = remember(tick) {
        LockStore.allIds(context)
            .map { it to LockStore.remainingMs(context, it) }
            .filter { it.second > 0 }
            .sortedBy { it.second }
    }
    val blockingOn = remember(tick) { isBlockerOn(context) }
    val adminOn = remember(tick) { AdminHelper.isActive(context) }
    val filterOn = remember(tick) { SiteFilterService.isRunning }
    val siteLocked = remember(tick) { LockStore.anySiteLocked(context) }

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
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "${active.size}",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        if (active.size == 1) "lock active" else "locks active",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    if (active.isNotEmpty()) {
                        Text(
                            "Next to end: ${LockStore.display(active.first().first)}, ${timeLeft(active.first().second)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = soft
                        )
                    } else {
                        Text(
                            "Nothing is locked yet. Open the Apps or Blocked sites tab to lock a brand.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = soft
                        )
                    }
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
                        "Protection",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatusRow("Blocking apps", blockingOn)
                    StatusRow("Uninstall protection", adminOn)
                    StatusRow(
                        "Website filter",
                        filterOn,
                        if (siteLocked && !filterOn)
                            "Locked websites are not blocked yet. Open Blocked sites and turn it on."
                        else ""
                    )
                }
            }
        }
    }
}