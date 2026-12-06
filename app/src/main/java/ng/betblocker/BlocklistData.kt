package ng.betblocker

data class Brand(
    val name: String,
    val keywords: List<String>,
    val packages: List<String> = emptyList(),
    val domains: List<String> = emptyList()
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
    // Package names for SportyBet and Football.com are verified on a real phone.
    // Everything else, and all website addresses, is an unverified starter list.
    val brands = listOf(
        Brand("SportyBet", listOf("sportybet"),
            listOf("com.sportybet.android.gp", "com.sportybet.android"),
            listOf("sportybet.com")),
        Brand("Bet9ja", listOf("bet9ja"), listOf("com.bet9ja.android"),
            listOf("bet9ja.com")),
        Brand("BetKing", listOf("betking"), listOf("com.betking.android"),
            listOf("betking.com")),
        Brand("1xBet", listOf("1xbet", "xbet"), listOf("org.xbet.client1"),
            listOf("1xbet.com", "1xbet.ng")),
        Brand("NairaBet", listOf("nairabet"), listOf("com.nairabet.android"),
            listOf("nairabet.com")),
        Brand("Betway", listOf("betway"), listOf("com.betway.nigeria"),
            listOf("betway.com", "betway.com.ng")),
        Brand("Football.com", listOf("footballcom"), listOf("com.football.app.android"),
            listOf("football.com")),
        Brand("MSport", listOf("msport"), domains = listOf("msport.com")),
        Brand("BangBet", listOf("bangbet"),
            domains = listOf("bangbet.com", "bangbet.com.ng")),
        Brand("Surebet247", listOf("surebet"), domains = listOf("surebet247.com")),
        Brand("Merrybet", listOf("merrybet"), domains = listOf("merrybet.com")),
        Brand("Parimatch", listOf("parimatch"),
            domains = listOf("parimatch.com", "parimatch.ng")),
        Brand("22Bet", listOf("22bet"), domains = listOf("22bet.com", "22bet.ng")),
        Brand("Melbet", listOf("melbet"), domains = listOf("melbet.com", "melbet.ng")),
        Brand("Mozzartbet", listOf("mozzart"),
            domains = listOf("mozzartbet.com", "mozzartbet.com.ng")),
        Brand("Paripesa", listOf("paripesa"), domains = listOf("paripesa.com")),
        Brand("1Win", listOf("1win"), domains = listOf("1win.com")),
        Brand("Betwinner", listOf("betwinner"), domains = listOf("betwinner.com")),
        Brand("Betpawa", listOf("betpawa"),
            domains = listOf("betpawa.ng", "betpawa.com")),
        Brand("LovingBet", listOf("lovingbet"),
            domains = listOf("lovingbet.com", "lovingbet.com.ng")),
        Brand("AccessBet", listOf("accessbet"), domains = listOf("accessbet.com")),
        Brand("Betano", listOf("betano"), domains = listOf("betano.com")),
        Brand("Linebet", listOf("linebet"), domains = listOf("linebet.com")),
        Brand("Mostbet", listOf("mostbet"), domains = listOf("mostbet.com")),
        Brand("BetLion", listOf("betlion"),
            domains = listOf("betlion.ng", "betlion.com")),
        Brand("Bet365", listOf("bet365"), domains = listOf("bet365.com")),
        Brand("LiveScore Bet", listOf("livescorebet"),
            domains = listOf("livescorebet.com", "livescorebet.ng")),
        Brand("Wazobet", listOf("wazobet"), domains = listOf("wazobet.com")),
        Brand("Winners Golden Bet", listOf("winnersgolden"),
            domains = listOf("winnersgoldenbet.com")),
        Brand("Betfair", listOf("betfair"), domains = listOf("betfair.com"))
    )
}