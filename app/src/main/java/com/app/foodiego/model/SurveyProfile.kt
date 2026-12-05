package com.app.foodiego.model

import org.json.JSONArray
import org.json.JSONObject

enum class FoodiePersona(
    val apiName: String,
    val title: String,
    val subtitle: String
) {
    StudentOffice(
        apiName = "student_office",
        title = "Sinh viên & Dân văn phòng",
        subtitle = "Bữa ngon nhanh gọn, chắc bụng, hợp túi tiền mỗi ngày"
    ),
    LocalExplorer(
        apiName = "local_explorer",
        title = "Tín đồ săn đặc sản Đà Nẵng",
        subtitle = "Mê Mì Quảng, Bánh xèo, Bún cá & quán bản địa chuẩn vị"
    ),
    FriendsDate(
        apiName = "friends_date",
        title = "Tụ tập bạn bè & Hẹn hò",
        subtitle = "Không gian đẹp, cà phê chill, ăn tối cuối tuần ấm cúng"
    );

    companion object {
        fun fromApi(value: String?): FoodiePersona =
            entries.find { it.apiName == value } ?: LocalExplorer
    }
}

enum class MealSchedule(
    val apiName: String,
    val title: String,
    val subtitle: String
) {
    MorningCoffee(
        apiName = "morning_coffee",
        title = "Điểm tâm sáng & Cà phê (06:30 - 10:30)",
        subtitle = "Bánh mì, bún nóng & ly cà phê muối đầu ngày"
    ),
    LunchAfternoon(
        apiName = "lunch_afternoon",
        title = "Bữa trưa & Ăn xế chiều (11:00 - 16:30)",
        subtitle = "Cơm trưa nhanh gọn, chè mát & ăn vặt xế chiều"
    ),
    EveningNight(
        apiName = "evening_night",
        title = "Ăn tối & Cú đêm Đà Nẵng (17:30 - 23:00)",
        subtitle = "Lẩu nướng, hải sản, ốc đêm & dạo phố sông Hàn"
    );

    companion object {
        fun fromApi(value: String?): MealSchedule =
            entries.find { it.apiName == value } ?: EveningNight
    }
}

enum class SpicePreference(
    val apiName: String,
    val label: String
) {
    Mild("mild", "Thanh nhẹ ít cay"),
    Medium("medium", "Đậm đà vị Trung"),
    Spicy("spicy", "Cay nồng xuýt xoa");

    companion object {
        fun fromApi(value: String?): SpicePreference =
            entries.find { it.apiName == value } ?: Medium
    }
}

data class SurveyProfile(
    val persona: FoodiePersona = FoodiePersona.LocalExplorer,
    val mealSchedule: MealSchedule = MealSchedule.EveningNight,
    val preferredBudget: String = "all",
    val preferredDistrict: String = "Đà Nẵng",
    val spiceLevel: SpicePreference = SpicePreference.Medium,
    val favoriteDishes: Set<String> = setOf("Mì Quảng", "Bánh xèo"),
    val weeklyGoal: Int = 4,
    val smartReminders: Boolean = true
) {
    fun toApiJson(): JSONObject = JSONObject()
        .put("persona", persona.apiName)
        .put("mealSchedule", mealSchedule.apiName)
        .put("preferredBudget", preferredBudget)
        .put("preferredDistrict", preferredDistrict)
        .put("spiceLevel", spiceLevel.apiName)
        .put("weeklyGoal", weeklyGoal)
        .put("smartReminders", smartReminders)

    fun toLocalJson(): JSONObject = toApiJson()
        .put("favoriteDishes", JSONArray(favoriteDishes.toList()))
}

fun calculateRecommendedWeeklyGoal(
    persona: FoodiePersona,
    schedule: MealSchedule,
    favoriteCount: Int,
    budget: String
): Int {
    var score = when (persona) {
        FoodiePersona.StudentOffice -> 4
        FoodiePersona.LocalExplorer -> 5
        FoodiePersona.FriendsDate -> 3
    }
    if (schedule == MealSchedule.EveningNight) score += 1
    if (favoriteCount >= 4) score += 1
    if (budget == "under50") score += 1
    return score.coerceIn(2, 7)
}

fun parseSurveyProfile(json: JSONObject?, fallbackTastes: Set<String> = emptySet()): SurveyProfile {
    if (json == null) return SurveyProfile(favoriteDishes = fallbackTastes.ifEmpty { setOf("Mì Quảng", "Bánh xèo") })
    val dishesArr = json.optJSONArray("favoriteDishes")
    val dishes = if (dishesArr != null) {
        (0 until dishesArr.length()).mapNotNull { dishesArr.optString(it).takeIf(String::isNotBlank) }.toSet()
    } else fallbackTastes.ifEmpty { setOf("Mì Quảng", "Bánh xèo") }

    val persona = FoodiePersona.fromApi(json.optString("persona"))
    val schedule = MealSchedule.fromApi(json.optString("mealSchedule"))
    val budget = json.optString("preferredBudget", "all").takeIf { it in listOf("all", "under50", "50to100") } ?: "all"
    val district = json.optString("preferredDistrict", "Đà Nẵng").ifBlank { "Đà Nẵng" }
    val spice = SpicePreference.fromApi(json.optString("spiceLevel"))
    val weeklyGoal = json.optInt("weeklyGoal", calculateRecommendedWeeklyGoal(persona, schedule, dishes.size, budget)).coerceIn(1, 21)
    val reminders = json.optBoolean("smartReminders", true)

    return SurveyProfile(
        persona = persona,
        mealSchedule = schedule,
        preferredBudget = budget,
        preferredDistrict = district,
        spiceLevel = spice,
        favoriteDishes = dishes,
        weeklyGoal = weeklyGoal,
        smartReminders = reminders
    )
}
