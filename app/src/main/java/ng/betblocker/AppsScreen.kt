package ng.betblocker

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val HOUR_MS = 60L * 60 * 1000
private const val DAY_MS = 24L * HOUR_MS
private val Soft = Color(0xFFC9B8E8)

private fun timeLeft(ms: Long): String {
    val days = ms / DAY_MS
    val hours = (ms % DAY_MS) / HOUR_MS
    return if (days > 0) "${days}d ${hours}h left" else "${maxOf(1L, hours)}h left"
}

@Composable
private fun BrandLogo(name: String, iconPkg: String?) {
    val context = LocalContext.current
    val bitmap = remember(iconPkg) {
        iconPkg?.let {
            try {
                context.packageManager.getApplicationIcon(it)
                    .toBitmap(96, 96).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.first().uppercase(),
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 20.sp
            )
        }
    }
}

@Composable
private fun LockDialog(
    brand: Brand,
    extending: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var days by remember { mutableStateOf("30") }
    var hours by remember { mutableStateOf("0") }
    val d = days.toLongOrNull() ?: 0L
    val h = hours.toLongOrNull() ?: 0L
    val totalMs = d * DAY_MS + h * HOUR_MS
    val minMs = if (extending) HOUR_MS else 30 * DAY_MS
    val ok = totalMs >= minMs

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (extending) "Extend ${brand.name}" else "Lock ${brand.name}") },
        text = {
            Column {
                Text(
                    if (extending) "Choose how much time to add. You can add more, never less."
                    else "Choose how long to lock. The minimum is 30 days. It can't be removed early."
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = days,
                        onValueChange = { days = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { hours = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Hours") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    val picks = if (extending) listOf(1, 7, 30) else listOf(30, 60, 90)
                    picks.forEach { p ->
                        TextButton(onClick = { days = p.toString(); hours = "0" }) {
                            Text("${p}d")
                        }
                    }
                }
                if (!ok) {
                    Text(
                        if (extending) "Add at least 1 hour." else "The minimum is 30 days.",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = ok, onClick = { onConfirm(totalMs) }) {
                Text(if (extending) "Extend" else "Lock")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AppsScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val pm = context.packageManager
    var tick by remember { mutableStateOf(0) }
    var dialogBrand by remember { mutableStateOf<Brand?>(null) }
    var scan by remember { mutableStateOf<Map<String, List<String>>?>(null) }

    // Scan installed apps in the background so the screen never freezes.
    LaunchedEffect(Unit) {
        scan = withContext(Dispatchers.Default) {
            val apps = try {
                pm.getInstalledApplications(0)
                    .map { it.packageName to it.loadLabel(pm).toString() }
            } catch (e: Exception) {
                emptyList()
            }
            Blocklist.brands.associate { b ->
                b.name to apps.filter { b.matches(it.first, it.second) }.map { it.first }
            }
        }
    }

    val result = scan
    val brands = remember(result) {
        if (result == null) Blocklist.brands
        else Blocklist.brands.sortedByDescending { result[it.name].orEmpty().isNotEmpty() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Lock a brand's apps. A lock can be extended, never shortened.",
                color = Soft,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        item { AccessibilityCard() }
        items(brands) { brand ->
            val remaining = remember(tick) { LockStore.remainingMs(context, brand.name) }
            val found = result?.get(brand.name).orEmpty()
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandLogo(brand.name, found.firstOrNull())
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                brand.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                if (remaining > 0) "Locked, ${timeLeft(remaining)}"
                                else "Not locked",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (remaining > 0)
                                    MaterialTheme.colorScheme.secondary else Soft
                            )
                        }
                        Button(
                            onClick = { dialogBrand = brand },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Text(
                                if (remaining > 0) "Extend" else "Lock",
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            result == null -> "Scanning this phone..."
                            found.isNotEmpty() -> "Installed: " + found.take(2).joinToString(", ")
                            else -> "Not found on this phone"
                        },
                        fontSize = 12.sp,
                        color = Soft
                    )
                }
            }
        }
    }

    dialogBrand?.let { brand ->
        LockDialog(
            brand = brand,
            extending = LockStore.isLocked(context, brand.name),
            onDismiss = { dialogBrand = null },
            onConfirm = { ms ->
                LockStore.lockForMs(context, brand.name, ms)
                tick++
                dialogBrand = null
            }
        )
    }
}