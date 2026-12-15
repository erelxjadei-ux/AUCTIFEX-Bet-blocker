package ng.betblocker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProgressScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val soft = Color(0xFFB4B4BA)
    val days = remember {
        (LockStore.allIds().maxOfOrNull { LockStore.lockedForMs(context, it) } ?: 0L) /
            LockStore.DAY
    }
    val activeCount = remember {
        LockStore.allIds().count { LockStore.isLocked(context, it) }
    }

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
                        "$days",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        "days protected (your longest current lock)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$activeCount active locks",
                        fontSize = 12.sp,
                        color = soft
                    )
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
                        "Milestones",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    listOf(7, 30, 60, 90).forEach { m ->
                        val reached = days >= m
                        Text(
                            (if (reached) "Reached: " else "Next: ") + "$m days",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (reached) MaterialTheme.colorScheme.primary else soft
                        )
                    }
                }
            }
        }
    }
}
