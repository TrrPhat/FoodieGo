package com.app.foodiego.domain

import com.app.foodiego.model.Restaurant

import java.text.Normalizer
import java.util.Locale

fun normalized(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").replace('đ', 'd').trim()

fun filterRestaurants(restaurants: List<Restaurant>, query: String, category: String, district: String, budget: String): List<Restaurant> =
    restaurants.filter { r ->
        (category == "Tất cả" || r.category == category) &&
        (district == "Đà Nẵng" || r.district == district) &&
        (budget == "all" || r.pricesKnown) &&
        (budget == "all" || r.pricesKnown) &&
        (budget != "under50" || r.minPrice < 50000) &&
        (budget != "50to100" || (r.maxPrice >= 50000 && r.minPrice <= 100000)) &&
        normalized(query).split(Regex("\\s+")).all { normalized("${r.name} ${r.category} ${r.address}").contains(it) }
    }

val districts = listOf("Đà Nẵng", "Hải Châu", "Thanh Khê", "Sơn Trà", "Ngũ Hành Sơn")
