package ng.betblocker

import android.content.Context

// Decides if a website name is blocked. Used by the website filter and by the browser check.
object SiteRules {
    private val DOH_HOSTS = listOf(
        "use-application-dns.net", "dns.google", "cloudflare-dns.com", "dns.quad9.net",
        "doh.opendns.com", "dns.nextdns.io", "doh.dns.sb", "dns.adguard.com",
        "doh.cleanbrowsing.org", "doh.mullvad.net"
    )

    private val BET_WORDS = listOf("betting", "casino", "sportsbook", "gambling", "bookmaker", "sportybet", "bet9ja", "1xbet")
    private val SAFE_HOSTS = listOf(
        "wikipedia.org", "github.com", "github.io", "google.com", "youtube.com",
        "gov.ng", "gov.uk", "bbc.com", "bbc.co.uk", "gamblealert.org"
    )

    private val BET_TLDS = listOf(".bet", ".casino", ".poker", ".bingo", ".lotto", ".gambling", ".bet.br")

    @Volatile
    private var cached: List<String> = emptyList()

    @Volatile
    private var cachedKw: List<String> = emptyList()

    @Volatile
    private var cachedAt = 0L

    @Volatile
    private var bigLocked = false

    fun isBlocked(c: Context, name: String): Boolean {
        val t = System.currentTimeMillis()
        if (t - cachedAt > 3000) {
            cached = LockStore.lockedSiteDomains(c)
            cachedKw = LockStore.lockedSiteKeywords(c)
            bigLocked = LockStore.isLocked(c, LockStore.siteId(BigList.NAME))
            cachedAt = t
        }
        val anyLock = cached.isNotEmpty() || bigLocked
        // Stops browsers from switching to their own encrypted DNS, which would skip the filter.
        if (anyLock && DOH_HOSTS.any { name == it || name.endsWith(".$it") }) return true
        if (cached.any { name == it || name.endsWith(".$it") }) return true
        // Mirror and copy sites that carry a locked brand's name.
        if (cachedKw.any { name.contains(it) } &&
            SAFE_HOSTS.none { name == it || name.endsWith(".$it") }) return true
        if (!bigLocked) return false
        // Websites ending in these are betting sites by definition.
        if (BET_TLDS.any { name.endsWith(it) }) return true
        // Names that contain these words are betting sites, even if no list has them yet.
        if (BET_WORDS.any { name.contains(it) } &&
            SAFE_HOSTS.none { name == it || name.endsWith(".$it") }) return true
        return BigList.contains(c, name)
    }
}
