package com.app.foodiego

import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.OpenStatus
import com.app.foodiego.domain.TourSlot
import com.app.foodiego.domain.buildFoodTourPlan
import com.app.foodiego.domain.chooseRoulette
import com.app.foodiego.domain.evaluateMascotCatalog
import com.app.foodiego.domain.evaluateOpeningHours
import com.app.foodiego.domain.filterRestaurants
import com.app.foodiego.domain.nextAlternativeForSlot
import com.app.foodiego.domain.openStatusLabel
import com.app.foodiego.domain.prioritizeMood
import com.app.foodiego.domain.roulettePool
import com.app.foodiego.domain.rouletteTargetAngle
import com.app.foodiego.model.FoodiePassport
import com.app.foodiego.model.FoodiePersona
import com.app.foodiego.model.MealSchedule
import com.app.foodiego.model.PassportStats
import com.app.foodiego.model.Restaurant
import com.app.foodiego.model.SurveyProfile
import com.app.foodiego.model.calculateRecommendedWeeklyGoal
import com.app.foodiego.model.sampleRestaurants

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalTime
import kotlin.random.Random

class DiscoveryLogicTest {
    @Test fun moodPrioritizesWithoutRemovingOtherFilteredRestaurants() {
        val result = prioritizeMood(sampleRestaurants, DiscoveryMood.Happy, emptySet())
        assertEquals("banh-xeo", result.first().id)
        assertEquals(sampleRestaurants.map { it.id }.toSet(), result.map { it.id }.toSet())
        assertEquals("mi-quang", prioritizeMood(sampleRestaurants, DiscoveryMood.Sad, emptySet()).first().id)
    }

    @Test fun moodFallbackNeverRestoresRestaurantsOutsideTheFilters() {
        val filtered = filterRestaurants(sampleRestaurants, "", "Mì Quảng", "Hải Châu", "under50")
        val pool = roulettePool(filtered, DiscoveryMood.Happy, emptySet())
        assertTrue(pool.moodFallback)
        assertEquals(listOf("mi-quang"), pool.restaurants.map { it.id })
        val empty = roulettePool(filterRestaurants(sampleRestaurants, "", "Tất cả", "Sơn Trà", "all"), DiscoveryMood.Sad, emptySet())
        assertTrue(empty.restaurants.isEmpty())
        assertFalse(empty.moodFallback)
    }

    @Test fun rouletteRespectsMoodAndStrictThirtyThousandCutoff() {
        assertEquals(setOf("mi-quang", "bun-cha-ca"), roulettePool(sampleRestaurants, DiscoveryMood.Sad, emptySet()).restaurants.map { it.id }.toSet())
        val cheap = sampleRestaurants.first().copy(minPrice = 29999)
        val boundary = sampleRestaurants.last().copy(minPrice = 30000)
        assertEquals(listOf(cheap.id), roulettePool(listOf(cheap, boundary), DiscoveryMood.Broke, emptySet()).restaurants.map { it.id })
        val fallback = roulettePool(listOf(boundary), DiscoveryMood.Broke, emptySet())
        assertTrue(fallback.moodFallback)
        assertEquals(listOf(boundary), fallback.restaurants)
    }

    @Test fun fiveMoodsMatchNormalizedNamesAndCategories() {
        assertEquals(listOf("Buồn", "Vui", "Hết tiền", "Deadline", "Hẹn hò"), DiscoveryMood.entries.map { it.label })
        val cafe = sampleRestaurants.first().copy(name = "CÀ PHÊ HẸN HÒ", category = "Đồ uống", categorySlug = "do-uong")
        assertTrue(DiscoveryMood.Date.matches(cafe, emptySet()))
        assertTrue(DiscoveryMood.Deadline.matches(cafe, emptySet()))
        val unrelated = cafe.copy(name = "Chim cảnh", category = "Khác")
        assertFalse(DiscoveryMood.Sad.matches(unrelated, emptySet()))
    }

    @Test fun rouletteHandlesEmptySingleAndPreviousResults() {
        assertNull(chooseRoulette(emptyList(), null))
        assertEquals("mi-quang", chooseRoulette(listOf(sampleRestaurants.first()), "mi-quang")?.id)
        repeat(40) { seed ->
            assertNotEquals("mi-quang", chooseRoulette(sampleRestaurants, "mi-quang", Random(seed))?.id)
        }
    }

    @Test fun wheelAlwaysLandsOnTheSelectedSectorAfterRepeatedSpins() {
        var current = 0f
        for (count in 1..8) for (selected in 0 until count) {
            val target = rouletteTargetAngle(current, selected, count)
            val centerAtPointer = ((-90f + (selected + .5f) * 360f / count + target) % 360f + 360f) % 360f
            assertEquals(270f, centerAtPointer, .02f)
            assertTrue(target >= current + 720f)
            current = target
        }
    }

    @Test fun wheelTargetWorksWithCappedTwelveSectorsAndPassportDefaultsAreClean() {
        var current = 0f
        val cappedCount = 12
        for (candidateIndex in 0 until 42) {
            val sector = candidateIndex % cappedCount
            val target = rouletteTargetAngle(current, sector, cappedCount)
            val centerAtPointer = ((-90f + (sector + .5f) * 360f / cappedCount + target) % 360f + 360f) % 360f
            assertEquals(270f, centerAtPointer, .02f)
            current = target
        }

        val defaults = FoodiePassport()
        assertEquals(0, defaults.stats.totalCheckins)
        assertEquals(1, defaults.stats.level)
        assertEquals("Khách dạo phố", defaults.stats.levelTitle)
        assertEquals(0, defaults.stats.fillPercent)
        assertTrue(defaults.challenges.isEmpty())
    }

