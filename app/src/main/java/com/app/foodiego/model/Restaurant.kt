package com.app.foodiego.model

import java.util.Locale

data class Restaurant(
    val id: String, val name: String, val category: String, val address: String,
    val minPrice: Long, val maxPrice: Long, val image: Int, val ratio: Float,
    val description: String, val tags: List<String>, val credit: String,
    val district: String = "Hải Châu", val databaseId: String = "", val categoryId: String = "", val categorySlug: String = "", val imageUrl: String? = null, val averageRating: Double? = null, val reviewCount: Int = 0, val pricesVerified: Boolean = false, val latitude: Double? = null, val longitude: Double? = null, val openingHours: String? = null, val isActive: Boolean = true,
    val images: List<RestaurantImage> = emptyList(),
    val pricesKnown: Boolean = true, val dataSource: String? = null, val sourceUrl: String? = null
) {
    val price: String get() = if (pricesKnown) "${money(minPrice)}–${money(maxPrice)}đ" else "Chưa có giá"
    val isOpenData: Boolean get() = dataSource == "OpenStreetMap"
}
data class RestaurantImage(val id: String, val url: String, val altText: String, val credit: String = "")
fun money(value: Long): String = String.format(Locale.forLanguageTag("vi-VN"), "%,d", value)
