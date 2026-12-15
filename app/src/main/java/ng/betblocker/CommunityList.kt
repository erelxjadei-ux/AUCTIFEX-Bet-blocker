package ng.betblocker

import android.content.Context
import org.json.JSONArray

// Apps and websites that at least 3 different phones reported as missing.
// Every entry is checked again here before it is used.
object CommunityList {
    const val PREFIX = "Community: "
    private const val MAX = 300

    private fun prefs(c: Context) = c.getSharedPreferences("community", Context.MODE_PRIVATE)

    fun load(c: Context) {
        val text = prefs(c).getString("json", null) ?: return
        Blocklist.setCommunity(parse(c, text))
        LockStore.applyMaster(c)
    }

    // Called from Cloud with the answer of the confirmed_reports view.
    fun save(c: Context, json: String) {
        val list = parse(c, json)
        prefs(c).edit().putString("json", json).apply()
        Blocklist.setCommunity(list)
        LockStore.applyMaster(c)
    }

    private fun parse(c: Context, json: String): List<Brand> {
        val out = ArrayList<Brand>()
        try {
            val a = JSONArray(json)
            for (i in 0 until minOf(a.length(), MAX)) {
                val o = a.getJSONObject(i)
                val pkg = o.optString("package_name").trim().lowercase()
                val dom = CustomBlockStore.cleanDomain(o.optString("domain"))
                val name = o.optString("name").trim().take(40)
                val pkgs = if (CustomBlockStore.packageAllowed(pkg)) listOf(pkg) else emptyList()
                val doms = if (CustomBlockStore.domainAllowed(dom)) listOf(dom) else emptyList()
                if (pkgs.isEmpty() && doms.isEmpty()) continue
                val label = name.ifBlank { if (doms.isNotEmpty()) dom else pkg }
                out.add(Brand(PREFIX + label, emptyList(), pkgs, doms))
            }
        } catch (e: Exception) {
        }
        return out
    }
}
