package ng.betblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NeonBlue = Color(0xFF00B7FF)
private val NeonPurple = Color(0xFFB026FF)
private val Dark = Color(0xFF0A0A12)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BetBlockerApp() }
    }
}

private enum class Tab(val label: String, val icon: String) {
    Home("Home", "🏠"), Sites("Sites", "🌐"), Apps("Apps", "📱")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BetBlockerApp() {
    val colors = darkColorScheme(
        primary = NeonBlue,
        secondary = NeonPurple,
        background = Color.Black,
        surface = Dark,
        onBackground = Color.White,
        onSurface = Color.White
    )
    MaterialTheme(colorScheme = colors) {
        var tab by remember { mutableStateOf(Tab.Home) }
        var menuOpen by remember { mutableStateOf(false) }
        var page by remember { mutableStateOf<String?>(null) }

        Scaffold(
            containerColor = Color.Black,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            page ?: "BetBlockerNG",
                            color = NeonBlue,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black),
                    navigationIcon = {
                        if (page != null) {
                            TextButton(onClick = { page = null }) { Text("←", fontSize = 22.sp, color = NeonPurple) }
                        }
                    },
                    actions = {
                        Box {
                            TextButton(onClick = { menuOpen = true }) {
                                Text("☰", fontSize = 24.sp, color = NeonPurple)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(text = { Text("Progress") },
                                    onClick = { menuOpen = false; page = "Progress" })
                                DropdownMenuItem(text = { Text("Help") },
                                    onClick = { menuOpen = false; page = "Help" })
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (page == null) {
                    NavigationBar(containerColor = Dark) {
                        Tab.values().forEach { t ->
                            NavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                icon = { Text(t.icon, fontSize = 20.sp) },
                                label = { Text(t.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedTextColor = NeonBlue,
                                    unselectedTextColor = Color.Gray,
                                    indicatorColor = NeonPurple.copy(alpha = 0.35f)
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(
                Modifier.fillMaxSize().padding(padding).background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = page ?: tab.label,
                    color = NeonPurple,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
