package com.app.foodiego.viewmodel

import com.app.foodiego.data.local.TokenVault
import com.app.foodiego.data.remote.ApiClient
import com.app.foodiego.data.remote.ApiException
import com.app.foodiego.data.remote.encoded
import com.app.foodiego.data.remote.parseProfile
import com.app.foodiego.data.remote.parseRestaurant
import com.app.foodiego.data.remote.parseReview
import com.app.foodiego.domain.DiscoveryMood
import com.app.foodiego.domain.apiName
import com.app.foodiego.model.Category
import com.app.foodiego.model.Comment
import com.app.foodiego.model.FoodiePassport
import com.app.foodiego.model.MealSchedule
import com.app.foodiego.model.Profile
import com.app.foodiego.model.Restaurant
import com.app.foodiego.model.Review
import com.app.foodiego.model.SurveyProfile
import com.app.foodiego.model.parsePassport
import com.app.foodiego.model.parseSurveyProfile
import com.app.foodiego.notifications.MealReminderScheduler

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class FoodieStore(application: Application) : AndroidViewModel(application) {
    val api = ApiClient()
    private val vault = TokenVault(application)
    private val settings = application.getSharedPreferences("foodiego_settings", 0)
    var restaurants by mutableStateOf<List<Restaurant>>(emptyList()); private set
    var categoryRecords by mutableStateOf<List<Category>>(emptyList()); private set
    val categoryNames get() = listOf("Tất cả") + categoryRecords.map { it.name }
    var savedRestaurants by mutableStateOf<List<Restaurant>>(emptyList()); private set
    var saved by mutableStateOf<Set<String>>(emptySet()); private set
    var tastes by mutableStateOf<Set<String>>(emptySet()); private set
    var profile by mutableStateOf<Profile?>(null); private set
    var reviews by mutableStateOf<List<Review>>(emptyList()); private set
    var myReviews by mutableStateOf<List<Review>>(emptyList()); private set
    var passport by mutableStateOf<FoodiePassport?>(null); private set
    var onboardingCompleted by mutableStateOf(settings.getBoolean("onboarding_completed", false)); private set
    var surveyProfile by mutableStateOf(loadSurveyProfile()); private set
    val effectiveTastes: Set<String> get() = if (tastes.isNotEmpty()) tastes else surveyProfile.favoriteDishes
    var themeMode by mutableStateOf(settings.getString("theme_mode", "light") ?: "light"); private set
    var selectedMascotId by mutableStateOf(settings.getString("selected_mascot", "starter_pin") ?: "starter_pin"); private set
    var district by mutableStateOf(settings.getString("district", "Đà Nẵng")!!); private set
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set
    var busy by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null)
    var needsLogin by mutableStateOf(false)
    var refreshVersion by mutableStateOf(0); private set
    private var sessionVersion = 0
    init { api.token = vault.read(); refresh() }

    private fun loadSurveyProfile(): SurveyProfile {
        val raw = settings.getString("survey_profile_json", null)
        return runCatching {
            if (raw.isNullOrBlank()) SurveyProfile(smartReminders = false) else parseSurveyProfile(JSONObject(raw))
        }.getOrDefault(SurveyProfile())
    }

    private fun persistSurveyLocally(value: SurveyProfile, markSaved: Boolean) {
        val editor = settings.edit()
            .putString("survey_profile_json", value.toLocalJson().toString())
            .putBoolean("onboarding_completed", true)
        if (markSaved) editor.putBoolean("survey_saved", true)
        editor.apply()
    }

    fun completeOnboardingSkip() {
        onboardingCompleted = true
        settings.edit().putBoolean("onboarding_completed", true).apply()
    }

    @androidx.annotation.VisibleForTesting
    fun resetOnboardingForTest() {
        settings.edit()
            .putBoolean("onboarding_completed", false)
            .putBoolean("survey_saved", false)
            .remove("survey_profile_json")
            .apply()
        surveyProfile = SurveyProfile()
        onboardingCompleted = false
    }

    fun saveSurveyAndCompleteOnboarding(value: SurveyProfile) {
        surveyProfile = value
        onboardingCompleted = true
        persistSurveyLocally(value, markSaved = true)
        changeDistrict(value.preferredDistrict)
        MealReminderScheduler.scheduleOrCancel(getApplication(), value, recommendedRestaurantForSchedule(value))
        if (profile != null && api.token != null) {
            viewModelScope.launch {
                runCatching {
                    api.request("PUT", "/me/onboarding-profile", value.toApiJson())
                    if (value.favoriteDishes.isNotEmpty()) {
                        changeTastes(value.favoriteDishes)
                    }
                }
            }
        }
    }

    fun changeThemeMode(mode: String) {
        val safe = mode.takeIf { it in listOf("light", "dark", "system") } ?: "light"
        themeMode = safe
        settings.edit().putString("theme_mode", safe).apply()
    }

    fun selectMascot(id: String) {
        selectedMascotId = id
        settings.edit().putString("selected_mascot", id).apply()
    }

    fun recommendedRestaurantForSchedule(profileValue: SurveyProfile = surveyProfile): Restaurant? {
        val pool = if (profileValue.preferredDistrict == "Đà Nẵng") restaurants
        else restaurants.filter { it.district == profileValue.preferredDistrict }.ifEmpty { restaurants }
        val preferred = pool.firstOrNull { it.category in profileValue.favoriteDishes }
        return preferred ?: pool.firstOrNull()
    }

    fun updateSmartReminders(enabled: Boolean, schedule: MealSchedule = surveyProfile.mealSchedule) {
        val updated = surveyProfile.copy(smartReminders = enabled, mealSchedule = schedule)
        surveyProfile = updated
        persistSurveyLocally(updated, markSaved = true)
        MealReminderScheduler.scheduleOrCancel(getApplication(), updated, recommendedRestaurantForSchedule(updated))
        if (profile != null && api.token != null) {
            viewModelScope.launch {
                runCatching { api.request("PUT", "/me/onboarding-profile", updated.toApiJson()) }
            }
        }
    }

    fun sendReminderPreview(): Boolean {
        val place = recommendedRestaurantForSchedule(surveyProfile)
        return MealReminderScheduler.postNotification(
            getApplication(),
            surveyProfile.mealSchedule,
            place?.let { "${it.name} (${it.district})" }
        )
    }

    private fun clearSession() {
        sessionVersion++; api.token = null; vault.clear(); profile = null
        saved = emptySet(); savedRestaurants = emptyList(); tastes = emptySet(); myReviews = emptyList(); passport = null
    }
    private fun handle(error: Exception) {
        if (error is ApiException && error.status == 401 && api.token != null) { clearSession(); needsLogin = true }
    }
    fun reportFailure(error: Exception) { handle(error) }
    fun perform(onSuccess: () -> Unit = {}, onError: ((String) -> Unit)? = null, action: suspend () -> Unit): Job? {
        if (busy) return null
        busy = true
        return viewModelScope.launch {
            try { action(); onSuccess() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) {
                handle(failure)
                val text = failure.message ?: "Không thực hiện được thao tác. Vui lòng thử lại."
                if (onError != null) onError(text) else message = text
            } finally { busy = false }
        }
    }
    fun refresh() {
        viewModelScope.launch {
            loading = true; error = null
            try {
                val categoryData = api.request("GET", "/categories").getJSONArray("data")
                val loadedCategories = (0 until categoryData.length()).map { val c = categoryData.getJSONObject(it); Category(c.getString("id"), c.getString("slug"), c.getString("name")) }
                val loadedRestaurants = api.pages("/restaurants").map(::parseRestaurant)
                categoryRecords = loadedCategories; restaurants = loadedRestaurants
                if (api.token != null) {
                    try { loadAccount() }
                    catch (failure: ApiException) {
                        if (failure.status == 401) { clearSession(); message = "Phiên đăng nhập đã hết hạn. Bạn có thể tiếp tục khám phá hoặc đăng nhập lại." }
                        else throw failure
                    }
                }
                refreshVersion++
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { handle(failure); error = failure.message ?: "Không tải được dữ liệu." }
            finally { loading = false }
        }
    }
    private suspend fun loadAccount() {
        val version = sessionVersion
        val user = parseProfile(api.request("GET", "/me").getJSONObject("data"))
        val favorites = api.pages("/me/favorites")
        val preferenceData = api.request("GET", "/me/preferences").getJSONArray("data")
        val loadedTastes = (0 until preferenceData.length()).map { preferenceData.getJSONObject(it).getString("name") }.toSet()
        val ownReviews = api.pages("/me/reviews").map(::parseReview)
        val loadedPassport = runCatching { parsePassport(api.request("GET", "/me/passport").getJSONObject("data")) }.getOrNull()
        val remoteSurvey = runCatching { api.request("GET", "/me/onboarding-profile").optJSONObject("data") }.getOrNull()
        val loadedFavorites = favorites.map { favorite -> restaurants.find { it.id == favorite.getString("slug") } ?: loadRestaurant(favorite.getString("slug")) }
        var resolvedTastes = loadedTastes
        var resolvedSurvey = surveyProfile
        if (remoteSurvey != null) {
            resolvedSurvey = parseSurveyProfile(remoteSurvey, loadedTastes.ifEmpty { surveyProfile.favoriteDishes })
            persistSurveyLocally(resolvedSurvey, markSaved = true)
            onboardingCompleted = true
        } else if (settings.getBoolean("survey_saved", false)) {
            runCatching { api.request("PUT", "/me/onboarding-profile", surveyProfile.toApiJson()) }
            if (loadedTastes.isEmpty() && surveyProfile.favoriteDishes.isNotEmpty()) {
                val ids = categoryRecords.filter { it.name in surveyProfile.favoriteDishes }.map { it.id }
                if (ids.isNotEmpty()) {
                    runCatching {
                        api.request("PUT", "/me/preferences", JSONObject().put("categoryIds", JSONArray(ids)))
                        resolvedTastes = surveyProfile.favoriteDishes
                    }
                }
            }
        }
        if (version == sessionVersion) {
            profile = user; saved = favorites.map { it.getString("slug") }.toSet(); savedRestaurants = loadedFavorites
            tastes = resolvedTastes
            myReviews = ownReviews
            passport = loadedPassport
            surveyProfile = resolvedSurvey
        }
    }
    private suspend fun signedIn(method: String, path: String, body: JSONObject? = null): JSONObject {
        if (profile == null || api.token == null) { needsLogin = true; throw ApiException(401, "Đăng nhập để lưu và chia sẻ bằng tài khoản của bạn.") }
        return api.request(method, path, body)
    }
    suspend fun authenticate(email: String, password: String) {
        acceptSession(api.request("POST", "/auth/login", JSONObject().put("email", email).put("password", password), authenticated = false))
    }
    suspend fun register(name: String, email: String, password: String) {
        acceptSession(api.request("POST", "/auth/register", JSONObject().put("name", name).put("email", email).put("password", password), authenticated = false))
    }
    private suspend fun acceptSession(json: JSONObject) {
        val data = json.getJSONObject("data")
        sessionVersion++; api.token = data.getString("token"); vault.write(api.token!!)
        profile = parseProfile(data.getJSONObject("user"))
        saved = emptySet(); savedRestaurants = emptyList(); tastes = emptySet(); myReviews = emptyList(); passport = null
        try { loadAccount() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { handle(failure); message = "Một số dữ liệu tài khoản chưa tải được. Hãy thử đồng bộ lại." }
        refreshVersion++
    }
    suspend fun signOut() {
        signedIn("POST", "/auth/logout")
        clearSession(); refreshVersion++
    }
    suspend fun updateProfile(name: String) {
        profile = parseProfile(signedIn("PATCH", "/me", JSONObject().put("name", name)).getJSONObject("data"))
        myReviews = api.pages("/me/reviews").map(::parseReview); refreshVersion++
    }
    suspend fun requestPasswordReset(email: String): String = api.request("POST", "/auth/forgot-password",
        JSONObject().put("email", email), authenticated = false).getString("message")
    suspend fun resetPassword(email: String, code: String, password: String) {
        api.request("POST", "/auth/reset-password", JSONObject().put("email", email).put("code", code).put("newPassword", password), authenticated = false)
        clearSession(); refreshVersion++
    }
    suspend fun changePassword(current: String, next: String) {
        signedIn("POST", "/me/password", JSONObject().put("currentPassword", current).put("newPassword", next))
        clearSession(); refreshVersion++
    }
    var contributionVersion by mutableIntStateOf(0)

    fun toggleSaved(slug: String) {
        if (profile == null) { needsLogin = true; return }
        perform {
            val save = slug !in saved
            signedIn(if (save) "PUT" else "DELETE", "/me/favorites/${encoded(slug)}")
            saved = if (save) saved + slug else saved - slug
            savedRestaurants = if (save) (savedRestaurants + loadRestaurant(slug)).distinctBy { it.id } else savedRestaurants.filterNot { it.id == slug }
            refreshPassport()
            message = if (save) "Đã lưu quán cho bữa hẹn sau." else "Đã bỏ khỏi danh sách lưu."
        }
    }
    suspend fun refreshPassport() {
        if (api.token == null || profile == null) return
        runCatching { parsePassport(api.request("GET", "/me/passport").getJSONObject("data")) }.getOrNull()?.let { passport = it }
    }
    suspend fun checkInRestaurant(slug: String, mood: DiscoveryMood?, note: String): FoodiePassport {
        val body = JSONObject()
        if (mood != null) body.put("mood", mood.apiName)
        if (note.isNotBlank()) body.put("note", note.trim())
        val response = signedIn("POST", "/restaurants/${encoded(slug)}/checkins", body)
        val updated = parsePassport(response.getJSONObject("passport"))
        passport = updated
        refreshVersion++
        return updated
    }
    suspend fun deleteCheckin(checkinId: String) {
        signedIn("DELETE", "/me/checkins/${encoded(checkinId)}")
        refreshPassport()
        refreshVersion++
    }
    suspend fun changeTastes(values: Set<String>) {
        val ids = categoryRecords.filter { it.name in values }.map { it.id }
        signedIn("PUT", "/me/preferences", JSONObject().put("categoryIds", JSONArray(ids)))
        tastes = values; refreshVersion++
    }
    fun changeDistrict(value: String) { district = value; settings.edit().putString("district", value).apply() }
    suspend fun loadRestaurant(slug: String): Restaurant = parseRestaurant(api.request("GET", "/restaurants/${encoded(slug)}").getJSONObject("data"))
    suspend fun loadReviews(slug: String): List<Review> {
        val loaded = api.pages("/restaurants/${encoded(slug)}/reviews").map(::parseReview).map { review ->
            val comments = api.pages("/reviews/${review.id}/comments").map { c -> Comment(c.getString("id"), c.getString("author"), c.getString("userId"), c.getString("content")) }
            review.copy(comments = comments)
        }
        reviews = reviews.filterNot { it.restaurantId == slug } + loaded
        return loaded
    }
    fun clearReviews(slug: String) { reviews = reviews.filterNot { it.restaurantId == slug } }
    suspend fun addReview(slug: String, score: Int, text: String, photoChanged: Boolean = false, photo: ByteArray? = null) {
        val existing = myReviews.find { it.restaurantId == slug }
        val body = JSONObject().put("rating", score).put("content", text)
        if (photoChanged) body.put("photo", photo?.let { android.util.Base64.encodeToString(it, android.util.Base64.NO_WRAP) } ?: JSONObject.NULL)
        signedIn(if (existing == null) "POST" else "PATCH", if (existing == null) "/restaurants/${encoded(slug)}/reviews" else "/reviews/${existing.id}", body)
        myReviews = api.pages("/me/reviews").map(::parseReview); refreshPassport(); refreshVersion++
    }
    suspend fun deleteReview(review: Review) {
        signedIn("DELETE", "/reviews/${review.id}"); myReviews = myReviews.filterNot { it.id == review.id }; refreshPassport(); refreshVersion++
    }
    suspend fun addComment(review: Review, text: String) {
        signedIn("POST", "/reviews/${review.id}/comments", JSONObject().put("content", text)); refreshVersion++
    }
    suspend fun editComment(comment: Comment, text: String) { signedIn("PATCH", "/comments/${comment.id}", JSONObject().put("content", text)); refreshVersion++ }
    suspend fun deleteComment(comment: Comment) { signedIn("DELETE", "/comments/${comment.id}"); refreshVersion++ }
    fun filterQuery(query: String, category: String, budget: String, sort: String = "suggested"): String = buildList {
        if (query.isNotBlank()) add("q=${encoded(query)}")
        categoryRecords.find { it.name == category }?.let { add("category=${encoded(it.slug)}") }
        if (district != "Đà Nẵng") add("district=${encoded(district)}")
        add("budget=${encoded(budget)}"); add("sort=${encoded(sort)}")
    }.joinToString("&")
    suspend fun search(query: String, category: String, budget: String, sort: String) = api.pages("/restaurants?${filterQuery(query, category, budget, sort)}").map(::parseRestaurant)
    suspend fun recommendations(filters: String, mood: DiscoveryMood?): Pair<List<Restaurant>, Boolean> {
        val json = api.request("GET", "/discovery/recommendations?$filters${mood?.let { "&mood=${it.apiName}" }.orEmpty()}")
        val data = json.getJSONArray("data")
        return (0 until data.length()).map { parseRestaurant(data.getJSONObject(it)) } to json.getJSONObject("meta").optBoolean("moodFallback")
    }
    suspend fun roulette(filters: String, mood: DiscoveryMood?, previousSlug: String?): Pair<Restaurant?, Boolean> {
        val path = "/discovery/roulette?$filters${mood?.let { "&mood=${it.apiName}" }.orEmpty()}${previousSlug?.let { "&previousSlug=${encoded(it)}" }.orEmpty()}"
        val json = api.request("GET", path)
        return json.optJSONObject("data")?.let(::parseRestaurant) to json.getJSONObject("meta").optBoolean("moodFallback")
    }
    suspend fun nearby(latitude: Double, longitude: Double, radius: Int): List<Restaurant> = api.pages("/restaurants/nearby?latitude=$latitude&longitude=$longitude&radiusKm=$radius").map(::parseRestaurant)
}
