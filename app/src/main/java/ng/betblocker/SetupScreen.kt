package ng.betblocker

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay

private const val STEPS = 10
private val SOFT = Color(0xFFB4B4BA)
private val GOOD = Color(0xFF1F6B3A)
private val BAD = Color(0xFF7A2626)
private val WARN = Color(0xFF7A5A12)

@Composable
private fun StatusBox(kind: Int, title: String, text: String) {
    // kind: 0 = done (green), 1 = not done (red), 2 = waiting (amber)
    val bg = when (kind) {
        0 -> GOOD
        1 -> BAD
        else -> WARN
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                (if (kind == 0) "✔ " else if (kind == 1) "✖ " else "! ") + title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(text, color = Color(0xFFE6E6EA), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Dots(step: Int) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..STEPS) {
            val done = i < step
            val now = i == step
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        if (done) MaterialTheme.colorScheme.primary
                        else if (now) MaterialTheme.colorScheme.secondary
                        else Color(0xFF2A2A2E)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (done) "✔" else i.toString(),
                    color = if (done) Color.Black else Color.White,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun Body(text: String) {
    Text(text, color = SOFT, style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun SetupScreen(padding: PaddingValues, onDone: () -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("setup", android.content.Context.MODE_PRIVATE) }
    var step by remember { mutableStateOf(sp.getInt("step", 1).coerceIn(1, STEPS)) }
    var agreed by remember { mutableStateOf(sp.getBoolean("agreed", false)) }
    var discA by remember { mutableStateOf(sp.getBoolean("disc_a", false)) }
    var discV by remember { mutableStateOf(sp.getBoolean("disc_v", false)) }
    var includeInfo by remember { mutableStateOf(LockStore.includeOptional(context)) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    fun go(n: Int) {
        step = n.coerceIn(1, STEPS)
        sp.edit().putInt("step", step).apply()
    }

    val notifOn = remember(tick) { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val overlayOn = remember(tick) { Settings.canDrawOverlays(context) }
    val adminOn = remember(tick) { AdminHelper.isActive(context) }
    val blockingOn = remember(tick) { isBlockerRunning(context) }
    val filterOn = remember(tick) { SiteFilterService.isRunning }
    val protectOn = remember(tick) { LockStore.masterActive(context) }

    val adminLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    fun launchIntent(i: Intent) {
        try {
            context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
        }
    }

    // Whether this step is finished (Next is open). Steps that are not finished can still be skipped.
    val done = when (step) {
        2 -> agreed
        4 -> notifOn
        5 -> overlayOn
        6 -> adminOn
        7 -> blockingOn
        8 -> filterOn
        10 -> protectOn
        else -> true
    }
    val canSkip = step in setOf(4, 5, 6, 8, 9)

    Column(
        Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Dots(step)
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (step) {
                1 -> {
                    Text("Welcome", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("This guide takes about 5 minutes. Each page turns on one protection, and the next button opens when it is done.")
                    Body("The AUCTIFEX Bet Blocker blocks betting apps and websites on this phone. Once locked, a lock cannot be lifted early, so we set it up carefully.")
                    Body("Your place is saved. If you leave to change a setting, come back and you will be on the same page.")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1D))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Did Google Play Protect block the install?", color = Color.White, fontWeight = FontWeight.Bold)
                            Body("If you had to switch Play Protect off to install this app, switch it back on now:")
                            Body("1. Open the Play Store and tap your profile picture.\n2. Tap Play Protect, then the gear icon.\n3. Switch on Scan apps with Play Protect.")
                            OutlinedButton(onClick = {
                                val i = context.packageManager.getLaunchIntentForPackage("com.android.vending")
                                if (i != null) launchIntent(i)
                            }, modifier = Modifier.fillMaxWidth()) { Text("Open the Play Store") }
                        }
                    }
                }
                2 -> {
                    Text("Block betting apps and sites", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("When you press Protect me now (last page), you cannot open ${Blocklist.brands.size} betting brands and the big list of over ${(BigList.count(context).coerceAtLeast(400000) / 1000) * 1000} websites for at least 30 days.")
                    Body("It covers betting, casinos, lotteries, crypto and prediction gambling, and games with a gambling mechanic. New betting apps found on the phone are locked too.")
                    Body("A lock cannot be undone until the time is over.")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = agreed, onCheckedChange = {
                            agreed = it
                            sp.edit().putBoolean("agreed", it).apply()
                        })
                        Text("I understand and agree that I cannot remove the lock for at least 30 days.", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                3 -> {
                    Text("Live scores and tips (optional)", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("Some sites do not take bets but show odds, tipsters and predictions that pull people back in. You can include these in your lock.")
                    Body("Please note: this includes live-score sites like Flashscore and SofaScore, because they show betting odds and promote operators.")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeInfo, onCheckedChange = {
                            includeInfo = it
                            LockStore.setIncludeOptional(context, it)
                        })
                        Text("I want to include live-score, odds and tipster sites in my lock.", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                    Body("You can leave this off. Choose before you press Protect me now, because a lock cannot be changed after.")
                }
                4 -> {
                    Text("Notifications", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("Lets the app warn you if protection stops and tell you when a new betting app is found.")
                    if (notifOn) StatusBox(0, "Notifications on", "You will get warnings.")
                    else {
                        StatusBox(1, "Notifications off", "Turn them on to continue.")
                        Button(onClick = {
                            launchIntent(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            )
                        }, modifier = Modifier.fillMaxWidth()) { Text("Open notification settings") }
                    }
                }
                5 -> {
                    Text("Display over other apps", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("To cover a locked app the moment it opens, the AUCTIFEX Bet Blocker needs permission to show over other apps. Open the setting below and switch it on.")
                    if (overlayOn) StatusBox(0, "Display over apps allowed", "Locked apps can be covered straight away.")
                    else {
                        StatusBox(1, "Display over apps not allowed", "Allow it to continue.")
                        Button(onClick = {
                            launchIntent(
                                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                    .setData(Uri.parse("package:" + context.packageName))
                            )
                        }, modifier = Modifier.fillMaxWidth()) { Text("Open the setting") }
                    }
                }
                6 -> {
                    Text("Uninstall protection", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("This uses the Device administrator permission so the app cannot be uninstalled while a lock is active. You will not be able to uninstall the app or switch this off until your lock ends.")
                    Body("If you skip this, it is asked again when you press Protect me now.")
                    if (adminOn) StatusBox(0, "Uninstall protection on", "The app is protected from being uninstalled.")
                    else {
                        StatusBox(1, "Uninstall protection off", "Switch it on to continue.")
                        Button(onClick = {
                            try {
                                adminLauncher.launch(AdminHelper.requestIntent(context))
                            } catch (e: Exception) {
                                launchIntent(AdminHelper.securitySettingsIntent())
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Turn on") }
                        OutlinedButton(onClick = { launchIntent(AdminHelper.securitySettingsIntent()) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Open security settings")
                        }
                        Body("If Turn on does nothing, open security settings, find Device admin apps, and switch on AUCTIFEX Bet Blocker.")
                    }
                }
                7 -> {
                    Text("Accessibility permission", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("The app uses the Accessibility service to notice when a locked betting app or website is opened and close it. Screen content is checked on your phone only and is never stored or sent.")
                    Body("If the switch is greyed out: Settings, Apps, AUCTIFEX Bet Blocker, three dots at the top, Allow restricted settings. Then try again.")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1D))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Before you allow this", color = Color.White, fontWeight = FontWeight.Bold)
                            Body("AUCTIFEX Bet Blocker uses Android's Accessibility service to see which app or website address is open on your screen, so it can close locked betting apps and sites.")
                            Body("What it reads: the name of the app in front, and the web address in your browser's address bar. It does not read your messages, passwords, bank details or anything you type.")
                            Body("Nothing it reads is stored or sent anywhere. It is checked on your phone only and then discarded.")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = discA, onCheckedChange = {
                                    discA = it
                                    sp.edit().putBoolean("disc_a", it).apply()
                                })
                                Text("I understand and agree.", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    if (discA) AccessibilityCard()
                }
                8 -> {
                    Text("Website filter", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("Blocking betting websites uses a private on-phone connection (VPN). It sends nothing to us. You will not be able to use another VPN while a website lock is active.")
                    Body("After turning it on, open VPN settings, tap the gear next to AUCTIFEX Bet Blocker, and switch on Always-on VPN and Block connections without VPN. Do this BEFORE the last page.")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1D))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Before you allow this", color = Color.White, fontWeight = FontWeight.Bold)
                            Body("To block betting websites, the app starts a local VPN connection on your phone. It only checks the website name being looked up and refuses betting names. Your browsing is not sent to a server and is not recorded.")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = discV, onCheckedChange = {
                                    discV = it
                                    sp.edit().putBoolean("disc_v", it).apply()
                                })
                                Text("I understand and agree.", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    if (discV) SiteFilterCard()
                }
                9 -> {
                    Text("Keep it running", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("Tecno, Infinix and itel phones close background apps to save battery. Open the app's settings below, then: Battery, choose No restrictions. In Phone Master or Settings, Auto-start, allow AUCTIFEX Bet Blocker. In the recent apps screen, pull the app card down or tap its lock icon so it is not cleared.")
                    OutlinedButton(onClick = {
                        launchIntent(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.parse("package:" + context.packageName))
                        )
                    }, modifier = Modifier.fillMaxWidth()) { Text("Open app settings") }
                }
                else -> {
                    Text("Protect me now", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    Body("Last step. This scans the phone and locks every betting app and website for at least 30 days. Only press it when you are ready.")
                    if (!blockingOn) StatusBox(2, "Blocking apps is not on yet", "Go back to the Accessibility page first.")
                    ProtectCard()
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (canSkip && !done) {
            TextButton(onClick = { go(step + 1) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Skip for now", color = SOFT)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { go(step - 1) },
                enabled = step > 1,
                modifier = Modifier.weight(1f)
            ) { Text("Back") }
            Button(
                onClick = {
                    if (step < STEPS) go(step + 1)
                    else {
                        sp.edit().putInt("step", 1).apply()
                        onDone()
                    }
                },
                enabled = done,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text(if (step < STEPS) "Next" else "Finish", color = Color.Black) }
        }
    }
}
