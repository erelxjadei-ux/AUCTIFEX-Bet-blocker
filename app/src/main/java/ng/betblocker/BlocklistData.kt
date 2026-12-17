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
    // Built-in list. SportyBet and Football.com package names are verified.
    // The online list can add to this, but never remove from it.
    private val bundled = listOf(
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
        Brand("Betfair", listOf("betfair"), domains = listOf("betfair.com")),
        Brand("DraftKings", listOf("draftkings"),
            listOf("com.draftkings.sportsbook", "com.draftkings.casino"),
            listOf("draftkings.com")),
        Brand("FanDuel", listOf("fanduel"),
            listOf("com.fanduel.android.sportsbook"),
            listOf("fanduel.com")),
        Brand("BetMGM", listOf("betmgm"),
            listOf("com.playmgm.sportsbook"),
            listOf("betmgm.com")),
        Brand("Stake", listOf("stake"), domains = listOf("stake.com")),
        Brand("PokerStars", listOf("pokerstars"), domains = listOf("pokerstars.com")),
        Brand("Hard Rock Bet", listOf("hardrockbet", "hardrock"),
            listOf("com.hardrockdigital.hrd"),
            listOf("hardrock.bet")),
        Brand("Unibet", listOf("unibet"), domains = listOf("unibet.com")),
        Brand("William Hill", listOf("williamhill"), domains = listOf("williamhill.com")),
        Brand("Pinnacle", listOf("pinnacle"), domains = listOf("pinnacle.com")),
        Brand("NairaMillion", listOf("nairamillion"), domains = listOf("nairamillion.com")),
        Brand("BetBonanza", listOf("betbonanza"), domains = listOf("betbonanza.com")),
        // Filled from the big public list (see BigList). Has no websites of its own.
        Brand(BigList.NAME, emptyList())
    )

    @Volatile
    private var remoteMerged: List<Brand> = bundled

    @Volatile
    private var custom: List<Brand> = emptyList()

    @Volatile
    private var merged: List<Brand> = bundled

    @Volatile
    private var community: List<Brand> = emptyList()

    // Apps and websites reported by at least 3 different phones (see CommunityList).
    fun setCommunity(list: List<Brand>) {
        community = list
        rebuild()
    }

    // Websites and apps added by the person themselves (see CustomBlockStore).
    fun setCustom(list: List<Brand>) {
        custom = list
        rebuild()
    }

    private fun rebuild() {
        val names = remoteMerged.map { it.name.lowercase() }.toSet()
        merged = remoteMerged + (custom + community).filter { it.name.lowercase() !in names }
    }

    val brands: List<Brand>
        get() = merged

    // Adds the online list on top of the built-in one. Nothing is ever removed.
    fun setRemote(remote: List<Brand>) {
        val byName = LinkedHashMap<String, Brand>()
        bundled.forEach { byName[it.name.lowercase()] = it }
        for (r in remote) {
            val key = r.name.lowercase()
            val old = byName[key]
            byName[key] =
                if (old == null) r
                else Brand(
                    old.name,
                    (old.keywords + r.keywords).distinct(),
                    (old.packages + r.packages).distinct(),
                    (old.domains + r.domains).distinct()
                )
        }
        remoteMerged = byName.values.toList()
        rebuild()
    }
}
