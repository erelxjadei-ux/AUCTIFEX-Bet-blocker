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
        val days = (LockStore.remainingMs(this, brand) + DAY_MS - 1) / DAY_MS

        setContent {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF14002E))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🔒", fontSize = 64.sp)
                Spacer(Modifier.height(16.dp))
                Text(
                    "$brand is locked",
                    color = Color(0xFFFF2BD6),
                    fontSize = 26.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "$days days left",
                    color = Color(0xFF00B7FF),
                    fontSize = 20.sp
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "You chose this lock to protect yourself. Stay strong.",
                    color = Color(0xFFC9B8E8),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(32.dp))
                Button(
                    onClick = { goHome() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF2BD6)
                    )
                ) { Text("Go to home screen", color = Color.White) }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = {
                    startActivity(
                        Intent(this@LockedActivity, ReportActivity::class.java)
                            .putExtra("kind", "wrong_block")
                            .putExtra("name", brand)
                    )
                }) { Text("Report wrong block", color = Color(0xFFC9B8E8)) } 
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