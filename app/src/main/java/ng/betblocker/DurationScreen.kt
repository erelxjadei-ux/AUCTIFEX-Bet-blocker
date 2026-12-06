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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DurationScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val soft = Color(0xFFC9B8E8)
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30000)
            tick++
        }
    }
    val rows = remember(tick) {
        LockStore.allIds()
            .map { it to LockStore.remainingMs(context, it) }
            .filter { it.second > 0 }
            .sortedBy { it.second }
    }
    val dateFormat = remember { SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Every active lock, soonest to end first.",
                color = soft,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (rows.isEmpty()) {
            item {
                Text(
                    "No active locks.",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        items(rows, key = { it.first }) { row ->
            val id = row.first
            val remaining = row.second
            val state = LockStore.exitState(context, id)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        LockStore.display(id),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        "Locked, ${timeLeft(remaining)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        "Ends: " + dateFormat.format(Date(System.currentTimeMillis() + remaining)),
                        fontSize = 12.sp,
                        color = soft
                    )
                    when (state) {
                        ExitState.WAITING -> Text(
                            "Exit requested. Approval in ${fmt(LockStore.approvalRemainingMs(context, id))}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        ExitState.APPROVED -> Text(
                            "Exit approved. The lock lifts in ${fmt(LockStore.releaseRemainingMs(context, id))}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        ExitState.NONE -> {}
                    }
                }
            }
        }
    }
}