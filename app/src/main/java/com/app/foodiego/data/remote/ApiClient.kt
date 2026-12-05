package com.app.foodiego.data.remote

import com.app.foodiego.BuildConfig

import com.app.foodiego.model.Profile
import com.app.foodiego.model.Restaurant
import com.app.foodiego.model.RestaurantImage
import com.app.foodiego.model.Review

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ApiException(val status: Int, override val message: String) : IOException(message)

class ApiClient(val baseUrl: String = BuildConfig.API_BASE_URL) {
    var token: String? = null
    fun url(path: String): String {
        require(path.startsWith('/') && !path.startsWith("//"))
        return baseUrl + path
    }
    suspend fun request(method: String, path: String, body: JSONObject? = null, authenticated: Boolean = true, bytes: ByteArray? = null, contentType: String = "application/json"): JSONObject = withContext(Dispatchers.IO) {
        val connection = URL(url("/api$path")).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 8000; connection.readTimeout = 12000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            val requestToken = if (authenticated) token else null
            if (requestToken != null) connection.setRequestProperty("Authorization", "Bearer $requestToken")
            val payload = bytes ?: body?.toString()?.toByteArray(Charsets.UTF_8)
            if (payload != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "$contentType; charset=utf-8")
                connection.outputStream.use { it.write(payload) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = if (text.isBlank()) JSONObject() else runCatching { JSONObject(text) }.getOrElse { throw ApiException(status, "Server trả dữ liệu không hợp lệ.") }
            if (status !in 200..299) throw ApiException(status, json.optJSONObject("error")?.optString("message") ?: "Không thực hiện được yêu cầu ($status).")
            json
        } catch (error: ApiException) { throw error }
        catch (error: IOException) { throw ApiException(0, "Không kết nối được FoodieGo. Kiểm tra mạng và backend rồi thử lại.") }
        finally { connection.disconnect() }
    }
    suspend fun pages(path: String, authenticated: Boolean = true): List<JSONObject> {
        fun pagePath(page: Int) = "$path${if ('?' in path) '&' else '?'}limit=100&page=$page"
        val firstJson = request("GET", pagePath(1), authenticated = authenticated)
        val result = mutableListOf<JSONObject>()
        val firstData = firstJson.optJSONArray("data") ?: JSONArray()
        repeat(firstData.length()) { result.add(firstData.getJSONObject(it)) }
        val totalPages = (firstJson.optJSONObject("pagination")?.optInt("totalPages") ?: 1).coerceAtLeast(1)
        if (totalPages <= 1) return result
        coroutineScope {
            for (batch in (2..totalPages).chunked(6)) {
                val responses = batch.map { page ->
                    async { request("GET", pagePath(page), authenticated = authenticated) }
                }.awaitAll()
                responses.forEach { json ->
                    val data = json.optJSONArray("data") ?: JSONArray()
                    repeat(data.length()) { result.add(data.getJSONObject(it)) }
                }
            }
        }
        return result
    }
}
fun encoded(value: String): String = URLEncoder.encode(value, "UTF-8")
fun JSONObject.nullableString(key: String): String? = if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
fun JSONObject.nullableDouble(key: String): Double? = if (isNull(key)) null else optDouble(key).takeIf { it.isFinite() }

fun parseRestaurant(json: JSONObject): Restaurant {
    val slug = json.getString("slug")
    val category = json.optJSONObject("category") ?: JSONObject()
    val images = json.optJSONArray("images")
    val firstImage = images?.optJSONObject(0)
    val ratio = when (slug) { "mi-quang" -> 720f / 347; "banh-xeo" -> 720f / 405; "bun-cha-ca" -> 800f / 533; else -> 1.5f }
    return Restaurant(slug, json.getString("name"), category.optString("name"), json.optString("address"),
        json.optLong("minPrice", 0), json.optLong("maxPrice", 0), 0, ratio, json.optString("description"),
        json.optJSONArray("tags")?.let { tags -> (0 until tags.length()).map { tags.getString(it) } } ?: emptyList(),
        firstImage?.nullableString("credit") ?: "", json.optString("district"), json.getString("id"),
        category.optString("id"), category.optString("slug"), json.nullableString("coverImageUrl") ?: firstImage?.nullableString("url"),
        json.nullableDouble("averageRating"), json.optInt("reviewCount"), json.optBoolean("pricesVerified"),
        json.nullableDouble("latitude"), json.nullableDouble("longitude"), json.nullableString("openingHours"), json.optBoolean("isActive", true),
        images = (0 until (images?.length() ?: 0)).mapNotNull { index ->
            val photo = images!!.getJSONObject(index)
            photo.nullableString("url")?.let { RestaurantImage(photo.optString("id"), it, photo.optString("altText", "Ảnh tại ${json.getString("name")}"), photo.nullableString("credit") ?: "") }
        }, pricesKnown = !json.optBoolean("pricesUnknown", false),
        dataSource = json.nullableString("dataSource"), sourceUrl = json.nullableString("sourceUrl"))
}
fun parseProfile(json: JSONObject) = Profile(json.getString("name"), json.getString("email"), json.getString("id"), json.getString("role"))
fun parseReview(json: JSONObject) = Review(json.getString("restaurantSlug"), json.getString("author"), json.getString("userId"), json.getInt("rating"), json.getString("content"),
    id = json.getString("id"), restaurantName = json.optString("restaurantName"), visible = json.optBoolean("isVisible", true),
    createdAt = json.nullableString("createdAt"), photoUrl = json.nullableString("photoUrl"), hasPhoto = json.optBoolean("hasPhoto"))
