package com.app.foodiego.domain

import com.app.foodiego.model.Restaurant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class TourSlot(
    val order: Int,
    val title: String,
    val timeRange: String,
    val subtitle: String,
    val preferredKeywords: List<String>
) {
    Morning(1, "Buổi sáng", "07:00 – 09:30", "Điểm tâm nóng hổi & cà phê đầu ngày", listOf("banh mi", "bun", "pho", "mi quang", "ca phe", "cafe", "coffee", "tiem banh", "sang")),
    Lunch(2, "Buổi trưa", "11:30 – 13:30", "Đặc sản Đà Nẵng no bụng đúng điệu", listOf("mi quang", "banh xeo", "bun ca", "bun bo", "com", "nha hang", "mon chay", "khu am thuc")),
    Afternoon(3, "Xế chiều", "15:00 – 17:00", "Cà phê chill, kem mát & ăn vặt", listOf("ca phe", "cafe", "kem", "trang mieng", "tiem banh", "tra", "che", "do an nhanh")),
    Evening(4, "Buổi tối", "18:30 – 21:30", "Bữa tối ấm cúng & dạo phố đêm", listOf("nha hang", "banh xeo", "lau", "nuong", "hai san", "bar", "pub", "khu am thuc", "bun bo"))
}

data class FoodTourStop(
    val slot: TourSlot,
    val restaurant: Restaurant,
    val distanceFromPrevKm: Double?,
    val openStatus: OpenStatus
)

data class FoodTourPlan(
    val district: String,
    val budget: String,
    val stops: List<FoodTourStop>,
    val estimatedMinTotal: Long,
    val estimatedMaxTotal: Long,
    val totalDistanceKm: Double,
    /** The chosen district had too few places, so others were added. */
    val districtRelaxed: Boolean = false,
    /** Too few places had a known price in the chosen range, so others were added. */
    val budgetRelaxed: Boolean = false
)

private class IndexedCandidate(
    val restaurant: Restaurant,
    val haystack: String,
    val baseScore: Double
)

fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val rad = PI / 180.0
    val dLat = (lat2 - lat1) * rad
    val dLon = (lon2 - lon1) * rad
    val a = sin(dLat / 2).pow(2) + cos(lat1 * rad) * cos(lat2 * rad) * sin(dLon / 2).pow(2)
    return 6371.0088 * 2.0 * atan2(sqrt(min(1.0, a)), sqrt(1.0 - min(1.0, a)))
}

private class TourPool(val places: List<Restaurant>, val districtRelaxed: Boolean = false, val budgetRelaxed: Boolean = false)

private fun candidatePoolForTour(restaurants: List<Restaurant>, district: String, budget: String): TourPool {
    if (restaurants.isEmpty()) return TourPool(emptyList())
    val wanted = normalized(district)
    val inDistrict = if (district == "Đà Nẵng") restaurants else restaurants.filter { normalized(it.district) == wanted }
    val districtRelaxed = inDistrict.size < 4 && inDistrict.size < restaurants.size
    val scoped = if (districtRelaxed) restaurants else inDistrict
    val inBudget = when (budget) {
        "under50" -> scoped.filter { it.pricesKnown && it.minPrice < 50000L }
        "50to100" -> scoped.filter { it.pricesKnown && it.maxPrice >= 50000L && it.minPrice <= 100000L }
        else -> scoped
    }
    val budgetRelaxed = inBudget.size < 4 && inBudget.size < scoped.size
    return TourPool(if (budgetRelaxed) scoped else inBudget, districtRelaxed, budgetRelaxed)
}

private fun indexCandidates(pool: List<Restaurant>, normFavs: List<String>): List<IndexedCandidate> = pool.map { r ->
    val haystack = normalized("${r.name} ${r.category} ${r.tags.joinToString(" ")}")
    var base = 0.0
    if (!r.isOpenData) base += 26.0
    if (r.pricesVerified) base += 10.0
    if (!r.imageUrl.isNullOrBlank() || r.images.isNotEmpty()) base += 12.0
    base += (r.averageRating ?: 3.5) * 4.0
    // A route needs points: places that can be pinned come before places that cannot
    if (r.latitude != null && r.longitude != null) base += 30.0
    if (normFavs.any { it in haystack }) base += 18.0
    IndexedCandidate(r, haystack, base)
}

private fun slotTotalScore(
    cand: IndexedCandidate,
    slot: TourSlot,
    previous: Restaurant?,
    usedCategories: Set<String>
): Double {
    var score = cand.baseScore
    // Four bowls of the same dish is not a food tour
    if (cand.restaurant.category in usedCategories) score -= 24.0
    var kwHits = 0
    for (kw in slot.preferredKeywords) {
        if (kw in cand.haystack) kwHits++
    }
    score += kwHits * 15.0

    val r = cand.restaurant
    if (previous?.latitude != null && previous.longitude != null && r.latitude != null && r.longitude != null) {
        val km = haversineKm(previous.latitude, previous.longitude, r.latitude, r.longitude)
        score += when {
            km < 0.25 -> 6.0
            km <= 2.5 -> 16.0
            km <= 5.0 -> 8.0
            else -> -4.0
        }
    }
    return score
}

