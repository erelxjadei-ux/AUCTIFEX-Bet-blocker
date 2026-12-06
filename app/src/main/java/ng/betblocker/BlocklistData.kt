package ng.betblocker

data class Brand(
    val name: String,
    val keywords: List<String>,
    val packages: List<String> = emptyList()
) {
    fun matches(pkg: String, label: String = ""): Boolean {
        val p = pkg.lowercase()
        if (p == "ng.betblocker") return false
        val l = label.lowercase().filter { it.isLetterOrDigit() }
        return packages.any { it.lowercase() == p } ||
            keywords.any { p.contains(it) || (l.isNotEmpty() && l.contains(it)) }
    }
}

object Blocklist {
    // SportyBet and Football.com package names are verified on a real phone.
    // The others are unverified guesses, and keywords catch them anyway.
    val brands = listOf(
        Brand("SportyBet", listOf("sportybet"),
            listOf("com.sportybet.android.gp", "com.sportybet.android")),
        Brand("Bet9ja", listOf("bet9ja"), listOf("com.bet9ja.android")),
        Brand("BetKing", listOf("betking"), listOf("com.betking.android")),
        Brand("1xBet", listOf("1xbet", "xbet"), listOf("org.xbet.client1")),
        Brand("NairaBet", listOf("nairabet"), listOf("com.nairabet.android")),
        Brand("Betway", listOf("betway"), listOf("com.betway.nigeria")),
        Brand("Football.com", listOf("footballcom"), listOf("com.football.app.android")),
        Brand("MSport", listOf("msport")),
        Brand("BangBet", listOf("bangbet")),
        Brand("Surebet247", listOf("surebet")),
        Brand("Merrybet", listOf("merrybet")),
        Brand("Parimatch", listOf("parimatch")),
        Brand("22Bet", listOf("22bet")),
        Brand("Melbet", listOf("melbet")),
        Brand("Mozzartbet", listOf("mozzart")),
        Brand("Paripesa", listOf("paripesa")),
        Brand("1Win", listOf("1win")),
        Brand("Betwinner", listOf("betwinner")),
        Brand("Betpawa", listOf("betpawa")),
        Brand("LovingBet", listOf("lovingbet")),
        Brand("AccessBet", listOf("accessbet")),
        Brand("Betano", listOf("betano")),
        Brand("Linebet", listOf("linebet")),
        Brand("Mostbet", listOf("mostbet")),
        Brand("BetLion", listOf("betlion")),
        Brand("Bet365", listOf("bet365")),
        Brand("LiveScore Bet", listOf("livescorebet")),
        Brand("Wazobet", listOf("wazobet")),
        Brand("Winners Golden Bet", listOf("winnersgolden")),
        Brand("Betfair", listOf("betfair"))
    )
}