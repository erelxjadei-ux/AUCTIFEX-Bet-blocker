package ng.betblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class ReportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val startKind = intent.getStringExtra("kind") ?: "missing"
        val startName = intent.getStringExtra("name") ?: ""
        val startDomain = intent.getStringExtra("domain") ?: ""
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ReportForm(startKind, startName, startDomain) { finish() }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ReportForm(k0: String, n0: String, d0: String, onClose: () -> Unit) {
        var kind by remember { mutableStateOf(k0) }
        var name by remember { mutableStateOf(n0) }
        var pkg by remember { mutableStateOf("") }
        var domain by remember { mutableStateOf(d0) }
        var note by remember { mutableStateOf("") }
        var status by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }

        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Report", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = kind == "missing", onClick = { kind = "missing" },
                    label = { Text("Betting app/site not blocked") })
                FilterChip(
                    selected = kind == "wrong_block", onClick = { kind = "wrong_block" },
                    label = { Text("Wrong block") })
            }
            OutlinedTextField(name, { name = it }, label = { Text("Name of the app or site") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(pkg, { pkg = it }, label = { Text("App package name (if you know it)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(domain, { domain = it }, label = { Text("Website address (e.g. example.com)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(note, { if (it.length <= 500) note = it }, label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(), minLines = 3)
            Text("Nothing is sent by the app. Tap Send report, then pick WhatsApp, email or any other app to send what you typed.",
                style = MaterialTheme.typography.bodySmall)
            if (status.isNotEmpty()) Text(status)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy,
                    onClick = {
                        if (name.isBlank() && pkg.isBlank() && domain.isBlank()) {
                            status = "Please fill in at least a name, package or website."
                        } else {
                            busy = true
                            status = "Opening your share list..."
                            val app = applicationContext
                            Thread {
                                val ok = Cloud.sendReport(app, kind, name.trim(), pkg.trim(), domain.trim(), note.trim())
                                runOnUiThread {
                                    busy = false
                                    if (ok) {
                                        status = "Thank you! Pick an app to send it."
                                        name = ""; pkg = ""; domain = ""; note = ""
                                    } else status = "Could not open the share list. Please try again."
                                }
                            }.start()
                        }
                    }
                ) { Text("Send report") }
                OutlinedButton(onClick = onClose) { Text("Back") }
            }
        }
    }
}