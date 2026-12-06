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
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProgressScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val history = remember { LockStore.history(context) }
    val format = remember { SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()) }
    val soft = Color(0xFFC9B8E8)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Your emergency exit requests are saved here, privately on this phone.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (history.isEmpty()) {
            item {
                Text(
                    "No requests yet.",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        items(history) { h ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(h.second, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(format.format(Date(h.first)), fontSize = 12.sp, color = soft)
                    Spacer(Modifier.height(6.dp))
                    Text(h.third, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                }
            }
        }
    }
}