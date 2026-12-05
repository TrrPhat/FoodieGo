package com.app.foodiego.domain

import com.app.foodiego.model.Restaurant

/** Rules use name/category keywords, never a learned preference model. */
enum class DiscoveryMood(val label: String, val reason: String) {
    Sad("Buồn", "Ưu tiên món nước, cháo, súp và món ngọt để bạn chọn một bữa dễ ăn."),
    Happy("Vui", "Ưu tiên món ăn vặt, bánh xèo, nướng và món có thể ăn cùng bạn bè."),
    Broke("Hết tiền", "Ưu tiên quán có giá thấp nhất dưới 30.000đ; giá có thể chỉ là tham khảo."),
    Deadline("Deadline", "Ưu tiên cà phê, bánh mì, cơm, mì và bún cho một bữa nhanh gọn."),
    Date("Hẹn hò", "Ưu tiên cà phê, nhà hàng, lẩu, nướng và món ngọt cho buổi hẹn.");

    @Suppress("UNUSED_PARAMETER")
    fun matches(restaurant: Restaurant, saved: Set<String>): Boolean {
        if (this == Broke) return restaurant.pricesKnown && restaurant.minPrice < 30000
        val words = when (this) {
            Sad -> listOf("bun", "mi", "chao", "sup", "lau", "che")
            Happy -> listOf("banh xeo", "an vat", "nuong", "tra sua", "pizza", "ga ran", "lau")
            Deadline -> listOf("ca phe", "cafe", "coffee", "banh mi", "com", "mi", "bun")
            Date -> listOf("ca phe", "cafe", "nha hang", "bbq", "pizza", "lau", "nuong", "dessert", "kem")
            Broke -> emptyList()
        }
        val text = " " + normalized("${restaurant.name} ${restaurant.category} ${restaurant.categorySlug}").replace(Regex("[^a-z0-9]+"), " ").trim() + " "
        return words.any { text.contains(" $it ") }
    }
}

fun prioritizeMood(filtered: List<Restaurant>, mood: DiscoveryMood?, saved: Set<String>): List<Restaurant> =
    if (mood == null) filtered else filtered.sortedByDescending { mood.matches(it, saved) }

val DiscoveryMood.apiName: String get() = when (this) {
    DiscoveryMood.Sad -> "sad"; DiscoveryMood.Happy -> "happy"; DiscoveryMood.Broke -> "broke"; DiscoveryMood.Deadline -> "deadline"; DiscoveryMood.Date -> "date"
}