private fun topWindowForSlot(
    indexed: List<IndexedCandidate>,
    usedIds: Set<String>,
    slot: TourSlot,
    previous: Restaurant?,
    usedCategories: Set<String> = emptySet(),
    windowSize: Int = 6
): List<Restaurant> {
    val selectable = indexed.filter { it.restaurant.id !in usedIds }.ifEmpty { indexed }
    val scored = selectable.map { cand -> cand.restaurant to slotTotalScore(cand, slot, previous, usedCategories) }
    return scored
        .sortedWith(compareByDescending<Pair<Restaurant, Double>> { it.second }.thenBy { it.first.name })
        .take(windowSize)
        .map { it.first }
}

private fun distanceBetween(a: Restaurant?, b: Restaurant?): Double? {
    if (a?.latitude == null || a.longitude == null || b?.latitude == null || b.longitude == null) return null
    return haversineKm(a.latitude, a.longitude, b.latitude, b.longitude)
}

fun buildFoodTourPlan(
    restaurants: List<Restaurant>,
    district: String = "Đà Nẵng",
    budget: String = "all",
    favoriteDishes: Set<String> = emptySet(),
    seed: Int = 0,
    overrides: Map<TourSlot, String> = emptyMap(),
    now: LocalTime = LocalTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))
): FoodTourPlan {
    val source = candidatePoolForTour(restaurants, district, budget)
    val pool = source.places
    if (pool.isEmpty()) return FoodTourPlan(district, budget, emptyList(), 0L, 0L, 0.0)

    val normFavs = favoriteDishes.map(::normalized).filter(String::isNotBlank)
    val indexed = indexCandidates(pool, normFavs)
    val usedIds = mutableSetOf<String>()
    val chosenStops = mutableListOf<FoodTourStop>()
    var prevRestaurant: Restaurant? = null

    TourSlot.entries.forEachIndexed { idx, slot ->
        val forced = overrides[slot]?.let { id -> restaurants.find { it.id == id } }
        val picked = forced ?: run {
            val topWindow = topWindowForSlot(indexed, usedIds, slot, prevRestaurant, usedCategories = chosenStops.mapTo(mutableSetOf()) { it.restaurant.category }, windowSize = 6)
            topWindow[((seed + idx) % topWindow.size.coerceAtLeast(1)).coerceIn(0, topWindow.lastIndex)]
        }

        usedIds += picked.id
        val stepKm = distanceBetween(prevRestaurant, picked)
        chosenStops += FoodTourStop(
            slot = slot,
            restaurant = picked,
            distanceFromPrevKm = stepKm,
            openStatus = evaluateOpeningHours(picked.openingHours, now)
        )
        prevRestaurant = picked
    }

    val knownPrices = chosenStops.map { it.restaurant }.filter { it.pricesKnown }
    val estMin = knownPrices.sumOf { it.minPrice }
    val estMax = knownPrices.sumOf { it.maxPrice }
    val totalKm = chosenStops.mapNotNull { it.distanceFromPrevKm }.sum()

    return FoodTourPlan(
        district = district,
        budget = budget,
        stops = chosenStops,
        estimatedMinTotal = estMin,
        estimatedMaxTotal = estMax,
        totalDistanceKm = totalKm,
        districtRelaxed = source.districtRelaxed,
        budgetRelaxed = source.budgetRelaxed
    )
}

fun nextAlternativeForSlot(
    restaurants: List<Restaurant>,
    currentPlan: FoodTourPlan,
    slot: TourSlot,
    favoriteDishes: Set<String>,
    alreadyShown: Set<String> = emptySet()
): Restaurant? {
    val currentStop = currentPlan.stops.find { it.slot == slot } ?: return null
    val usedIds = currentPlan.stops.map { it.restaurant.id }.toSet()
    val otherCategories = currentPlan.stops.filter { it.slot != slot }.map { it.restaurant.category }.toSet()
    val pool = candidatePoolForTour(restaurants, currentPlan.district, currentPlan.budget).places
    val prev = currentPlan.stops.getOrNull((currentPlan.stops.indexOf(currentStop) - 1).coerceAtLeast(0))?.restaurant
    val normFavs = favoriteDishes.map(::normalized).filter(String::isNotBlank)
    val filtered = pool.filter { it.id !in usedIds && it.id !in alreadyShown }.ifEmpty { pool.filter { it.id !in usedIds } }.ifEmpty { pool.filter { it.id != currentStop.restaurant.id } }
    if (filtered.isEmpty()) return null
    val indexed = indexCandidates(filtered, normFavs)
    return topWindowForSlot(indexed, emptySet(), slot, prev, otherCategories, windowSize = 1).firstOrNull()
}
