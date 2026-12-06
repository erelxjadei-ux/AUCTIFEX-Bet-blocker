package ng.betblocker

data class Brand(val name: String, val packages: List<String>)

object Blocklist {
    // Package names are unverified guesses until we confirm them with Debug mode
    val brands = listOf(
        Brand("SportyBet", listOf("com.sportybet.android")),
        Brand("1xBet", listOf("org.xbet.client1")),
        Brand("Bet9ja", listOf("com.bet9ja.android")),
        Brand("BetKing", listOf("com.betking.android")),
        Brand("Betway", listOf("com.betway.nigeria")),
        Brand("NairaBet", listOf("com.nairabet.android"))
    )
}