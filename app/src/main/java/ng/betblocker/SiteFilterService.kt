package ng.betblocker

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class SiteFilterService : VpnService() {

    companion object {
        @Volatile
        var isRunning = false

        private const val ACTION_STOP = "ng.betblocker.STOP_FILTER"
        private const val DNS_ADDRESS = "10.111.222.2"

        fun start(c: Context) {
            try {
                c.startService(Intent(c, SiteFilterService::class.java))
            } catch (e: Exception) {
            }
        }

        fun stop(c: Context) {
            try {
                c.startService(
                    Intent(c, SiteFilterService::class.java).setAction(ACTION_STOP)
                )
            } catch (e: Exception) {
            }
        }

        fun ensureRunning(c: Context) {
            if (isRunning) return
            try {
                if (LockStore.anySiteLocked(c) && VpnService.prepare(c) == null) start(c)
            } catch (e: Exception) {
            }
        }
    }

    private var tun: ParcelFileDescriptor? = null
    private var pool: ExecutorService? = null

    @Volatile
    private var active = false

    @Volatile
    private var cached: List<String> = emptyList()

    @Volatile
    private var cachedAt = 0L

    @Volatile
    private var bigLocked = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            // Switching off is only allowed when no website is locked.
            if (!LockStore.anySiteLocked(this)) {
                stopFilter()
                stopSelf()
            }
            return START_NOT_STICKY
        }
        if (!active) startFilter()
        return START_STICKY
    }

    // Another VPN took over, or the connection was removed.
    override fun onRevoke() {
        stopFilter()
        warnIfLocked()
        stopSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopFilter()
        warnIfLocked()
        super.onDestroy()
    }

    // While websites are locked: try to come straight back, and tell the person if that fails.
    private fun warnIfLocked() {
        try {
            if (!LockStore.anySiteLocked(this)) return
            val app = applicationContext
            if (android.net.VpnService.prepare(app) == null) {
                start(app)
            } else {
                Alerts.show(
                    app, 24, "Website filter was switched off",
                    "Another VPN replaced it or it was removed. Open AUCTIFEX Bet Blocker and turn the website filter on again.",
                    minGapMs = 5L * 60 * 1000
                )
            }
        } catch (e: Exception) {
        }
    }

    private fun startFilter() {
        val builder = Builder()
            .setSession("AUCTIFEX Bet Blocker")
            .setMtu(1500)
            .addAddress("10.111.222.1", 24)
            .addDnsServer(DNS_ADDRESS)
            .addRoute(DNS_ADDRESS, 32)
        val fd = try {
            builder.establish()
        } catch (e: Exception) {
            null
        }
        if (fd == null) return
        tun = fd
        active = true
        isRunning = true
        pool = Executors.newFixedThreadPool(8)
        Thread { loop(fd) }.start()
    }

    private fun stopFilter() {
        active = false
        isRunning = false
        try {
            tun?.close()
        } catch (e: Exception) {
        }
        tun = null
        pool?.shutdownNow()
        pool = null
    }

    private fun loop(fd: ParcelFileDescriptor) {
        val input = FileInputStream(fd.fileDescriptor)
        val output = FileOutputStream(fd.fileDescriptor)
        val buf = ByteArray(32767)
        try {
            while (active) {
                val n = input.read(buf)
                if (n < 0) break
                if (n == 0) continue
                val pkt = buf.copyOf(n)
                pool?.execute { handlePacket(pkt, output) }
            }
        } catch (e: Exception) {
        } finally {
            stopFilter()
        }
    }

    private val seen: MutableSet<String> = java.util.Collections.synchronizedSet(HashSet<String>())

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

    private fun isBlocked(name: String): Boolean {
        val t = System.currentTimeMillis()
        if (t - cachedAt > 3000) {
            cached = LockStore.lockedSiteDomains(this)
            bigLocked = LockStore.isLocked(this, LockStore.siteId(BigList.NAME))
            cachedAt = t
        }
        val anyLock = cached.isNotEmpty() || bigLocked
        // Stops browsers from switching to their own encrypted DNS, which would skip this filter.
        if (anyLock && DOH_HOSTS.any { name == it || name.endsWith(".$it") }) return true
        if (cached.any { name == it || name.endsWith(".$it") }) return true
        if (!bigLocked) return false
        // Websites ending in these are betting sites by definition.
        if (BET_TLDS.any { name.endsWith(it) }) return true
        // Names that contain these words are betting sites, even if no list has them yet.
        if (BET_WORDS.any { name.contains(it) } && SAFE_HOSTS.none { name == it || name.endsWith(".$it") }) return true
        return BigList.contains(this, name)
    }

    private fun handlePacket(p: ByteArray, out: FileOutputStream) {
        try {
            if (p.size < 28) return
            if (((p[0].toInt() shr 4) and 0xF) != 4) return
            val ihl = (p[0].toInt() and 0xF) * 4
            if (p[9].toInt() != 17) return
            if (p.size < ihl + 8) return
            val dstPort = ((p[ihl + 2].toInt() and 0xFF) shl 8) or (p[ihl + 3].toInt() and 0xFF)
            if (dstPort != 53) return
            val total = ((p[2].toInt() and 0xFF) shl 8) or (p[3].toInt() and 0xFF)
            val end = minOf(total, p.size)
            val start = ihl + 8
            if (end <= start) return
            val dns = p.copyOfRange(start, end)
            val q = parseQuery(dns)
            if (q != null && seen.add(q.first)) {
                if (seen.size > 500) seen.clear()
                DomainHistory.record(this, q.first)
            }
            val reply: ByteArray? =
                if (q != null && isBlocked(q.first)) blockedAnswer(dns, q.second)
                else forward(dns)
            if (reply != null) {
                val packet = buildReply(p, ihl, reply)
                synchronized(out) { out.write(packet) }
            }
        } catch (e: Exception) {
        }
    }

    private fun parseQuery(dns: ByteArray): Pair<String, Int>? {
        if (dns.size < 13) return null
        var i = 12
        val sb = StringBuilder()
        while (i < dns.size) {
            val len = dns[i].toInt() and 0xFF
            if (len == 0) break
            if ((len and 0xC0) != 0) return null
            if (i + 1 + len > dns.size) return null
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(String(dns, i + 1, len, Charsets.US_ASCII))
            i += len + 1
        }
        val endIdx = i + 1 + 4
        if (i >= dns.size || endIdx > dns.size) return null
        return Pair(sb.toString().lowercase(), endIdx)
    }

    // Answers "this name does not exist".
    private fun blockedAnswer(dns: ByteArray, qEnd: Int): ByteArray {
        val r = dns.copyOf(qEnd)
        r[2] = (0x80 or (dns[2].toInt() and 0x01)).toByte()
        r[3] = 0x83.toByte()
        r[6] = 0
        r[7] = 0
        r[8] = 0
        r[9] = 0
        r[10] = 0
        r[11] = 0
        return r
    }

    private fun forward(dns: ByteArray): ByteArray? {
        for (server in listOf("8.8.8.8", "1.1.1.1")) {
            try {
                val s = DatagramSocket()
                try {
                    protect(s)
                    s.soTimeout = 3500
                    s.connect(InetAddress.getByName(server), 53)
                    s.send(DatagramPacket(dns, dns.size))
                    val buf = ByteArray(4096)
                    val resp = DatagramPacket(buf, buf.size)
                    s.receive(resp)
                    return buf.copyOf(resp.length)
                } finally {
                    s.close()
                }
            } catch (e: Exception) {
            }
        }
        return null
    }

    private fun buildReply(req: ByteArray, ihl: Int, payload: ByteArray): ByteArray {
        val total = 20 + 8 + payload.size
        val out = ByteArray(total)
        out[0] = 0x45
        out[2] = (total shr 8).toByte()
        out[3] = total.toByte()
        out[6] = 0x40
        out[8] = 64
        out[9] = 17
        System.arraycopy(req, 16, out, 12, 4)
        System.arraycopy(req, 12, out, 16, 4)
        val ck = checksum(out, 0, 20)
        out[10] = (ck shr 8).toByte()
        out[11] = ck.toByte()
        out[21] = 53
        out[22] = req[ihl]
        out[23] = req[ihl + 1]
        val udpLen = 8 + payload.size
        out[24] = (udpLen shr 8).toByte()
        out[25] = udpLen.toByte()
        System.arraycopy(payload, 0, out, 28, payload.size)
        return out
    }

    private fun checksum(b: ByteArray, off: Int, len: Int): Int {
        var sum = 0L
        var i = off
        while (i < off + len) {
            sum += ((b[i].toInt() and 0xFF) shl 8) or (b[i + 1].toInt() and 0xFF)
            i += 2
        }
        while ((sum shr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return (sum.inv() and 0xFFFF).toInt()
    }
}