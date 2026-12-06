@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalTextApi::class)

package ng.betblocker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val NeonBlue = Color(0xFF00B7FF)
private val NeonPink = Color(0xFFFF2BD6)
private val DeepPurple = Color(0xFF14002E)
private val PanelPurple = Color(0xFF220B45)
private val SoftText = Color(0xFFC9B8E8)

private val Audiowide = FontFamily(Font(R.font.audiowide))
private val Exo2 = FontFamily(
    Font(R.font.exo2, FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.exo2, FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.exo2, FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

private fun appTypography(useDeviceFont: Boolean): Typography {
    val title = if (useDeviceFont) FontFamily.Default else Audiowide
    val body = if (useDeviceFont) FontFamily.Default else Exo2
    val d = Typography()
    return d.copy(
        displayLarge = d.displayLarge.copy(fontFamily = title),
        displayMedium = d.displayMedium.copy(fontFamily = title),
        displaySmall = d.displaySmall.copy(fontFamily = title),
        headlineLarge = d.headlineLarge.copy(fontFamily = title),
        headlineMedium = d.headlineMedium.copy(fontFamily = title),
        headlineSmall = d.headlineSmall.copy(fontFamily = title),
        titleLarge = d.titleLarge.copy(fontFamily = title),
        titleMedium = d.titleMedium.copy(fontFamily = body),
        titleSmall = d.titleSmall.copy(fontFamily = body),
        bodyLarge = d.bodyLarge.copy(fontFamily = body),
        bodyMedium = d.bodyMedium.copy(fontFamily = body),
        bodySmall = d.bodySmall.copy(fontFamily = body),
        labelLarge = d.labelLarge.copy(fontFamily = body),
        labelMedium = d.labelMedium.copy(fontFamily = body),
        labelSmall = d.labelSmall.copy(fontFamily = body)
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AuctifexApp() }
    }
}

private enum class Tab(val label: String, val icon: String) {
    Home("Home", "🏠"),
    BlockedSites("Blocked sites", "🌐"),
    Apps("Apps", "📱")
}

private val menuItems = listOf("Progress", "Duration", "Help", "Debug", "Settings")

@Composable
private fun AuctifexApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var useDeviceFont by remember { mutableStateOf(prefs.getBoolean("device_font", false)) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val colors = darkColorScheme(
        primary = NeonBlue,
        secondary = NeonPink,
        background = DeepPurple,
        surface = PanelPurple,
        onBackground = Color.White,
        onSurface = Color.White
    )

    MaterialTheme(colorScheme = colors, typography = appTypography(useDeviceFont)) {
        var tab by remember { mutableStateOf(Tab.Home) }
        var menuOpen by remember { mutableStateOf(false) }
        var page by remember { mutableStateOf<String?>(null) }

        Scaffold(
            containerColor = DeepPurple,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            page ?: "AUCTIFEX Bet Blocker",
                            color = NeonBlue,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepPurple),
                    navigationIcon = {
                        if (page != null) {
                            TextButton(onClick = { page = null }) {
                                Text("Back", fontSize = 14.sp, color = NeonPink)
                            }
                        }
                    },
                    actions = {
                        Box {
                            TextButton(onClick = { menuOpen = true }) {
                                Text("☰", fontSize = 24.sp, color = NeonPink)
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                                containerColor = PanelPurple
                            ) {
                                menuItems.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(item, color = Color.White) },
                                        onClick = { menuOpen = false; page = item }
                                    )
                                }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (page == null) {
                    NavigationBar(containerColor = PanelPurple) {
                        Tab.values().forEach { t ->
                            NavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                icon = { Text(t.icon, fontSize = 20.sp) },
                                label = { Text(t.label, maxLines = 1, fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedTextColor = NeonBlue,
                                    unselectedTextColor = SoftText,
                                    indicatorColor = NeonPink.copy(alpha = 0.35f)
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            if (page == null && tab == Tab.Apps) {
                AppsScreen(padding)
            } else if (page == "Progress") {
                ProgressScreen(padding)
            } else if (page == "Debug") {
                DebugScreen(padding)
            } else if (page == "Settings") {
                SettingsPage(padding, useDeviceFont) { on ->
                    useDeviceFont = on
                    prefs.edit().putBoolean("device_font", on).apply()
                }
            } else {
                Box(
                    Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = page ?: tab.label,
                        color = NeonPink,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(
    padding: PaddingValues,
    useDeviceFont: Boolean,
    onChange: (Boolean) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Use my device font",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Off keeps the AUCTIFEX style fonts",
                    color = SoftText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Switch(
                checked = useDeviceFont,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = NeonPink,
                    checkedTrackColor = NeonPink.copy(alpha = 0.4f)
                )
            )
        }
    }
}
                                    