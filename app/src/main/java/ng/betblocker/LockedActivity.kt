package ng.betblocker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val DAY_MS = 24L * 60 * 60 * 1000

class LockedActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val brand = intent.getStringExtra("brand") ?: ""
        val site = intent.getStringExtra("site")
        val left = if (site != null) LockStore.longestSiteRemainingMs(this)
        else LockStore.remainingMs(this, brand)
        val days = (left + DAY_MS - 1) / DAY_MS

        setContent {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF000000))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🔒", fontSize = 64.sp)
                Spacer(Modifier.height(16.dp))
                Text(
                    (if (site != null) "$site is blocked" else "$brand is locked"),
                    color = Color(0xFFF2F2F5),
                    fontSize = 26.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "$days days left",
                    color = Color(0xFFC9C9CF),
                    fontSize = 20.sp
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "This lock cannot be lifted. You chose it to protect yourself. Stay strong.",
                    color = Color(0xFFB4B4BA),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Struggling right now? Talk to someone: Gamble Alert +234 916 295 7989, or SURPIN 0800 078 7746. Numbers can change.",
                    color = Color(0xFF8D8D95),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { goHome() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF2F2F5)
                    )
                ) { Text("Go to home screen", color = Color.Black) }
            }
        }
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
        finish()
    }
}