    @Test fun surveyWeeklyGoalAndModelDefaultsAreConsistent() {
        val defaults = SurveyProfile()
        assertEquals(FoodiePersona.LocalExplorer, defaults.persona)
        assertEquals(MealSchedule.EveningNight, defaults.mealSchedule)
        assertEquals("all", defaults.preferredBudget)
        assertEquals("Đà Nẵng", defaults.preferredDistrict)
        assertEquals(4, defaults.weeklyGoal)
        assertTrue(defaults.smartReminders)

        // StudentOffice (4) + MorningCoffee (+0) + 2 dishes (+0) + under50 (+1) = 5
        assertEquals(
            5,
            calculateRecommendedWeeklyGoal(
                FoodiePersona.StudentOffice,
                MealSchedule.MorningCoffee,
                favoriteCount = 2,
                budget = "under50"
            )
        )
        // LocalExplorer (5) + EveningNight (+1) + 4 dishes (+1) + under50 (+1) = 8 -> coerced to 7
        assertEquals(
            7,
            calculateRecommendedWeeklyGoal(
                FoodiePersona.LocalExplorer,
                MealSchedule.EveningNight,
                favoriteCount = 4,
                budget = "under50"
            )
        )
        // FriendsDate (3) + LunchAfternoon (+0) + 1 dish (+0) + all (+0) = 3
        assertEquals(
            3,
            calculateRecommendedWeeklyGoal(
                FoodiePersona.FriendsDate,
                MealSchedule.LunchAfternoon,
                favoriteCount = 1,
                budget = "all"
            )
        )
    }

    @Test fun openingHoursParserHandlesShiftsOvernightAndUnknown() {
        assertTrue(evaluateOpeningHours(null, LocalTime.of(12, 0)) is OpenStatus.Unknown)
        assertTrue(evaluateOpeningHours("Mo-Su 24/7", LocalTime.of(3, 0)) is OpenStatus.Open24Hours)

        val dayOpen = evaluateOpeningHours("06:30 - 21:00", LocalTime.of(12, 0))
        assertTrue(dayOpen is OpenStatus.OpenNow && !dayOpen.closingSoon)
        assertEquals("Đang mở cửa", openStatusLabel(dayOpen))

        val closingSoon = evaluateOpeningHours("06:30 - 21:00", LocalTime.of(20, 30))
        assertTrue(closingSoon is OpenStatus.OpenNow && closingSoon.closingSoon)
        assertEquals("Sắp đóng · 21:00", openStatusLabel(closingSoon))

        val shiftClosed = evaluateOpeningHours("06:30 - 10:30, 16:00 - 21:00", LocalTime.of(14, 0))
        assertEquals(OpenStatus.ClosedNow("16:00"), shiftClosed)
        assertEquals("Đã đóng · Mở 16:00", openStatusLabel(shiftClosed))

        val overnightOpen = evaluateOpeningHours("18:00 - 02:00", LocalTime.of(1, 30))
        assertTrue(overnightOpen is OpenStatus.OpenNow && overnightOpen.closingSoon)
    }

    @Test fun foodTourPlannerBuildsFourDistinctStopsAndAlternatesCleanly() {
        val base = sampleRestaurants.first()
        val extraMorning = base.copy(id = "ca-phe-muoi", name = "Cà Phê Muối", category = "Cà phê", latitude = 16.068, longitude = 108.221)
        val extraEvening = base.copy(id = "lau-dem", name = "Lẩu Đêm Sông Hàn", category = "Nhà hàng", latitude = 16.071, longitude = 108.224)
        val pool = sampleRestaurants + listOf(extraMorning, extraEvening)

        val plan = buildFoodTourPlan(
            restaurants = pool,
            district = "Đà Nẵng",
            budget = "all",
            favoriteDishes = setOf("Mì Quảng"),
            now = LocalTime.of(10, 0)
        )
        assertEquals(4, plan.stops.size)
        assertEquals(listOf(TourSlot.Morning, TourSlot.Lunch, TourSlot.Afternoon, TourSlot.Evening), plan.stops.map { it.slot })
        assertEquals(4, plan.stops.map { it.restaurant.id }.toSet().size)
        assertTrue(plan.estimatedMaxTotal >= plan.estimatedMinTotal)

        val swap = nextAlternativeForSlot(pool, plan, TourSlot.Morning, setOf("Mì Quảng"))
        assertNotNull(swap)
        assertNotEquals(plan.stops.first().restaurant.id, swap!!.id)
    }

    @Test fun mascotCatalogUnlocksWithSurveyAndPassportMilestones() {
        val starterOnly = evaluateMascotCatalog(passport = null, savedCount = 0, reviewCount = 0, onboardingCompleted = false)
        assertEquals(8, starterOnly.size)
        assertTrue(starterOnly.first { it.id == "starter_pin" }.unlocked)
        assertFalse(starterOnly.first { it.id == "survey_gourmet" }.unlocked)

        val progressed = evaluateMascotCatalog(
            passport = FoodiePassport(stats = PassportStats(totalCheckins = 1, uniqueDistricts = 3, uniqueCategories = 3, bestStreak = 3)),
            savedCount = 3,
            reviewCount = 1,
            onboardingCompleted = true
        )
        assertTrue(progressed.all { it.unlocked })
    }
}
