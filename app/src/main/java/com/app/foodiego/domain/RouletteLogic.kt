package com.app.foodiego.domain

import com.app.foodiego.model.Restaurant

import kotlin.random.Random

data class RoulettePool(val restaurants: List<Restaurant>, val moodFallback: Boolean)

/** Fallback relaxes mood only. Input must already satisfy all price/location/category filters. */
fun roulettePool(filtered: List<Restaurant>, mood: DiscoveryMood?, saved: Set<String>): RoulettePool {
    val unique = filtered.distinctBy { it.id }
    val preferred = if (mood == null) unique else unique.filter { mood.matches(it, saved) }
    return RoulettePool(preferred.ifEmpty { unique }, mood != null && preferred.isEmpty() && unique.isNotEmpty())
}

fun chooseRoulette(candidates: List<Restaurant>, previousId: String?, random: Random = Random.Default): Restaurant? {
    val choices = candidates.distinctBy { it.id }
    if (choices.isEmpty()) return null
    val withoutPrevious = choices.filter { it.id != previousId }
    return (withoutPrevious.ifEmpty { choices }).random(random)
}

/** End with the selected sector's center at the fixed twelve-o'clock pointer. */
fun rouletteTargetAngle(current: Float, selectedIndex: Int, count: Int): Float {
    require(count > 0 && selectedIndex in 0 until count)
    val desired = (360f - (selectedIndex + .5f) * 360f / count) % 360f
    val adjustment = ((desired - current % 360f) + 360f) % 360f
    return current + 720f + adjustment
}
