package com.app.foodiego

import com.app.foodiego.domain.filterRestaurants
import com.app.foodiego.model.sampleRestaurants

import org.junit.Assert.*
import org.junit.Test

class RestaurantSearchTest {
    @Test fun searchIgnoresVietnameseAccentsAndCase() {
        assertEquals(listOf("mi-quang"), filterRestaurants(sampleRestaurants, "MI QUANG ba", "Tất cả", "Đà Nẵng", "all").map { it.id })
        assertEquals(listOf("banh-xeo"), filterRestaurants(sampleRestaurants, "hoang dieu", "Tất cả", "Đà Nẵng", "all").map { it.id })
    }
    @Test fun filtersCombineAndAllowEmptyResults() {
        assertTrue(filterRestaurants(sampleRestaurants, "", "Cà phê", "Đà Nẵng", "all").isEmpty())
        assertTrue(filterRestaurants(sampleRestaurants, "", "Tất cả", "Sơn Trà", "all").isEmpty())
        assertEquals(1, filterRestaurants(sampleRestaurants, "", "Bánh xèo", "Hải Châu", "under50").size)
    }
    @Test fun budgetRangesIncludeOverlappingRestaurantPrices() {
        val restaurant = sampleRestaurants.first().copy(minPrice = 80000, maxPrice = 150000)
        assertTrue(filterRestaurants(listOf(restaurant), "", "Tất cả", "Đà Nẵng", "under50").isEmpty())
        assertEquals(1, filterRestaurants(listOf(restaurant), "", "Tất cả", "Đà Nẵng", "50to100").size)
    }
}
