package com.app.foodiego.model

import org.json.JSONArray
import org.json.JSONObject

data class PassportStats(
    val totalCheckins: Int = 0,
    val uniquePlaces: Int = 0,
    val uniqueDistricts: Int = 0,
    val uniqueCategories: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val weeklyCheckins: Int = 0,
    val level: Int = 1,
    val levelTitle: String = "Khách dạo phố",
    val fillPercent: Int = 0
)

data class DistrictStat(
    val district: String,
    val count: Int
)

data class CategoryStat(
    val slug: String,
    val name: String,
    val count: Int
)

data class PassportChallenge(
    val id: String,
    val title: String,
    val description: String,
    val progress: Int,
    val target: Int,
    val completed: Boolean
)

data class CheckinEntry(
    val id: String,
    val placeSlug: String,
    val placeName: String,
    val categorySlug: String,
    val categoryName: String,
    val district: String,
    val mood: String?,
    val note: String?,
    val visitedOn: String
)

data class FoodiePassport(
    val stats: PassportStats = PassportStats(),
    val districts: List<DistrictStat> = emptyList(),
    val categories: List<CategoryStat> = emptyList(),
    val challenges: List<PassportChallenge> = emptyList(),
    val recentCheckins: List<CheckinEntry> = emptyList(),
    val visitedDates: List<String> = emptyList()
)

private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return (0 until length()).map { transform(getJSONObject(it)) }
}

fun parsePassport(json: JSONObject): FoodiePassport {
    val statsObj = json.optJSONObject("stats") ?: JSONObject()
    val recentCheckins = json.optJSONArray("recentCheckins").mapObjects {
        CheckinEntry(
            id = it.optString("id"),
            placeSlug = it.optString("placeSlug"),
            placeName = it.optString("placeName"),
            categorySlug = it.optString("categorySlug"),
            categoryName = it.optString("categoryName"),
            district = it.optString("district"),
            mood = if (it.isNull("mood")) null else it.optString("mood").takeIf { s -> s.isNotBlank() },
            note = if (it.isNull("note")) null else it.optString("note").takeIf { s -> s.isNotBlank() },
            visitedOn = it.optString("visitedOn")
        )
    }
    val visitedArr = json.optJSONArray("visitedDates")
    val visitedDates = if (visitedArr != null) {
        (0 until visitedArr.length()).mapNotNull { visitedArr.optString(it).takeIf(String::isNotBlank) }
    } else {
        recentCheckins.map { it.visitedOn }.filter(String::isNotBlank).distinct().sorted()
    }
    val stats = PassportStats(
        totalCheckins = statsObj.optInt("totalCheckins", 0),
        uniquePlaces = statsObj.optInt("uniquePlaces", 0),
        uniqueDistricts = statsObj.optInt("uniqueDistricts", 0),
        uniqueCategories = statsObj.optInt("uniqueCategories", 0),
        currentStreak = statsObj.optInt("currentStreak", 0),
        bestStreak = statsObj.optInt("bestStreak", 0),
        weeklyCheckins = statsObj.optInt("weeklyCheckins", 0),
        level = statsObj.optInt("level", 1),
        levelTitle = statsObj.optString("levelTitle", "Khách dạo phố"),
        fillPercent = statsObj.optInt("fillPercent", 0)
    )
    val districts = json.optJSONArray("districts").mapObjects {
        DistrictStat(it.optString("district"), it.optInt("count"))
    }
    val categories = json.optJSONArray("categories").mapObjects {
        CategoryStat(it.optString("slug"), it.optString("name"), it.optInt("count"))
    }
    val challenges = json.optJSONArray("challenges").mapObjects {
        PassportChallenge(
            id = it.optString("id"),
            title = it.optString("title"),
            description = it.optString("description"),
            progress = it.optInt("progress"),
            target = it.optInt("target", 1),
            completed = it.optBoolean("completed")
        )
    }
    return FoodiePassport(stats, districts, categories, challenges, recentCheckins, visitedDates)
}
