package com.app.foodiego.domain

import com.app.foodiego.model.Restaurant
import com.app.foodiego.ui.components.restaurant.dishPhotoFor
import com.app.foodiego.ui.components.restaurant.dishPhotos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DishPhotoTest {
    private fun place(name: String, slug: String = "nha-hang", cuisine: String? = null, databaseId: String = "osm-node-1") = Restaurant(
        id = "p-$databaseId", name = name, category = "Loại", address = "", minPrice = 0, maxPrice = 0, image = 0, ratio = 1.5f,
        description = "", tags = listOfNotNull("Loại", cuisine), credit = "", databaseId = databaseId, categorySlug = slug
    )

    private fun group(name: String, slug: String = "nha-hang", cuisine: String? = null) = dishGroupFor(place(name, slug, cuisine))

    @Test fun everyGroupHasACreditedPhoto() {
        DishGroup.entries.forEach { group ->
            val photos = dishPhotos[group].orEmpty()
            assertTrue("$group has no photo", photos.isNotEmpty())
            photos.forEach {
                assertTrue("$group lacks credit", it.author.isNotBlank() && it.license.isNotBlank())
                assertTrue("$group lacks source", it.sourceUrl.startsWith("https://commons.wikimedia.org/"))
            }
        }
        val used = dishPhotos.values.flatten().map { it.resId }
        assertEquals("a photo is listed twice", used.size, used.toSet().size)
    }

    @Test fun nameDecidesTheDishWithOrWithoutAccents() {
        assertEquals(DishGroup.ComGa, group("Cơm Gà Bà Buội"))
        assertEquals(DishGroup.ComGa, group("COM GA Houng"))
        assertEquals(DishGroup.Pho, group("Phở Tùng"))
        assertEquals(DishGroup.Pho, group("Pho Bac 63"))
        assertEquals(DishGroup.BanhCanh, group("Bánh Canh Ruộng"))
        assertEquals(DishGroup.HaiSan, group("Hải Sản Ốc 68"))
        assertEquals(DishGroup.BanhMi, group("Đồng Tiến - Bánh mì", "tiem-banh"))
    }

    @Test fun similarWordsAreNotMistakenForDishes() {
        assertEquals(DishGroup.NhaHang, group("Người Hội Phố"))
        assertEquals(DishGroup.Che, group("Chè Thái Liên"))
        assertEquals(DishGroup.NhaHang, group("Family Restaurant"))
        assertEquals(DishGroup.CaPhe, group("Highlands Coffee", "ca-phe"))
    }

    @Test fun cuisineIsUsedOnlyWhenTheNameSaysNothing() {
        assertEquals(DishGroup.AnDo, group("Namaste", cuisine = "indian"))
        assertEquals(DishGroup.Pho, group("Phở 29", cuisine = "indian"))
        assertEquals(DishGroup.NhaHang, group("Mate", cuisine = "chicken;pizza;noodles;seafood"))
    }

    @Test fun coreCategoriesIgnoreOtherDishesInTheName() {
        assertEquals(DishGroup.BunCa, group("Bún bò & Bún chả cá", "bun-ca"))
        assertEquals(DishGroup.MiQuang, group("Quán Bún Bò Ngon", "mi-quang"))
    }

    @Test fun samePlaceKeepsItsPhotoAndNeighboursDiffer() {
        val a = place("Mì Quảng A", "mi-quang", databaseId = "10")
        val b = place("Mì Quảng B", "mi-quang", databaseId = "11")
        assertEquals(dishPhotoFor(a), dishPhotoFor(a.copy()))
        assertNotEquals(dishPhotoFor(a), dishPhotoFor(b))
        assertEquals(0, variantIndex(a, 1))
        assertTrue(variantIndex(place("x", databaseId = "osm-way-99999999999"), 7) in 0..6)
        assertTrue(variantIndex(place("x", databaseId = "khong-co-so"), 7) in 0..6)
    }
}
