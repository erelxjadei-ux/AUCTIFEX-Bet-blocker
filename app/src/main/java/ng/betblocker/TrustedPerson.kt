package ng.betblocker

import android.content.Context
import android.content.Intent
import android.net.Uri

// A person you trust. When you ask for an emergency exit, a text to them is ready to send.
object TrustedPerson {
    private fun p(c: Context) = c.getSharedPreferences("trusted", Context.MODE_PRIVATE)

    fun name(c: Context): String = p(c).getString("name", "") ?: ""
    fun phone(c: Context): String = p(c).getString("phone", "") ?: ""
    fun isSet(c: Context): Boolean = phone(c).isNotBlank()

    fun save(c: Context, name: String, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        p(c).edit().putString("name", name.trim()).putString("phone", clean).apply()
    }

    fun clear(c: Context) {
        p(c).edit().clear().apply()
    }

    // Opens the messaging app with the text already written. Your reason is never included.
    fun offerAlert(c: Context, what: String) {
        if (!isSet(c)) return
        val who = name(c).ifBlank { "there" }
        val msg = "Hi $who, I've asked to unlock $what in my AUCTIFEX Bet Blocker app. " +
            "The lock will lift in about 37 hours unless I cancel. " +
            "I'm trying to quit gambling. Please check in on me."
        try {
            val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phone(c)))
                .putExtra("sms_body", msg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            c.startActivity(i)
        } catch (e: Exception) {
        }
    }
}