package ng.betblocker

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val DAY_MS = 24L * 60 * 60 * 1000
private val Soft = Color(0xFFC9B8E8)

@Composable
fun AppsScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val pm = context.packageManager
    var tick by remember { mutableStateOf(0) }
    var confirm by remember { mutableStateOf<Brand?>(null) }

    fun isInstalled(pkg: String): Boolean =
        try {
            pm.getPackageInfo(pkg, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Lock a brand's apps for 30 days. A lock can be extended, never shortened.",
                color = Soft,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        item { AccessibilityCard() }
        items(Blocklist.brands) { brand ->
            val remaining = remember(tick) { LockStore.remainingMs(context, brand.name) }
            val days = (remaining + DAY_MS - 1) / DAY_MS
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                brand.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                if (remaining > 0) "Locked, ${days}d left" else "Not locked",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (remaining > 0)
                                    MaterialTheme.colorScheme.secondary else Soft
                            )
                        }
                        Button(
                            onClick = { confirm = brand },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Text(
                                if (remaining > 0) "Extend +30d" else "Lock 30 days",
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    brand.packages.forEach { pkg ->
                        val installed = remember(tick) { isInstalled(pkg) }
                        Text(
                            pkg + if (installed) "  (installed)" else "  (not installed)",
                            fontSize = 12.sp,
                            color = Soft
                        )
                    }
                }
            }
        }
    }

    confirm?.let { brand ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Lock ${brand.name}?") },
            text = {
                Text(
                    "This locks all ${brand.name} apps for 30 days. " +
                        "You can extend the lock, but you can't shorten or remove it."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    LockStore.lock(context, brand.name, 30)
                    tick++
                    confirm = null
                }) { Text("Lock") }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text("Cancel") }
            }
        )
    }
}