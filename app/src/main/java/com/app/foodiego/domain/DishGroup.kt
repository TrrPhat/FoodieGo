package com.app.foodiego.domain

import com.app.foodiego.model.Restaurant

/** The kinds of dish an illustration photo can show. A place without its own photo borrows one of these. */
enum class DishGroup {
    MiQuang, CaoLau, BunBo, BunCa, BanhCanh, BunRieu, BanhXeo, BanhMi, BanhBeo, Pho, Bun, HuTieu, Com, ComGa, Cuon, Chay,
    HaiSan, Lau, Han, Nhat, Ramen, AnDo, Pizza, Pasta, Burger, GaRan, Thai, DimSum, Steak, Taco, Brunch,
    CaPhe, Tra, Che, Kem, TiemBanh, Cocktail, Bia, KhuAmThuc, NhaHang
}

private class DishRule(val group: DishGroup, words: String) {
    private val pattern = Regex("(?:^|[^a-z])(?:$words)(?:$|[^a-z])")
    fun matches(text: String) = pattern.containsMatchIn(text)
}

// First match wins, so a named dish comes before a broad style of cooking.
private val dishRules = listOf(
    DishRule(DishGroup.MiQuang, "mi quang"),
    DishRule(DishGroup.CaoLau, "cao lau"),
    DishRule(DishGroup.BunBo, "bun bo"),
    DishRule(DishGroup.BunRieu, "bun rieu|bun mam|bun dau"),
    DishRule(DishGroup.BunCa, "bun ca|bun cha ca"),
    DishRule(DishGroup.BanhCanh, "banh canh"),
    DishRule(DishGroup.BanhXeo, "banh xeo|nem lui"),
    DishRule(DishGroup.BanhMi, "banh mi|sandwich|sandwiches|bagel"),
    DishRule(DishGroup.BanhBeo, "banh beo|banh cuon|banh bot loc|banh nam|banh uot"),
    DishRule(DishGroup.Cuon, "banh trang|goi cuon|bo bia|cuon thit heo|thit heo cuon"),
    DishRule(DishGroup.Pho, "pho"),
    DishRule(DishGroup.HuTieu, "hu tieu"),
    DishRule(DishGroup.ComGa, "com ga|chicken rice|chicken_rice"),
    DishRule(DishGroup.Bun, "bun cha|bun thit nuong|bun"),
    DishRule(DishGroup.Chay, "chay|vegan|vegetarian|veggie|plant based"),
    DishRule(DishGroup.Lau, "lau|hotpot|hot pot"),
    DishRule(DishGroup.HaiSan, "hai san|seafood|be man|oc|fish|crab|lobster|shrimp|fish_and_chips"),
    DishRule(DishGroup.Ramen, "ramen|udon"),
    DishRule(DishGroup.Nhat, "sushi|sashimi|japanese|japan|izakaya|nhat ban"),
    DishRule(DishGroup.Han, "korean|korea|han quoc|bibimbap|kimbap|gimbap|bbq han quoc"),
    DishRule(DishGroup.AnDo, "indian|india|tandoori|curry|an do"),
    DishRule(DishGroup.Pizza, "pizza|pizzas|pizzeria|italian_pizza"),
    DishRule(DishGroup.Pasta, "pasta|italian|spaghetti|trattoria"),
    DishRule(DishGroup.Taco, "mexican|taco|tacos|burrito"),
    DishRule(DishGroup.Burger, "burger|burgers"),
    DishRule(DishGroup.GaRan, "ga ran|fried chicken|fried_chicken|kfc|lotteria|jollibee|popeyes|texas chicken|chicken"),
    DishRule(DishGroup.Che, "che|sinh to"),
    DishRule(DishGroup.Thai, "thai|thailand"),
    DishRule(DishGroup.DimSum, "dim sum|dimsum|chinese|trung hoa"),
    DishRule(DishGroup.Steak, "steak|steak_house|steakhouse|bit tet|beefsteak|grill|bbq|barbecue|nuong"),
    DishRule(DishGroup.Com, "com|com tam|rice"),
    DishRule(DishGroup.Che, "dessert"),
    DishRule(DishGroup.Kem, "kem|gelato|ice cream|ice_cream"),
    DishRule(DishGroup.Bia, "bia|beer|brewery|nhau|quan nhau"),
    DishRule(DishGroup.Brunch, "breakfast|brunch|pancake|american"),
)
private val teaRule = DishRule(DishGroup.Tra, "tra sua|tra|tea|milktea|milk tea|bubble_tea|bubble tea|boba|gong cha|juice|sinh to|smoothie")
private val beerRule = DishRule(DishGroup.Bia, "bia|beer|beers|pub|brew|brewing|brewery|taproom|tap room|craft")
private val fastFood = listOf(DishGroup.Burger, DishGroup.GaRan)

private const val MIXED_MENU = 3

private fun named(text: String): DishGroup? = dishRules.firstOrNull { it.matches(text) }?.group

/** Works out what a place most likely serves from its category, name and cuisine tags. */
fun dishGroupFor(restaurant: Restaurant): DishGroup {
    // Without accents "phố" (street) would read as "phở"
    val name = normalized(restaurant.name.lowercase().replace("phố", " "))
    // The first tag repeats the category, so only the cuisine is worth reading
    val cuisines = restaurant.tags.filter { it != restaurant.category }.flatMap { it.split(';', ',') }
    // A long list means a mixed menu, where picking one dish would be a guess
    val cuisine = if (cuisines.size > MIXED_MENU) "" else normalized(cuisines.joinToString(" ; "))
    return when (restaurant.categorySlug) {
        "mi-quang" -> DishGroup.MiQuang
        "bun-bo-hue" -> DishGroup.BunBo
        "bun-ca" -> DishGroup.BunCa
        "banh-xeo" -> DishGroup.BanhXeo
        "banh-mi" -> DishGroup.BanhMi
        "mon-chay" -> DishGroup.Chay
        "ca-phe" -> if (teaRule.matches(name) || teaRule.matches(cuisine) && "coffee" !in cuisine) DishGroup.Tra else DishGroup.CaPhe
        "bar-pub" -> if (beerRule.matches(name)) DishGroup.Bia else DishGroup.Cocktail
        "tiem-banh" -> if (Regex("banh mi").containsMatchIn(name)) DishGroup.BanhMi else DishGroup.TiemBanh
        "kem-trang-mieng" -> if (Regex("(?:^|[^a-z])che(?:$|[^a-z])").containsMatchIn(name)) DishGroup.Che else DishGroup.Kem
        "khu-am-thuc" -> DishGroup.KhuAmThuc
        "do-an-nhanh" -> named(name) ?: named(cuisine) ?: fastFood[variantIndex(restaurant, fastFood.size)]
        else -> named(name) ?: named(cuisine) ?: DishGroup.NhaHang
    }
}

/** Picks the same variant for a place every time, and different ones for places listed next to each other. */
fun variantIndex(restaurant: Restaurant, count: Int): Int {
    if (count <= 1) return 0
    val key = restaurant.databaseId.ifBlank { restaurant.id }
    val number = key.takeLastWhile { it.isDigit() }.takeLast(9).toLongOrNull() ?: key.hashCode().toLong()
    return Math.floorMod(number, count.toLong()).toInt()
}
