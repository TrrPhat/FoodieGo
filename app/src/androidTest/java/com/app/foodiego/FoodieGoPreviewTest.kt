package com.app.foodiego

import com.app.foodiego.data.local.TokenVault
import com.app.foodiego.data.remote.ApiClient
import com.app.foodiego.data.remote.ApiException
import com.app.foodiego.ui.navigation.FoodieGoApp
import com.app.foodiego.ui.theme.FoodieColors
import com.app.foodiego.ui.theme.FoodieGoTheme
import com.app.foodiego.viewmodel.FoodieStore

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.*

/** Run ONLY against scripts/android-test-server.js. The marker is checked before changing app state. */
class FoodieGoPreviewTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var store: FoodieStore
    private val viewModels = ViewModelStore()
    private fun tab(label: String) = compose.onNode(hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
    private fun waitText(text: String) {
        try { compose.waitUntil(15000) { compose.onAllNodesWithText(text, useUnmergedTree = false).fetchSemanticsNodes().isNotEmpty() } }
        catch (failure: Throwable) { throw AssertionError("Waiting for $text: ${compose.onRoot().printToString()}", failure) }
    }
    private fun waitIdleStore() { compose.waitUntil(15000) { !store.busy && !store.loading } }
    private fun feedReady() {
        compose.waitUntil(15000) { compose.onAllNodes(hasTestTag("discovery-list") and SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "ready")).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }
    private fun scrollTo(text: String) { feedReady(); compose.onNodeWithTag("discovery-list").performScrollToNode(hasText(text)); compose.waitForIdle() }
    private fun openRestaurant(slug: String) {
        feedReady()
        compose.onNodeWithTag("discovery-list").performScrollToNode(hasTestTag("open-restaurant-$slug"))
        compose.onNodeWithTag("open-restaurant-$slug").performScrollTo().performSemanticsAction(SemanticsActions.OnClick) { it() }
    }
    private fun registerUser(): String {
        tab("Cá nhân").performClick()
        compose.onNode(hasText("Đăng ký") and hasClickAction()).performClick()
        val address = "android-${System.nanoTime()}@example.test"
        compose.onNodeWithText("Tên hiển thị").performTextInput("Android Tester")
        compose.onNodeWithText("Email").performTextInput(address)
        compose.onNodeWithText("Mật khẩu", substring = false).performTextInput("Android-test-123!")
        compose.onNodeWithText("Tôi hiểu thông tin tài khoản và chia sẻ được lưu trên server FoodieGo.").performScrollTo()
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText("Tạo tài khoản").performScrollTo().performClick()
        waitText("Android Tester"); waitIdleStore()
        return address
    }

    @Before fun connect() {
        Assume.assumeTrue("Requires isolated Android test API", InstrumentationRegistry.getArguments().getString("apiTestMode") == "true")
        val application = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val marker = runBlocking { ApiClient().request("GET", "/test-marker", authenticated = false) }
        Assert.assertTrue("Refuse writes outside isolated test server", marker.optBoolean("testOnly") && marker.getString("database").startsWith("foodiego_android_test_"))
        application.getSharedPreferences("foodiego_session", 0).edit().clear().commit()
        application.getSharedPreferences("foodiego_settings", 0).edit().clear().putBoolean("onboarding_completed", true).commit()
        InstrumentationRegistry.getInstrumentation().runOnMainSync { store = FoodieStore(application); viewModels.put("api-test", store) }
        compose.setContent { FoodieGoTheme { FoodieGoApp(store) } }
        compose.waitUntil(15000) { !store.loading }
        Assert.assertNull(store.error)
        Assert.assertEquals(3, store.restaurants.size)
    }
    @After fun stop() { if (::store.isInitialized) InstrumentationRegistry.getInstrumentation().runOnMainSync { viewModels.clear() } }

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureUi") != "true") return
        android.os.SystemClock.sleep(450)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        compose.waitForIdle()
        val image = instrumentation.uiAutomation.takeScreenshot() ?: return
        val directory = java.io.File(instrumentation.targetContext.filesDir, "qa-captures").apply { mkdirs() }
        java.io.File(directory, "$name.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }

    @Test fun collectionCreateAssignFilterAndDelete() {
        registerUser()
        tab("Khám phá").performClick()
        scrollTo("Mì Quảng Bà Mua")
        compose.onNodeWithContentDescription("Lưu Mì Quảng Bà Mua").performSemanticsAction(SemanticsActions.OnClick) { it() }
        waitIdleStore()
        tab("Đã lưu").performClick()
        waitText("Tạo bộ sưu tập")
        compose.onNodeWithText("Tạo bộ sưu tập").performClick()
        compose.onNodeWithText("Tên bộ sưu tập").performTextInput("Muốn thử")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Tạo", substring = false).performClick()
        waitText("Bộ sưu tập đang trống")
        compose.onNodeWithText("Xem tất cả quán").performClick()
        compose.onNodeWithText("Chọn bộ sưu tập").performScrollTo().performClick()
        compose.onNode(isToggleable()).performClick()
        waitIdleStore()
        compose.onNodeWithText("Xong").performClick()
        compose.onNodeWithText("Muốn thử").performClick()
        waitText("Mì Quảng Bà Mua")
        capture("collections")
        val data = runBlocking { store.api.request("GET", "/me/collections").getJSONArray("data") }
        Assert.assertEquals("mi-quang", data.getJSONObject(0).getJSONArray("slugs").getString(0))
        compose.onNodeWithText("Xóa bộ sưu tập", substring = false).performClick()
        compose.onNodeWithText("Xóa", substring = false).performClick()
        waitIdleStore()
        Assert.assertEquals(0, runBlocking { store.api.request("GET", "/me/collections").getJSONArray("data").length() })
        compose.onNodeWithText("Mì Quảng Bà Mua").assertExists()
    }

    @Test fun contributionAndReportReachAdminQueue() {
        registerUser()
        compose.waitUntil(10000) { compose.onAllNodesWithText("Chào mừng bạn đến FoodieGo.", substring = true).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Đóng góp của tôi").performScrollTo().performClick()
        waitText("Đề xuất quán mới")
        compose.onNodeWithText("Đề xuất quán mới").performClick()
        val name = "Quán thử ${System.nanoTime()}"
        compose.onNodeWithText("Tên quán").performTextInput(name)
        compose.onNodeWithText("Địa chỉ", substring = false).performTextInput("18 đường Kiểm Thử")
        compose.onNodeWithText("Khu vực", substring = false).performTextInput("Hải Châu")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Gửi để xem xét").performScrollTo().performClick()
        waitText(name)
        waitText("Chờ xem xét")
        capture("contributions")
        tab("Khám phá").performClick()
        openRestaurant("mi-quang")
        compose.waitUntil(15000) { compose.onAllNodesWithTag("detail-list").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("detail-list").performScrollToNode(hasText("Báo thông tin sai"))
        compose.onNodeWithText("Báo thông tin sai").performScrollTo().assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        waitText("Thông tin cần sửa")
        capture("report")
        compose.onNodeWithText("Thông tin cần sửa").performTextInput("Địa chỉ cần xác minh lại.")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Gửi để xem xét").performScrollTo().performClick()
        waitIdleStore()
        val contributions = runBlocking { store.api.pages("/me/contributions") }
        Assert.assertEquals(setOf("report", "suggestion"), contributions.map { it.getString("kind") }.toSet())
        compose.runOnIdle { store.perform { store.signOut(); store.authenticate("android-admin@example.test", "Android-test-123!") } }
        waitIdleStore()
        tab("Cá nhân").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("Đã gửi. Bạn có thể theo dõi", substring = true).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Không gian quản trị").performScrollTo().performClick()
        waitText("Thêm quán")
        compose.onNodeWithText("Đóng góp", substring = false).performClick()
        waitText(name)
        capture("admin-queue")
        compose.onNodeWithTag("admin-list").performScrollToNode(hasText("Xem và duyệt"))
        compose.onNodeWithText("Xem và duyệt").performClick()
        waitText("Duyệt quán đề xuất")
        compose.onNodeWithText(name, substring = false).assertExists()
    }

    @Test fun reviewPhotoDisplaysAndCanBeRemoved() {
        registerUser()
        val jpeg = java.net.URL(ApiClient().url("/uploads/restaurants/mi-quang.jpg")).openStream().use { it.readBytes() }
        val payload = org.json.JSONObject().put("rating", 5).put("content", "Ảnh trải nghiệm trong bài đánh giá thử.")
            .put("photo", android.util.Base64.encodeToString(jpeg, android.util.Base64.NO_WRAP))
        runBlocking { store.api.request("POST", "/restaurants/mi-quang/reviews", payload) }
        compose.runOnIdle { store.refresh() }
        waitIdleStore()
        tab("Khám phá").performClick()
        openRestaurant("mi-quang")
        compose.waitUntil(15000) { compose.onAllNodesWithTag("detail-list").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("detail-list").performScrollToNode(hasText("Ảnh trải nghiệm trong bài đánh giá thử."))
        compose.waitUntil(15000) { compose.onAllNodesWithContentDescription("Ảnh trải nghiệm của Android Tester").fetchSemanticsNodes().isNotEmpty() }
        capture("review-photo")
        compose.onNodeWithText("Sửa đánh giá").performScrollTo().performClick()
        compose.onNodeWithText("Bỏ ảnh").performScrollTo().performClick()
        compose.onNodeWithText("Lưu thay đổi").performScrollTo().performClick()
        waitIdleStore()
        Assert.assertFalse(runBlocking { store.api.pages("/me/reviews").single().getBoolean("hasPhoto") })
    }

    @Test fun mapShowsRegionalRestaurants() {
        tab("Bản đồ").performClick()
        waitText("Quán gần bạn")
        compose.onNodeWithText("Vị trí của tôi").assertIsDisplayed()
        val heading = compose.onNodeWithText("Quán gần bạn").fetchSemanticsNode().boundsInRoot
        val description = compose.onNodeWithText("Tìm theo vị trí hiện tại hoặc khám phá khu vực đã chọn.").fetchSemanticsNode().boundsInRoot
        Assert.assertTrue("Map heading and description should not overlap", heading.bottom <= description.top)
        capture("map")
        compose.onNodeWithTag("nearby-grid").performScrollToNode(hasText("Mì Quảng Bà Mua"))
        compose.onNodeWithText("Mì Quảng Bà Mua").assertIsDisplayed()
        Assert.assertEquals(3, runBlocking { store.nearby(16.066013, 108.218816, 2) }.size)
    }

    @Test fun guestSearchFiltersAndLoginRequirement() {
        scrollTo("Mì Quảng Bà Mua")
        compose.onNodeWithContentDescription("Lưu Mì Quảng Bà Mua").performClick()
        waitText("Đăng nhập để lưu quán, chọn sở thích và chia sẻ bằng tài khoản của bạn.")
        compose.onNodeWithContentDescription("Đóng bảng chọn").performClick()
        scrollTo("Tìm quán hoặc món bạn thích")
        compose.onNodeWithText("Tìm quán hoặc món bạn thích").performClick()
        compose.onNodeWithContentDescription("Tìm quán hoặc món ăn").performTextInput("ca phe")
        waitText("Chưa tìm thấy quán")
        compose.onNodeWithText("Bỏ bộ lọc").performClick()
        waitText("3 quán phù hợp")
    }

    @Test fun registerSavePreferencesProfileAndRestoreSession() {
        val address = registerUser()
        tab("Khám phá").performClick(); waitText("Hôm nay bạn thấy sao?")
        scrollTo("Mì Quảng Bà Mua")
        compose.onNodeWithContentDescription("Lưu Mì Quảng Bà Mua").performSemanticsAction(SemanticsActions.OnClick) { it() }; waitIdleStore()
        try { compose.waitUntil(15000) { "mi-quang" in store.saved } }
        catch (failure: Throwable) { throw AssertionError("Saved ${store.saved}; busy=${store.busy}; message=${store.message}; root=${compose.onRoot().printToString()}", failure) }
        Assert.assertEquals(1, runBlocking { store.api.pages("/me/favorites") }.size)
        tab("Đã lưu").performClick(); waitText("Mì Quảng Bà Mua")
        tab("Cá nhân").performClick()
        compose.onNodeWithText("Gu ăn của bạn").performClick()
        compose.onNodeWithText("Bánh xèo").performClick().assertIsOn()
        compose.onNodeWithText("Lưu sở thích").performClick(); waitIdleStore()
        compose.waitUntil(15000) { "Bánh xèo" in store.tastes }
        Assert.assertEquals("Bánh xèo", runBlocking { store.api.request("GET", "/me/preferences") }.getJSONArray("data").getJSONObject(0).getString("name"))
        compose.onNodeWithText("Hồ sơ cá nhân").performClick()
        compose.onNodeWithText("Tên hiển thị").performTextReplacement("Android Updated")
        compose.onNodeWithText("Lưu thay đổi").performClick(); waitText("Android Updated")
        Assert.assertEquals("Android Updated", runBlocking { store.api.request("GET", "/me") }.getJSONObject("data").getString("name"))
        Assert.assertEquals(address, store.profile!!.email)
        Assert.assertEquals(store.api.token, TokenVault(InstrumentationRegistry.getInstrumentation().targetContext).read())
        lateinit var restored: FoodieStore
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            restored = FoodieStore(InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application)
            viewModels.put("restored", restored)
        }
        compose.waitUntil(15000) { !restored.loading }
        Assert.assertNull(restored.error)
        Assert.assertEquals(address, restored.profile?.email)
        Assert.assertTrue("mi-quang" in restored.saved)
        Assert.assertTrue("Bánh xèo" in restored.tastes)
        compose.onNodeWithText("Đăng xuất", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNode(hasText("Đăng xuất") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).performClick()
        compose.waitUntil(15000) { store.profile == null }
        Assert.assertNull(TokenVault(InstrumentationRegistry.getInstrumentation().targetContext).read())
        Assert.assertNull(store.api.token)
    }

    @Test fun reviewsAndCommentsReachDatabase() {
        registerUser()
        tab("Khám phá").performClick(); waitText("Hôm nay bạn thấy sao?"); scrollTo("Mì Quảng Bà Mua")
        openRestaurant("mi-quang")
        try { compose.waitUntil(15000) { compose.onAllNodesWithTag("detail-list").fetchSemanticsNodes().isNotEmpty() } }
        catch (failure: Throwable) { throw AssertionError("Detail screen: ${compose.onRoot().printToString()}", failure) }
        compose.onNodeWithTag("detail-list").performScrollToNode(hasText("Viết đánh giá"))
        compose.onNodeWithText("Viết đánh giá").performClick()
        compose.onNodeWithText("Gửi đánh giá").performScrollTo().performClick()
        compose.onNodeWithText("Chia sẻ cần ít nhất 10 ký tự.").assertExists()
        compose.onNodeWithContentDescription("5 sao").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Đánh giá từ giao diện Android kết nối API.")
        compose.onNodeWithText("Gửi đánh giá").performScrollTo().performClick(); waitIdleStore()
        val reviews = runBlocking { store.api.pages("/me/reviews") }
        Assert.assertEquals(1, reviews.size)
        compose.waitUntil(15000) { compose.onAllNodesWithTag("detail-list").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("detail-list").performScrollToNode(hasTestTag("review-${reviews[0].getString("id")}"))
        compose.onNodeWithTag("review-${reviews[0].getString("id")}").onChildren().filter(hasText("Bình luận")).onFirst().performScrollTo().performClick()
        compose.onNodeWithText("Bình luận của bạn").performTextInput("Bình luận đã đồng bộ.")
        compose.onNodeWithText("Gửi bình luận").performScrollTo().performClick(); waitIdleStore()
        val comments = runBlocking { store.api.pages("/reviews/${reviews[0].getString("id")}/comments") }
        Assert.assertEquals("Bình luận đã đồng bộ.", comments[0].getString("content"))
    }

    @Test fun moodAndRouletteUseServer() {
        scrollTo("Vui"); compose.onNodeWithText("Vui").performClick()
        waitText("Xem gợi ý"); compose.onNodeWithText("Xem gợi ý").performClick()
        waitText("Gợi ý cho bạn"); scrollTo("Bánh xèo Bà Dưỡng")
        scrollTo("Bỏ chọn"); compose.onNodeWithText("Bỏ chọn").performClick()
        scrollTo("Quay chọn quán"); compose.onNodeWithText("Quay chọn quán").performClick(); waitText("Quay ngay")
        compose.onNodeWithText("Quay ngay").performClick()
        compose.waitUntil(15000) { compose.onAllNodesWithTag("roulette-winner").fetchSemanticsNodes().isNotEmpty() }
        val first = compose.onNodeWithTag("roulette-winner").fetchSemanticsNode().config[SemanticsProperties.Text].first().text
        compose.onNodeWithText("Quay lại").performClick()
        compose.waitUntil(15000) { compose.onAllNodesWithTag("roulette-winner").fetchSemanticsNodes().isNotEmpty() }
        val second = compose.onNodeWithTag("roulette-winner").fetchSemanticsNode().config[SemanticsProperties.Text].first().text
        Assert.assertNotEquals(first, second)
        compose.onNodeWithText("Xem quán").performClick()
        compose.waitUntil(15000) { compose.onAllNodesWithTag("detail-list").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(second).assertExists()
    }

    @Test fun serverLoginErrorAndAdminVisibility() {
        tab("Cá nhân").performClick()
        compose.onNode(hasText("Đăng nhập") and hasClickAction()).performClick()
        compose.onNodeWithText("Email").performTextInput("android-admin@example.test")
        compose.onNodeWithText("Mật khẩu").performTextInput("wrong-password-123")
        compose.onNode(hasText("Đăng nhập") and hasClickAction()).performScrollTo().performClick()
        waitText("Email hoặc mật khẩu chưa đúng.")
        compose.onNodeWithText("Mật khẩu").performTextReplacement("Android-test-123!")
        compose.onNode(hasText("Đăng nhập") and hasClickAction()).performScrollTo().performClick()
        waitText("Android Admin")
        compose.onNodeWithText("Không gian quản trị").performScrollTo().performSemanticsAction(SemanticsActions.OnClick) { it() }
        waitText("Thêm quán")
        compose.onNodeWithText("Danh mục").performClick(); waitText("Thêm danh mục")
        compose.onNodeWithText("Thêm danh mục").performClick()
        val categorySlug = "android-${System.nanoTime()}"
        val categoryName = "Danh mục $categorySlug"
        compose.onNodeWithText("Tên danh mục").performTextInput(categoryName)
        compose.onNodeWithText("Slug không dấu").performTextInput(categorySlug)
        compose.onNodeWithText("Lưu danh mục").performClick(); waitIdleStore()
        compose.waitUntil(15000) { store.categoryRecords.any { it.slug == categorySlug } }
        compose.onNodeWithTag("admin-list").performScrollToNode(hasText(categoryName))
        Assert.assertTrue(runBlocking { store.api.request("GET", "/categories") }.getJSONArray("data").toString().contains(categorySlug))
    }

    @Test fun networkFailureHasFriendlyMessageAndPreservesToken() {
        val client = ApiClient("http://127.0.0.1:1")
        client.token = "a".repeat(64)
        val result = runCatching { runBlocking { client.request("GET", "/me") } }
        Assert.assertTrue(result.exceptionOrNull() is ApiException)
        Assert.assertEquals(0, (result.exceptionOrNull() as ApiException).status)
        Assert.assertEquals("a".repeat(64), client.token)
    }

    @Test fun fiveMoodsAndBudgetFallbackAreVisible() {
        listOf("Buồn", "Vui", "Hết tiền", "Deadline", "Hẹn hò").forEach { label ->
            scrollTo(label); compose.onNodeWithText(label, substring = false).assertExists()
        }
        scrollTo("Hết tiền"); compose.onNodeWithText("Hết tiền", substring = false).performClick()
        feedReady()
        scrollTo("Gợi ý cho bạn")
        compose.onNodeWithText("Chưa có quán ưu tiên theo tâm trạng. Đây là những quán vẫn phù hợp bộ lọc của bạn.").assertExists()
    }

    @Test fun searchGridHasTwoColumnsAndSeparateSaveAction() {
        val config = InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration
        Assume.assumeTrue("Two columns on standard phone widths/text sizes", config.screenWidthDp >= 360 && config.fontScale <= 1.15f)
        scrollTo("Tìm quán hoặc món bạn thích")
        compose.onNodeWithText("Tìm quán hoặc món bạn thích").performClick()
        waitText("3 quán phù hợp"); feedReady()
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        capture("search")
        val first = compose.onNodeWithTag("open-restaurant-mi-quang").fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithTag("open-restaurant-banh-xeo").fetchSemanticsNode().boundsInRoot
        Assert.assertEquals(first.top, second.top, 2f)
        Assert.assertTrue(second.left > first.right)
        compose.onNodeWithContentDescription("Lưu Mì Quảng Bà Mua").performClick()
        waitText("Đăng nhập để lưu quán, chọn sở thích và chia sẻ bằng tài khoản của bạn.")
        compose.onNodeWithContentDescription("Đóng bảng chọn").performClick()
        compose.onNodeWithTag("open-restaurant-mi-quang").performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.waitUntil(15000) { compose.onAllNodesWithTag("detail-list").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun restaurantGallerySwipesZoomsAndReturnsToSelectedPhoto() {
        openRestaurant("mi-quang")
        waitText("Ảnh 1/3")
        capture("restaurant-detail")
        compose.onNodeWithTag("restaurant-gallery").performTouchInput { swipeLeft() }
        waitText("Ảnh 2/3")
        compose.onNodeWithText("Phóng to", substring = false).performClick()
        waitText("Đóng ảnh")
        compose.onNodeWithTag("photo-scale").assertTextEquals("100%")
        compose.onNodeWithTag("zoom-in").performClick()
        compose.onNodeWithTag("photo-scale").assertTextEquals("150%")
        compose.onNodeWithText("Đặt lại").performClick()
        compose.onNodeWithTag("photo-scale").assertTextEquals("100%")
        compose.onNodeWithTag("fullscreen-gallery").performTouchInput { swipeLeft() }
        waitText("3/3")
        compose.onNodeWithText("Đóng ảnh").performClick()
        waitText("Ảnh 3/3")
    }

    @Test fun changeAndRecoverPasswordThroughEmailCode() {
        val address = registerUser()
        compose.onNodeWithText("Đổi mật khẩu", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Mật khẩu hiện tại").performTextInput("Android-test-123!")
        compose.onNodeWithText("Mật khẩu mới", substring = false).performTextInput("Android-changed-456!")
        compose.onNodeWithText("Nhập lại mật khẩu mới").performTextInput("Android-changed-456!")
        compose.onNodeWithText("Lưu mật khẩu mới").performScrollTo().performSemanticsAction(SemanticsActions.OnClick) { it() }
        waitText("Mừng bạn trở lại."); waitIdleStore()
        Assert.assertNull(store.profile)
        compose.onNodeWithText("Quên mật khẩu?").performScrollTo().performClick()
        compose.onNodeWithText("Email khôi phục").performTextInput(address)
        compose.onNodeWithText("Gửi mã khôi phục").performScrollTo().performClick()
        waitText("Mã khôi phục 8 chữ số"); waitIdleStore()
        val code = runBlocking { ApiClient().request("GET", "/test-mail?email=${java.net.URLEncoder.encode(address, "UTF-8")}", authenticated = false).getString("code") }
        compose.onNodeWithText("Mã khôi phục 8 chữ số").performTextInput(code)
        compose.onNodeWithText("Mật khẩu mới", substring = false).performTextInput("Android-reset-789!")
        compose.onNodeWithText("Nhập lại mật khẩu mới").performTextInput("Android-reset-789!")
        compose.onNodeWithText("Lưu mật khẩu mới").performScrollTo().performSemanticsAction(SemanticsActions.OnClick) { it() }
        waitText("Mừng bạn trở lại."); waitIdleStore()
        compose.onNodeWithText("Email", substring = false).performTextInput(address)
        compose.onNodeWithText("Mật khẩu", substring = false).performTextInput("Android-reset-789!")
        compose.onNode(hasText("Đăng nhập") and hasClickAction()).performScrollTo().performClick()
        waitText("Android Tester"); waitIdleStore()
    }

    @Test fun passportCheckinUpdatesProgress() {
        registerUser()
        tab("Khám phá").performClick()
        openRestaurant("mi-quang")
        compose.waitUntil(15000) { compose.onAllNodesWithTag("detail-list").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("detail-list").performScrollToNode(hasText("Ghé quán · Check-in"))
        compose.onNodeWithText("Ghé quán · Check-in").performClick()
        waitText("Tâm trạng bữa ăn (không bắt buộc)")
        compose.onNode(hasText("Vui") and hasClickAction()).performClick()
        compose.onNodeWithText("Ghi chú ngắn (không bắt buộc)").performTextInput("Nước dùng đậm đà vị miền Trung")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Check-in ngay").performScrollTo().performClick()
        waitIdleStore()
        tab("Cá nhân").performClick()
        compose.onNodeWithText("Mở Hộ chiếu Ẩm thực").performScrollTo().performClick()
        waitText("Tân binh mê ăn")
        compose.onNodeWithTag("passport-list").performScrollToNode(hasText("Bữa ngon đầu tiên"))
        compose.onNodeWithText("Bữa ngon đầu tiên").assertExists()
        compose.onNodeWithText("Hoàn thành").assertExists()
        compose.onNodeWithTag("passport-list").performScrollToNode(hasText("Mì Quảng Bà Mua"))
        compose.onNodeWithText("Mì Quảng Bà Mua").assertExists()
        compose.onNodeWithTag("passport-list").performScrollToNode(hasText("Nước dùng đậm đà vị miền Trung"))
        compose.onNodeWithText("Nước dùng đậm đà vị miền Trung").assertExists()
        val passportJson = runBlocking { store.api.request("GET", "/me/passport").getJSONObject("data") }
        val parsed = com.app.foodiego.model.parsePassport(passportJson)
        Assert.assertEquals(1, parsed.stats.totalCheckins)
        Assert.assertEquals("Tân binh mê ăn", parsed.stats.levelTitle)
        Assert.assertEquals("mi-quang", parsed.recentCheckins.first().placeSlug)
    }

    @Test fun firstLaunchOnboardingAndSurveyPersonalizesApp() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { store.resetOnboardingForTest() }
        waitText("Bắt đầu ngay")
        compose.onNodeWithText("Bắt đầu ngay").performClick()

        waitText("Khám phá theo cảm xúc")
        compose.onNodeWithText("Tiếp tục").performClick()
        waitText("Bản đồ ẩm thực & lọc giá minh bạch quanh bạn")
        compose.onNodeWithText("Tiếp tục").performClick()
        waitText("Ghi dấu mỗi bữa ngon vào Hộ chiếu Ẩm thực")
        compose.onNodeWithText("Khảo sát gu ăn ngay →").performClick()

        waitText("Bạn thường khám phá ẩm thực theo phong cách nào?")
        compose.onNodeWithText("Tín đồ săn đặc sản Đà Nẵng").performScrollTo().performClick()
        compose.onNodeWithText("Tiếp tục").performClick()

        waitText("Bạn hay tìm quán vào lúc nào và ở đâu?")
        compose.onNodeWithText("Hải Châu").performScrollTo().performClick()
        compose.onNodeWithText("Tiếp tục").performClick()

        waitText("Mục tiêu khám phá đề xuất")
        compose.onNodeWithText("Bánh xèo").performScrollTo().performClick()
        compose.onNodeWithText("Tiết kiệm (< 50.000đ)").performScrollTo().performClick()
        compose.onNodeWithText("Tiếp tục").performClick()

        waitText("Chuẩn gu bạn")
        compose.onNodeWithText("Tạo lộ trình ẩm thực ngay ✨").performClick()

        waitText("Bắt đầu khám phá FoodieGo ✓")
        compose.onNodeWithText("Bắt đầu khám phá FoodieGo ✓").performScrollTo().performClick()

        waitText("Hôm nay bạn thấy sao?")
        compose.waitForIdle()
        Assert.assertTrue(store.onboardingCompleted)
        Assert.assertEquals("Hải Châu", store.district)
        Assert.assertEquals("under50", store.surveyProfile.preferredBudget)
        Assert.assertTrue("Bánh xèo" in store.surveyProfile.favoriteDishes)
    }

    @Test fun foodTourTabMascotCollectionAndDarkModeWorkCleanly() {
        tab("Lộ trình").performClick()
        waitText("Food Tour 1 ngày")
        compose.onNodeWithTag("concierge-list").performScrollToNode(hasText("Buổi sáng", substring = true))
        compose.onNodeWithTag("concierge-list").performScrollToNode(hasText("Đổi lộ trình mới"))
        compose.onNodeWithText("Đổi lộ trình mới").performClick()

        val email = registerUser()
        Assert.assertTrue(email.isNotBlank())
        compose.waitUntil(10000) { compose.onAllNodesWithText("Chào mừng bạn đến FoodieGo.", substring = true).fetchSemanticsNodes().isEmpty() }

        compose.onNodeWithText("Giao diện").performScrollTo().performClick()
        waitText("Chế độ tối")
        compose.onNodeWithText("Chế độ tối").performClick()
        compose.waitForIdle()
        Assert.assertEquals("dark", store.themeMode)
        Assert.assertTrue(FoodieColors.darkThemeActive)

        compose.waitUntil(10000) { compose.onAllNodesWithText("Đã chuyển sang", substring = true).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Giao diện").performScrollTo().performClick()
        waitText("Chế độ sáng")
        compose.onNodeWithText("Chế độ sáng").performClick()
        compose.waitForIdle()
        Assert.assertEquals("light", store.themeMode)

        compose.waitUntil(10000) { compose.onAllNodesWithText("Đã chuyển sang", substring = true).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Mở Hộ chiếu Ẩm thực").performScrollTo().performClick()
        waitText("Lịch chuỗi khám phá")
        compose.onNodeWithTag("passport-list").performScrollToNode(hasText("Bếp Pin Chuẩn Gu"))
        compose.onNodeWithText("Bếp Pin Chuẩn Gu").performClick()
        compose.waitForIdle()
        Assert.assertEquals("survey_gourmet", store.selectedMascotId)
        compose.onNodeWithText("Đang đồng hành").assertExists()
        capture("03-passport-mascots-calendar")
    }
}
