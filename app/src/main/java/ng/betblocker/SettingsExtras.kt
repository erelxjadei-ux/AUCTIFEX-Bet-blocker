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
    val soft = Color(0xFFB4B4BA)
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
                        "Big betting-site list (always on)",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Adds a lock called \"Other betting sites\" (Blocked sites tab) covering over 400,000 more betting websites. It comes with the app, is mandatory, and updates daily on any network (about 2.5 MB).",
                        color = soft,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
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
                            r == "failed" -> "Could not reach the list. Check your internet."
                            r == "empty" -> "The online list is empty. It may not be published yet."
                            r.startsWith("http") -> "The list was not found online yet."
                            else -> r
                        }
                        tick++
                    }
                }) { Text("Download now") }
            }
            if (message.isNotEmpty()) {
                Text(message, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
