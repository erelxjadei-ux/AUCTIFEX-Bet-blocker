package ng.betblocker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun BigListCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val soft = Color(0xFFC9B8E8)
    var message by remember { mutableStateOf("") }
    var tick by remember { mutableStateOf(0) }
    val on = remember(tick) { BigList.enabled(context) }
    val count = remember(tick) { BigList.count(context) }
    val version = remember(tick) { BigList.version(context) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Big betting-site list",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Adds a lock called \"Other betting sites\" (Blocked sites tab) covering about 115,000 more betting websites. Downloads about 0.7 MB, on Wi-Fi only, and updates daily.",
                        color = soft,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(
                    checked = on,
                    onCheckedChange = { checked ->
                        if (!checked && LockStore.isLocked(
                                context, LockStore.siteId(BigList.NAME)
                            )
                        ) {
                            message = "It can't be turned off while \"Other betting sites\" is locked."
                        } else {
                            BigList.setEnabled(context, checked)
                            message = if (checked) "On. Press Download now while on Wi-Fi." else ""
                            tick++
                        }
                    }
                )
            }
            if (on) {
                Spacer(Modifier.height(6.dp))
                Text(
                    if (count > 0) "Downloaded: $count sites (version $version)"
                    else "Not downloaded yet",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    message = "Checking..."
                    scope.launch {
                        val r = BigList.refresh(context, true)
                        message = when {
                            r == "updated" -> "Downloaded."
                            r == "uptodate" -> "Already up to date."
                            r == "wifi" -> "Connect to Wi-Fi to download."
                            r == "failed" -> "Could not reach the list. Check your internet."
                            r == "empty" -> "The online list is empty. It may not be published yet."
                            r.startsWith("http") -> "The list was not found online yet."
                            else -> r
                        }
                        tick++
                    }
                }) { Text("Download now (Wi-Fi only)") }
            }
            if (message.isNotEmpty()) {
                Text(message, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun StrictCard() {
    val context = LocalContext.current
    val soft = Color(0xFFC9B8E8)
    var tick by remember { mutableStateOf(0) }
    var showDialog by remember { mutableStateOf(false) }
    val active = remember(tick) { LockStore.strictActive(context) }
    val left = remember(tick) { LockStore.strictRemainingMs(context) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Strict mode",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                if (active) "ON. Emergency exits are disabled. ${timeLeft(left)}."
                else "OFF. When on, the emergency exit is disabled for everything. The minimum is 30 days and it cannot be switched off early.",
                color = if (active) Color.White else soft,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { showDialog = true }) {
                Text(if (active) "Add more time" else "Turn on")
            }
        }
    }

    if (showDialog) {
        var days by remember { mutableStateOf(if (active) "7" else "30") }
        val d = days.toLongOrNull() ?: 0L
        val ms = d * LockStore.DAY
        val ok = ms >= (if (active) LockStore.HOUR else 30L * LockStore.DAY)
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (active) "Add strict time" else "Turn on strict mode") },
            text = {
                Column {
                    Text(
                        if (active) "Add at least 1 day. You can add more, never less."
                        else "For this time you will have no emergency exit at all, and you cannot switch strict mode off. Any waiting exit request is cancelled. The minimum is 30 days."
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = days,
                        onValueChange = { days = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    if (!ok) {
                        Text(
                            if (active) "Add at least 1 day." else "The minimum is 30 days.",
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = ok, onClick = {
                    LockStore.enableStrict(context, ms)
                    showDialog = false
                    tick++
                }) { Text(if (active) "Add" else "Turn on") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun TrustedCard() {
    val context = LocalContext.current
    val soft = Color(0xFFC9B8E8)
    var name by remember { mutableStateOf(TrustedPerson.name(context)) }
    var phone by remember { mutableStateOf(TrustedPerson.phone(context)) }
    var saved by remember { mutableStateOf(TrustedPerson.isSet(context)) }
    val frozen = saved && LockStore.anyLocked(context)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Trusted person",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "When you ask for an emergency exit, a text to this person is ready to send. Your reason is never included. You still have to press send.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text("Their name") },
                singleLine = true,
                enabled = !frozen,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(16) },
                label = { Text("Phone number") },
                singleLine = true,
                enabled = !frozen,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            if (frozen) {
                Text(
                    "This can't be changed while a lock is active.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = phone.length >= 7,
                        onClick = {
                            TrustedPerson.save(context, name, phone)
                            saved = true
                        }
                    ) { Text("Save") }
                    if (saved) {
                        OutlinedButton(onClick = {
                            TrustedPerson.clear(context)
                            name = ""
                            phone = ""
                            saved = false
                        }) { Text("Remove") }
                    }
                }
            }
        }
    }
}