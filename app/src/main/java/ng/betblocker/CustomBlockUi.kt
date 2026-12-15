package ng.betblocker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// Settings card: add your own apps and websites to block.
@Composable
fun CustomBlockCard() {
    val context = LocalContext.current
    val soft = Color(0xFFB4B4BA)
    var tick by remember { mutableStateOf(0) }
    var site by remember { mutableStateOf("") }
    var app by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val sites = remember(tick) { CustomBlockStore.sites(context) }
    val apps = remember(tick) { CustomBlockStore.apps(context) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "My own blocks",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "Add a website or app that is missing. When Protect me now is on, new entries are locked straight away and cannot be removed until the lock ends.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = site,
                onValueChange = { site = it },
                label = { Text("Website, for example example.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    message = CustomBlockStore.addSite(context, site) ?: "Website added."
                    if (message == "Website added.") site = ""
                    tick++
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) { Text("Add website", color = Color.White) }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = app,
                onValueChange = { app = it },
                label = { Text("App package, for example com.example.app") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    message = CustomBlockStore.addApp(context, app) ?: "App added."
                    if (message == "App added.") app = ""
                    tick++
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) { Text("Add app", color = Color.White) }
            if (message.isNotEmpty()) {
                Text(message, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
            (sites.map { "site" to it } + apps.map { "app" to it }).forEach { entry ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        entry.second,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        message = CustomBlockStore.remove(context, entry.first, entry.second) ?: "Removed."
                        tick++
                    }) { Text("Remove") }
                }
            }
        }
    }
}

// Websites your phone looked up recently, with a shortcut to block one.
@Composable
fun RecentSitesScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val soft = Color(0xFFB4B4BA)
    var tick by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf("") }
    val hosts = remember(tick) { DomainHistory.load(context) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                "Recent websites",
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                "Names your phone looked up while the website filter was running. Kept only on this phone. If you spot a betting site, tap Block.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
            if (message.isNotEmpty()) {
                Text(message, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
            OutlinedButton(onClick = {
                DomainHistory.clear(context)
                tick++
            }) { Text("Clear list") }
        }
        if (hosts.isEmpty()) {
            item {
                Text(
                    "Nothing yet. The list fills when the website filter is on.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        items(hosts, key = { it }) { h ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    h,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    message = CustomBlockStore.addSite(context, h)?.let { "$h: $it" } ?: "$h will be blocked."
                    tick++
                }) { Text("Block") }
            }
        }
    }
}
