package com.app.foodiego.domain

import org.junit.Assert.assertFalse
import com.app.foodiego.model.Restaurant
import com.app.foodiego.model.sampleRestaurants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodTourPlannerTest {
    private fun place(id: String, category: String, lat: Double?, lon: Double?): Restaurant =
        sampleRestaurants.first().copy(id = id, name = id, category = category, tags = listOf(category), latitude = lat, longitude = lon)

    @Test fun prefersPlacesThatCanBePinnedAndVariesDishes() {
        val pinned = listOf("Mì Quảng", "Bánh xèo", "Cà phê", "Nhà hàng").flatMapIndexed { c, category ->
            (0 until 6).map { place("pin-$c-$it", category, 16.06 + it * 0.002, 108.21 + c * 0.002) }
        }
        val unpinned = (0 until 60).map { place("blind-$it", "Mì Quảng", null, null) }
        val plan = buildFoodTourPlan(unpinned + pinned, favoriteDishes = setOf("Mì Quảng"))

        assertEquals(4, plan.stops.size)
        assertTrue(plan.stops.all { it.restaurant.latitude != null })
        assertTrue(plan.totalDistanceKm > 0.0)
        assertTrue(plan.stops.map { it.restaurant.category }.toSet().size >= 3)
    }

    @Test fun stillPlansWhenNothingHasCoordinates() {
        val plan = buildFoodTourPlan((0 until 8).map { place("blind-$it", "Mì Quảng", null, null) })
        assertEquals(4, plan.stops.map { it.restaurant.id }.toSet().size)
        assertEquals(0.0, plan.totalDistanceKm, 0.0)
    }

    @Test fun saysSoWhenTheFiltersHadToBeWidened() {
        val inside = (0 until 2).map { place("in-$it", "Mì Quảng", null, null).copy(district = "Hải Châu") }
        val outside = (0 until 8).map { place("out-$it", "Bánh xèo", null, null).copy(district = "Sơn Trà") }

        val narrow = buildFoodTourPlan(inside + outside, district = "Hải Châu")
        assertTrue(narrow.districtRelaxed)
        val enough = buildFoodTourPlan(inside + outside, district = "Sơn Trà")
        assertFalse(enough.districtRelaxed)
        assertFalse(enough.budgetRelaxed)
        assertTrue(enough.stops.all { it.restaurant.district == "Sơn Trà" })

        val pricey = outside.map { it.copy(minPrice = 200_000L, maxPrice = 300_000L) }
        assertTrue(buildFoodTourPlan(pricey, budget = "under50").budgetRelaxed)
    }

    @Test fun repeatedSwapsKeepMovingOn() {
        val places = (0 until 12).map { place("p-$it", "Mì Quảng", null, null) }
        val plan = buildFoodTourPlan(places)
        val slot = plan.stops.first().slot
        val shown = mutableSetOf(plan.stops.first().restaurant.id)
        repeat(5) {
            val next = nextAlternativeForSlot(places, plan, slot, emptySet(), shown)!!
            assertTrue("${next.id} was already offered", shown.add(next.id))
        }
    }
}
