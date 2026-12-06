package ng.betblocker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun DebugScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var recent by remember { mutableStateOf(DebugLog.load(context)) }
    var copied by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            recent = DebugLog.load(context)
            delay(1000)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                "Open any app, then come back here. Its package name appears below. Tap a row to copy it. Blocking must be ON for this list to fill.",
                color = Color(0xFFC9B8E8),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (copied.isNotEmpty()) {
            item {
                Text(
                    "Copied: $copied",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        items(recent) { entry ->
            val pkg = entry.first
            val label = entry.second
            Card(
                modifier = Modifier.fillMaxWidth().clickable {
                    clipboard.setText(AnnotatedString(pkg))
                    copied = pkg
                },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        if (label.isEmpty()) pkg else label,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(pkg, fontSize = 12.sp, color = Color(0xFFC9B8E8))
                }
            }
        }
    }
}