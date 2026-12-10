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
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val HOUR_MS = 60L * 60 * 1000
private const val DAY_MS = 24L * HOUR_MS
private val Soft = Color(0xFFC9B8E8)

internal fun timeLeft(ms: Long): String {
    val days = ms / DAY_MS
    val hours = (ms % DAY_MS) / HOUR_MS
    return if (days > 0) "${days}d ${hours}h left" else "${maxOf(1L, hours)}h left"
}

internal fun fmt(ms: Long): String {
    val totalMin = maxOf(1L, ms / 60000)
    val h = totalMin / 60
    val m = totalMin % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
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
    otherLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Long, Boolean) -> Unit
) {
    var days by remember { mutableStateOf("30") }
    var hours by remember { mutableStateOf("0") }
    var both by remember { mutableStateOf(false) }
    val