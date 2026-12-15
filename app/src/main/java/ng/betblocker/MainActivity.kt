@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalTextApi::class)

package ng.betblocker

import android.Manifest
import android.content.Context
import android.content.Intent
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
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

private val NeonBlue = Color(0xFFC9C9CF)
private val NeonPink = Color(0xFFF2F2F5)
private val DeepPurple = Color(0xFF000000)
private val PanelPurple = Color(0xFF151517)
private val SoftText = Color(0xFFB4B4BA)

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

private fun menuFor(dev: Boolean): List<String> = buildList {
    add("Progress")
    add("Duration")
    add("Recent websites")
    add("Setup guide")
    add("Help")
    add("Report an app")
    if (dev) add("Debug")
    add("Settings")
}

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

    // Keeps the website filter running while any website is locked.
    LaunchedEffect(Unit) {
        while (true) {
            SiteFilterService.ensureRunning(context)
            LockStore.applyMaster(context)
            delay(5000)
        }
    }

    // Every 30 minutes: blocklist, big list (daily, any network) and announcements.
    LaunchedEffect(Unit) {
        while (true) {
            RemoteList.refresh(context)
            BigList.refresh(context)
            Cloud.start(context)
            delay(30 * 60 * 1000L)
        }
    }

    val colors = darkColorScheme(
        primary = Color(0xFFF2F2F5),
        secondary = Color(0xFF7A7A84),
        onPrimary = Color.Black,
        onSecondary = Color.White,
        background = DeepPurple,
        surface = PanelPurple,
        onBackground = Color.White,
        onSurface = Color.White
    )

    MaterialTheme(colorScheme = colors, typography = appTypography(useDeviceFont)) {
        var tab by remember { mutableStateOf(Tab.Home) }
        var menuOpen by remember { mutableStateOf(false) }
        var page by remember {
            mutableStateOf<String?>(
                if (prefs.getBoolean("setup_done", false)) null else "Setup guide"
            )
        }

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
                            TextButton(onClick = {
                                if (page == "Setup guide") {
                                    prefs.edit().putBoolean("setup_done", true).apply()
                                }
                                page = null
                            }) {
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
                                menuFor(prefs.getBoolean("dev_mode", false)).forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(item, color = Color.White) },
                                        onClick = {
                                            menuOpen = false
                                            if (item == "Report an app") {
                                                context.startActivity(
                                                    Intent(context, ReportActivity::class.java)
                                                )
                                            } else {
                                                page = item
                                            }
                                        }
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
            val p = page
            if (p == null) {
                when (tab) {
                    Tab.Home -> HomeScreen(padding)
                    Tab.BlockedSites -> SitesScreen(padding)
                    Tab.Apps -> AppsScreen(padding)
                }
            } else {
                when (p) {
                    "Progress" -> ProgressScreen(padding)
                    "Duration" -> DurationScreen(padding)
                    "Recent websites" -> RecentSitesScreen(padding)
                    "Debug" -> DebugScreen(padding)
                    "Help" -> HelpScreen(padding)
                    "Setup guide" -> SetupScreen(padding) {
                        prefs.edit().putBoolean("setup_done", true).apply()
                        page = null
                    }
                    "Settings" -> SettingsScreen(padding, useDeviceFont) { on ->
                        useDeviceFont = on
                        prefs.edit().putBoolean("device_font", on).apply()
                    }
                    else -> Box(
                        Modifier.fillMaxSize().padding(padding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = p,
                            color = NeonPink,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }
            }
        }
    }
}