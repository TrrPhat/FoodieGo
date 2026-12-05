package com.app.foodiego.domain

import com.app.foodiego.R
import com.app.foodiego.model.FoodiePassport
import kotlin.math.min

data class CollectibleMascot(
    val id: String,
    val title: String,
    val subtitle: String,
    val conditionLabel: String,
    val drawableRes: Int,
    val progress: Int,
    val target: Int,
    val unlocked: Boolean
)

fun companionDrawableFor(mascotId: String): Int = when (mascotId) {
    "survey_gourmet", "danang_legend" -> R.drawable.chef_pin_celebrate
    "budget_hunter" -> R.drawable.chef_pin_broke
    "night_owl" -> R.drawable.chef_pin_deadline
    "romantic_foodie" -> R.drawable.chef_pin_date
    "soul_healer" -> R.drawable.chef_pin_sad
    "starter_pin", "first_taste" -> R.drawable.chef_pin_happy
    else -> R.drawable.chef_pin_happy
}

fun evaluateMascotCatalog(
    passport: FoodiePassport?,
    savedCount: Int,
    reviewCount: Int,
    onboardingCompleted: Boolean
): List<CollectibleMascot> {
    val stats = passport?.stats
    val checkins = stats?.totalCheckins ?: 0
    val districts = stats?.uniqueDistricts ?: 0
    val categories = stats?.uniqueCategories ?: 0
    val bestStreak = stats?.bestStreak ?: 0
    val recentMoods = passport?.recentCheckins.orEmpty().mapNotNull { it.mood }.toSet()

    return listOf(
        CollectibleMascot(
            id = "starter_pin",
            title = "Bếp Pin Tân Thủ",
            subtitle = "Đồng hành cùng bạn từ những bữa ngon đầu tiên",
            conditionLabel = "Khởi động FoodieGo",
            drawableRes = R.drawable.chef_pin_happy,
            progress = 1,
            target = 1,
            unlocked = true
        ),
        CollectibleMascot(
            id = "survey_gourmet",
            title = "Bếp Pin Chuẩn Gu",
            subtitle = "Đã định hình khẩu vị & mục tiêu tuần tại Đà Nẵng",
            conditionLabel = "Hoàn tất khảo sát gu ăn",
            drawableRes = R.drawable.chef_pin_celebrate,
            progress = if (onboardingCompleted) 1 else 0,
            target = 1,
            unlocked = onboardingCompleted
        ),
        CollectibleMascot(
            id = "first_taste",
            title = "Thổ Địa Xóm Nhỏ",
            subtitle = "Check-in đánh dấu quán ngon thực tế",
            conditionLabel = "Đạt 1 check-in Hộ chiếu",
            drawableRes = R.drawable.chef_pin_happy,
            progress = min(checkins, 1),
            target = 1,
            unlocked = checkins >= 1
        ),
        CollectibleMascot(
            id = "budget_hunter",
            title = "Bếp Pin Săn Deal",
            subtitle = "Bậc thầy ăn ngon bổ rẻ dưới 50.000đ",
            conditionLabel = "Lưu 3 quán hoặc check-in tâm trạng Hết tiền",
            drawableRes = R.drawable.chef_pin_broke,
            progress = if ("broke" in recentMoods) 3 else min(savedCount, 3),
            target = 3,
            unlocked = savedCount >= 3 || "broke" in recentMoods
        ),
        CollectibleMascot(
            id = "night_owl",
            title = "Cú Đêm Sông Hàn",
            subtitle = "Vẫn tỏa sáng dù chạy deadline hay lượn phố khuya",
            conditionLabel = "Khám phá 3 nhóm món hoặc check-in Deadline",
            drawableRes = R.drawable.chef_pin_deadline,
            progress = if ("deadline" in recentMoods) 3 else min(categories, 3),
            target = 3,
            unlocked = categories >= 3 || "deadline" in recentMoods
        ),
        CollectibleMascot(
            id = "romantic_foodie",
            title = "Bếp Pin Hẹn Hò",
            subtitle = "Lưu giữ những góc quán ấm áp cho buổi hẹn",
            conditionLabel = "Viết 1 đánh giá hoặc check-in Hẹn hò",
            drawableRes = R.drawable.chef_pin_date,
            progress = if ("date" in recentMoods) 1 else min(reviewCount, 1),
            target = 1,
            unlocked = reviewCount >= 1 || "date" in recentMoods
        ),
        CollectibleMascot(
            id = "soul_healer",
            title = "Bếp Pin Chữa Lành",
            subtitle = "Luôn biết một tô bún nóng để xoa dịu ngày mưa",
            conditionLabel = "Giữ chuỗi khám phá 3 ngày hoặc tâm trạng Buồn",
            drawableRes = R.drawable.chef_pin_sad,
            progress = if ("sad" in recentMoods) 3 else min(bestStreak, 3),
            target = 3,
            unlocked = bestStreak >= 3 || "sad" in recentMoods
        ),
        CollectibleMascot(
            id = "danang_legend",
            title = "Đại Sứ Đà Thành",
            subtitle = "Phủ sóng bản đồ ẩm thực nhiều quận Đà Nẵng",
            conditionLabel = "Check-in tại 3 quận khác nhau",
            drawableRes = R.drawable.chef_pin_celebrate,
            progress = min(districts, 3),
            target = 3,
            unlocked = districts >= 3
        )
    )
}
