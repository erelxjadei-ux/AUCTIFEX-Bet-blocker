package ng.betblocker

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

// Apps and websites the person adds themselves. They can only be removed while not locked.
object CustomBlockStore {
    const val APP_PREFIX = "My app: "
    const val SITE_PREFIX = "My site: "

    // Never accepted, so the phone and the app itself cannot be broken.
    private val NEVER_DOMAINS = listOf(
        "google.com", "googleapis.com", "gstatic.com", "github.io", "github.com",
        "githubusercontent.com", "supabase.co", "cloudflare.com", "microsoft.com",
        "apple.com", "whatsapp.com", "facebook.com", "youtube.com", "wikipedia.org"
    )
    private val NEVER_PACKAGES = listOf(
        "ng.betblocker", "android", "com.android.", "com.google.android.",
        "com.transsion", "com.sec.android", "com.samsung.android", "com.whatsapp",
        "com.facebook.", "org.chromium", "com.mediatek", "com.qualcomm"
    )

    private fun prefs(c: Context) = c.getSharedPreferences("custom", Context.MODE_PRIVATE)

    private fun read(c: Context): List<Pair<String, String>> = try {
        val a = JSONArray(prefs(c).getString("items", "[]") ?: "[]")
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            o.getString("kind") to o.getString("value")
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun write(c: Context, items: List<Pair<String, String>>) {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("kind", it.first).put("value", it.second)) }
        prefs(c).edit().putString("items", a.toString()).apply()
    }

    fun apps(c: Context): List<String> = read(c).filter { it.first == "app" }.map { it.second }
    fun sites(c: Context): List<String> = read(c).filter { it.first == "site" }.map { it.second }

    // Puts the saved entries into the live blocklist.
    fun load(c: Context) {
        Blocklist.setCustom(
            read(c).map {
                if (it.first == "app") Brand(APP_PREFIX + it.second, emptyList(), listOf(it.second))
                else Brand(SITE_PREFIX + it.second, emptyList(), emptyList(), listOf(it.second))
            }
        )
        LockStore.applyMaster(c)
    }

    fun domainAllowed(d: String): Boolean =
        Regex("^[a-z0-9-]+(\\.[a-z0-9-]+)+$").matches(d) &&
            NEVER_DOMAINS.none { d == it || d.endsWith(".$it") }

    fun packageAllowed(p: String): Boolean =
        Regex("^[a-z][a-z0-9_]*(\\.[a-z0-9_]+)+$").matches(p) &&
            NEVER_PACKAGES.none { p == it || p.startsWith(it) }

    fun cleanDomain(input: String): String {
        var d = input.trim().lowercase()
        d = d.removePrefix("https://").removePrefix("http://").removePrefix("www.")
        return d.substringBefore('/').substringBefore('?').substringBefore(':').trimEnd('.')
    }

    // Returns null when added, or a short reason when refused.
    fun addSite(c: Context, input: String): String? {
        val d = cleanDomain(input)
        if (!Regex("^[a-z0-9-]+(\\.[a-z0-9-]+)+$").matches(d)) return "That is not a website name. Example: example.com"
        if (NEVER_DOMAINS.any { d == it || d.endsWith(".$it") }) return "That website cannot be blocked."
        if (sites(c).contains(d)) return "Already added."
        write(c, read(c) + ("site" to d))
        load(c)
        return null
    }

    fun addApp(c: Context, input: String): String? {
        val p = input.trim().lowercase()
        if (!Regex("^[a-z][a-z0-9_]*(\\.[a-z0-9_]+)+$").matches(p)) return "That is not an app package name. Example: com.example.app"
        if (NEVER_PACKAGES.any { p == it || p.startsWith(it) }) return "That app cannot be blocked."
        if (apps(c).contains(p)) return "Already added."
        write(c, read(c) + ("app" to p))
        load(c)
        return null
    }

    // Returns null when removed, or a short reason when refused.
    fun remove(c: Context, kind: String, value: String): String? {
        val name = (if (kind == "app") APP_PREFIX else SITE_PREFIX) + value
        if (LockStore.isLocked(c, name) || LockStore.isLocked(c, LockStore.siteId(name))) {
            return "It is locked, so it cannot be removed until the lock ends."
        }
        write(c, read(c).filterNot { it.first == kind && it.second == value })
        load(c)
        return null
    }
}
