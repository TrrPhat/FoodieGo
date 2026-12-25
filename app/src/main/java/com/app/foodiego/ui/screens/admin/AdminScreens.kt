package com.app.foodiego.ui.screens.admin

import com.app.foodiego.ui.screens.community.ContributionSummary

import kotlinx.coroutines.isActive
import com.app.foodiego.ui.components.common.ToggleLine
import com.app.foodiego.ui.components.common.PopDialog
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.components.common.popSurface
import com.app.foodiego.ui.components.common.popBorder
import com.app.foodiego.data.remote.nullableString
import com.app.foodiego.domain.normalized
import com.app.foodiego.ui.components.common.CategoryChips
import com.app.foodiego.ui.components.common.ErrorContent
import com.app.foodiego.ui.components.common.InlineStatusBanner
import com.app.foodiego.ui.components.common.LoadingContent
import com.app.foodiego.ui.components.common.MainEffect
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.RemoteFoodPhoto
import com.app.foodiego.ui.components.common.SecondaryButton
import com.app.foodiego.ui.components.common.Tag
import com.app.foodiego.ui.components.common.TextAction
import com.app.foodiego.ui.components.common.foodieTextFieldColors
import com.app.foodiego.viewmodel.FoodieStore

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun AdminScreen(store: FoodieStore, navigate: (String) -> Unit) {
    if (store.profile?.role != "ADMIN") { ErrorContent("Bạn cần tài khoản quản trị viên.", { navigate("profile") }); return }
    val edge = rememberAdaptiveMetrics().horizontalPadding
    var tab by rememberSaveable { mutableStateOf("Quán ăn") }
    var rows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var rowsTab by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var editCategory by remember { mutableStateOf<JSONObject?>(null) }
    var confirm by remember { mutableStateOf<Pair<String, String>?>(null) }
    var confirmDecision by remember { mutableStateOf<Pair<String, String>?>(null) }
    MainEffect(tab, retry, store.refreshVersion) {
        loading = true; error = null; rowsTab = null
        try {
            val loadedRows = if (tab == "Danh mục") store.categoryRecords.map { JSONObject().put("id", it.id).put("slug", it.slug).put("name", it.name) }
            else store.api.pages(when (tab) {
                "Đánh giá" -> "/admin/reviews"
                "Tài khoản" -> "/admin/users"
                "Đóng góp" -> "/admin/contributions"
                else -> "/admin/restaurants"
            })
            rows = loadedRows.distinctBy { it.getString("id") }
            rowsTab = tab
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { store.reportFailure(failure); error = failure.message ?: "Không tải được dữ liệu quản trị." }
        finally { if (isActive) loading = false }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = edge, vertical = 10.dp)) { CategoryChips(listOf("Quán ăn", "Đóng góp", "Danh mục", "Đánh giá", "Tài khoản"), tab) { tab = it } }
        when {
            error != null -> Box(Modifier.padding(horizontal = edge)) { ErrorContent(error!!) { retry++ } }
            loading || rowsTab != tab -> Box(Modifier.padding(horizontal = edge)) { LoadingContent("Đang tải dữ liệu quản trị…", showSkeleton = false) }
            else -> LazyColumn(Modifier.testTag("admin-list"), contentPadding = PaddingValues(horizontal = edge, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item {
                    if (tab == "Quán ăn") PrimaryButton("Thêm quán", Modifier.fillMaxWidth()) { navigate("admin-new") }
                    if (tab == "Danh mục") PrimaryButton("Thêm danh mục", Modifier.fillMaxWidth()) { editCategory = JSONObject() }
                }
                if (rows.isEmpty()) item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .popSurface(C.SurfaceVariant)
                            .padding(20.dp)
                    ) {
                        Text(if (tab == "Đóng góp") "Không có góp ý đang chờ xem xét." else "Chưa có dữ liệu.", color = C.Muted)
                    }
                }
                items(rows, key = { it.getString("id") }) { row ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .popSurface(C.Surface)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (tab != "Đóng góp") Text(row.optString(if (tab == "Đánh giá") "restaurantName" else "name"), style = MaterialTheme.typography.titleMedium)
                        when (tab) {
                            "Quán ăn" -> {
                                val active = row.optBoolean("isActive")
                                Text("${row.optString("address")} · ${if (active) "Đang hiển thị" else "Đang ẩn"}", color = if (active) C.OnSecondarySoft else C.Muted, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    TextAction("Chỉnh sửa", null) { navigate("admin-edit/${row.getString("id")}") }
                                    TextAction(if (active) "Ẩn quán" else "Hiển thị lại", null) {
                                        if (active) confirm = "/admin/restaurants/${row.getString("id")}" to "Ẩn quán này khỏi danh sách công khai?"
                                        else store.perform(onSuccess = { store.refresh(); retry++ }) { store.api.request("PATCH", "/admin/restaurants/${row.getString("id")}", JSONObject().put("isActive", true)) }
                                    }
                                }
                            }
                            "Danh mục" -> {
                                Text(row.getString("slug"), color = C.Muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    TextAction("Sửa danh mục", null) { editCategory = row }
                                    TextAction("Xóa danh mục", null) { confirm = "/admin/categories/${row.getString("id")}" to "Xóa danh mục? Không xóa được khi còn quán sử dụng." }
                                }
                            }
                            "Đánh giá" -> {
                                Text("${row.optString("author")} · ${row.optInt("rating")}/5")
                                Text(row.optString("content"), color = C.Muted)
                                row.nullableString("photoUrl")?.let { RemoteFoodPhoto(it, "Ảnh trong bài đánh giá", Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(FoodieRadii.control)).border(popBorder(), RoundedCornerShape(FoodieRadii.control))) }
                                TextAction(if (row.optBoolean("isVisible")) "Ẩn đánh giá" else "Khôi phục đánh giá", null) {
                                    store.perform(onSuccess = { retry++ }) { store.api.request("PATCH", "/admin/reviews/${row.getString("id")}", JSONObject().put("isVisible", !row.optBoolean("isVisible"))) }
                                }
                            }
                            "Đóng góp" -> {
                                val contributionId = row.getString("id")
                                val isSuggestion = row.optString("kind") == "suggestion"
                                Tag(
                                    text = if (isSuggestion) "Đề xuất quán mới" else "Báo thông tin sai",
                                    containerColor = if (isSuggestion) C.AccentSoft else C.WarningSoft,
                                    contentColor = if (isSuggestion) C.OnAccentSoft else C.OnWarningSoft
                                )
                                ContributionSummary(row)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    if (isSuggestion) TextAction("Xem và duyệt", null) { navigate("admin-suggestion/$contributionId") }
                                    else {
                                        row.nullableString("restaurantId")?.let { id ->
                                            TextAction("Mở quán để sửa", null) { navigate("admin-edit/$id") }
                                        }
                                        TextAction("Đánh dấu đã xử lý", null) { confirmDecision = contributionId to "accepted" }
                                    }
                                    TextAction("Từ chối", null) { confirmDecision = contributionId to "rejected" }
                                }
                            }
                            else -> {
                                Text("${row.optString("email")} · ${row.optString("role")}", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                                if (row.optString("role") != "ADMIN") TextAction(if (row.optBoolean("isActive")) "Khóa tài khoản" else "Mở khóa", null) {
                                    store.perform(onSuccess = { retry++ }) { store.api.request("PATCH", "/admin/users/${row.getString("id")}", JSONObject().put("isActive", !row.optBoolean("isActive"))) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    confirm?.let { (path, text) ->
        PopDialog(onDismissRequest = { confirm = null }, title = { Text("Xác nhận") }, text = { Text(text) },
            confirmButton = { TextButton({ store.perform(onSuccess = { confirm = null; store.refresh(); retry++ }) { store.api.request("DELETE", path) } }, enabled = !store.busy) { Text("Xác nhận") } },
            dismissButton = { TextButton({ confirm = null }) { Text("Hủy") } })
    }
    confirmDecision?.let { (contributionId, status) ->
        PopDialog(onDismissRequest = { confirmDecision = null },
            title = { Text(if (status == "accepted") "Đánh dấu đã xử lý?" else "Từ chối góp ý này?") },
            confirmButton = { TextButton({
                store.perform(onSuccess = { confirmDecision = null; retry++ }) {
                    store.api.request("PATCH", "/admin/contributions/$contributionId", JSONObject().put("status", status))
                }
            }, enabled = !store.busy) { Text("Xác nhận") } },
            dismissButton = { TextButton({ confirmDecision = null }) { Text("Hủy") } })
    }
    editCategory?.let { row ->
        var name by remember(row) { mutableStateOf(row.optString("name")) }
        var slug by remember(row) { mutableStateOf(row.optString("slug")) }
        var formError by remember(row) { mutableStateOf<String?>(null) }
        PopDialog(onDismissRequest = { editCategory = null }, title = { Text(if (row.has("id")) "Sửa danh mục" else "Thêm danh mục") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(80) }, label = { Text("Tên danh mục") }, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                OutlinedTextField(slug, { slug = it.take(80) }, label = { Text("Slug không dấu") }, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                if (formError != null) Text(formError!!, color = C.Error)
            } }, confirmButton = { TextButton({ store.perform(onSuccess = { editCategory = null; store.refresh(); retry++ }, onError = { formError = it }) {
                store.api.request(if (row.has("id")) "PATCH" else "POST", if (row.has("id")) "/admin/categories/${row.getString("id")}" else "/admin/categories", JSONObject().put("slug", slug.trim()).put("name", name.trim()))
            } }, enabled = !store.busy) { Text("Lưu danh mục") } }, dismissButton = { TextButton({ editCategory = null }) { Text("Hủy") } })
    }
}

@Composable
fun AdminRestaurantForm(store: FoodieStore, restaurantId: String?, suggestionId: String? = null, onDone: () -> Unit) {
    if (store.profile?.role != "ADMIN") { ErrorContent("Chức năng dành cho quản trị viên.", onDone); return }
    var loading by remember { mutableStateOf(restaurantId != null || suggestionId != null) }
    val edge = rememberAdaptiveMetrics().horizontalPadding
    // The form only opens once its values arrived: saving a blank form would wipe the place
    var ready by remember { mutableStateOf(restaurantId == null && suggestionId == null) }
    var suggestionNote by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var form by remember { mutableStateOf<Map<String, String>>(mapOf("city" to "Đà Nẵng", "district" to "Hải Châu", "categoryId" to (store.categoryRecords.firstOrNull()?.id ?: ""))) }
    var images by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var imageVersion by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(store.categoryRecords.firstOrNull()?.name ?: "") }
    var verified by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(true) }
    MainEffect(restaurantId, suggestionId, retry) {
        if (restaurantId != null || suggestionId != null) {
            loading = true; error = null
            try {
                if (suggestionId != null) {
                    val row = store.api.request("GET", "/admin/contributions/$suggestionId").getJSONObject("data")
                    check(row.optString("kind") == "suggestion" && row.optString("status") == "pending") { "Đề xuất này không còn chờ duyệt." }
                    val details = row.getJSONObject("details")
                    val name = details.getString("name")
                    form = form + mapOf("name" to name, "address" to details.getString("address"), "district" to details.getString("district"),
                        "slug" to normalized(name).replace(Regex("[^a-z0-9]+"), "-").trim('-').take(100).trimEnd('-'))
                    suggestionNote = details.nullableString("note")
                    ready = true
                    return@MainEffect
                }
                val row = store.api.pages("/admin/restaurants").firstOrNull { it.getString("id") == restaurantId }
                    ?: throw IllegalStateException("Quán này không còn trong danh sách.")
                val keys = listOf("slug", "name", "description", "city", "district", "address", "minPrice", "maxPrice", "latitude", "longitude", "openingHours")
                form = keys.associateWith { row.nullableString(it).orEmpty() } + ("categoryId" to row.getJSONObject("category").getString("id"))
                selectedCategory = row.getJSONObject("category").getString("name")
                verified = row.optBoolean("pricesVerified"); active = row.optBoolean("isActive", true)
                form = form + ("tags" to (row.optJSONArray("tags")?.let { data -> (0 until data.length()).map { data.getString(it) }.joinToString(", ") } ?: "")) + ("sourceUrl" to row.nullableString("sourceUrl").orEmpty())
                ready = true
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { error = failure.message ?: "Không tải được thông tin quán." }
            finally { loading = false }
        }
    }
    MainEffect(restaurantId, imageVersion) {
        if (restaurantId != null) try {
            val data = store.api.request("GET", "/admin/restaurants/$restaurantId/images").getJSONArray("data")
            images = (0 until data.length()).map { data.getJSONObject(it) }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { error = failure.message ?: "Không tải được ảnh của quán." }
    }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && restaurantId != null) store.perform(onSuccess = { imageVersion++ }, onError = { error = it }) {
            val payload = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val out = java.io.ByteArrayOutputStream(); val buffer = ByteArray(8192)
                    while (true) { val n = input.read(buffer); if (n < 0) break; out.write(buffer, 0, n); if (out.size() > 5 * 1024 * 1024) throw IllegalArgumentException("Ảnh tối đa 5 MB.") }; out.toByteArray()
                } ?: throw IllegalArgumentException("Không đọc được ảnh.")
            }
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val uploaded = store.api.request("POST", "/admin/uploads", bytes = payload, contentType = mime).getJSONObject("data")
            val order = (images.maxOfOrNull { it.optInt("sortOrder") } ?: -1) + 1
            store.api.request("POST", "/admin/restaurants/$restaurantId/images", JSONObject().put("imagePath", uploaded.getString("imagePath"))
                .put("altText", "Món ăn tại ${form["name"]}").put("sortOrder", order))
        }
    }
    var removeImage by remember { mutableStateOf<String?>(null) }
    var editImage by remember { mutableStateOf<JSONObject?>(null) }
    if (loading) { Box(Modifier.padding(edge)) { LoadingContent("Đang tải thông tin quán…", showSkeleton = false) }; return }
    if (!ready) { Box(Modifier.padding(edge)) { ErrorContent(error ?: "Không tải được thông tin quán.") { retry++ } }; return }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = edge, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(if (suggestionId != null) "Duyệt quán đề xuất" else if (restaurantId == null) "Thêm địa chỉ mới" else "Cập nhật quán ăn", style = MaterialTheme.typography.titleLarge)
        suggestionNote?.let {
            Column(
                Modifier
                    .fillMaxWidth()
                    .popSurface(C.WarningSoft)
                    .padding(14.dp)
            ) {
                Text("Ghi chú của người gửi\n$it", color = C.OnWarningSoft)
            }
        }
        if (error != null) InlineStatusBanner(error!!)
        val fields = listOf("name" to "Tên quán", "slug" to "Slug không dấu", "description" to "Giới thiệu", "address" to "Địa chỉ", "city" to "Thành phố", "district" to "Khu vực", "minPrice" to "Giá thấp nhất (đ)", "maxPrice" to "Giá cao nhất (đ)", "latitude" to "Vĩ độ (để trống nếu chưa xác minh)", "longitude" to "Kinh độ (để trống nếu chưa xác minh)", "openingHours" to "Giờ mở cửa")
        fields.forEach { (key, label) ->
            OutlinedTextField(form[key].orEmpty(), { value -> form = form + (key to value.take(if (key == "description") 10000 else 255)) }, Modifier.fillMaxWidth(), label = { Text(label) },
                minLines = if (key == "description") 3 else 1, singleLine = key != "description",
                keyboardOptions = KeyboardOptions(keyboardType = if (key in listOf("minPrice", "maxPrice", "latitude", "longitude")) KeyboardType.Decimal else KeyboardType.Text),
                shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
        }
        Text("Danh mục chính", style = MaterialTheme.typography.titleSmall)
        CategoryChips(store.categoryRecords.map { it.name }, selectedCategory) { name -> selectedCategory = name; form = form + ("categoryId" to store.categoryRecords.first { it.name == name }.id) }
        OutlinedTextField(form["tags"].orEmpty(), { form = form + ("tags" to it.take(600)) }, Modifier.fillMaxWidth(), label = { Text("Nhãn, ngăn cách bằng dấu phẩy") }, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
        OutlinedTextField(form["sourceUrl"].orEmpty(), { form = form + ("sourceUrl" to it.take(1024)) }, Modifier.fillMaxWidth(), label = { Text("Trang nguồn thông tin") }, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
        ToggleLine("Giá đã được xác minh", verified) { verified = it }
        ToggleLine("Hiển thị quán", active, asSwitch = true) { active = it }
        PrimaryButton(if (suggestionId == null) "Lưu quán ăn" else "Duyệt và lưu quán", Modifier.fillMaxWidth(), enabled = !store.busy) {
            store.perform(onSuccess = { store.refresh(); onDone() }, onError = { error = it }) {
                val body = JSONObject()
                for (key in listOf("name", "slug", "description", "address", "city", "district", "categoryId")) body.put(key, form[key].orEmpty().trim())
                for (key in listOf("minPrice", "maxPrice")) body.put(key, form[key]?.toLongOrNull() ?: throw IllegalArgumentException("Nhập giá bằng số nguyên VND."))
                for (key in listOf("latitude", "longitude")) body.put(key, if (form[key].isNullOrBlank()) JSONObject.NULL else form[key]?.toDoubleOrNull() ?: throw IllegalArgumentException("Tọa độ không hợp lệ."))
                body.put("openingHours", form["openingHours"]?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                body.put("tags", JSONArray(form["tags"].orEmpty().split(',').map { it.trim() }.filter { it.isNotBlank() }))
                body.put("sourceUrl", form["sourceUrl"]?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                body.put("pricesVerified", verified).put("isActive", active)
                val path = when {
                    suggestionId != null -> "/admin/contributions/$suggestionId/publish"
                    restaurantId != null -> "/admin/restaurants/$restaurantId"
                    else -> "/admin/restaurants"
                }
                store.api.request(if (restaurantId == null) "POST" else "PATCH", path, body)
            }
        }
        if (restaurantId != null) {
            HorizontalDivider(color = C.Border)
            Text("Hình ảnh quán", style = MaterialTheme.typography.titleLarge)
            SecondaryButton("Thêm ảnh từ thiết bị", Modifier.fillMaxWidth()) { if (!store.busy) picker.launch("image/*") }
            images.forEach { image ->
                Text(image.optString("altText"), style = MaterialTheme.typography.titleSmall)
                Text("Thứ tự ${image.optInt("sortOrder")} · ${image.optString("credit")}", color = C.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TextAction("Sửa thông tin ảnh", null) { editImage = image }
                    TextAction("Bỏ ảnh", null) { removeImage = image.getString("id") }
                }
            }
        } else Text("Lưu quán trước, sau đó mở Chỉnh sửa để thêm ảnh.", color = C.Muted)
    }
    removeImage?.let { imageId -> PopDialog(onDismissRequest = { removeImage = null }, title = { Text("Bỏ ảnh khỏi quán?") },
        confirmButton = { TextButton({ store.perform(onSuccess = { removeImage = null; imageVersion++ }, onError = { error = it }) { store.api.request("DELETE", "/admin/restaurants/$restaurantId/images/$imageId") } }, enabled = !store.busy) { Text("Bỏ ảnh") } },
        dismissButton = { TextButton({ removeImage = null }) { Text("Hủy") } }) }
    editImage?.let { image ->
        var alt by remember(image) { mutableStateOf(image.optString("altText")) }
        var credit by remember(image) { mutableStateOf(image.nullableString("credit").orEmpty()) }
        var order by remember(image) { mutableStateOf(image.optInt("sortOrder").toString()) }
        var formError by remember(image) { mutableStateOf<String?>(null) }
        PopDialog(onDismissRequest = { editImage = null }, title = { Text("Thông tin ảnh") },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(alt, { alt = it.take(255) }, label = { Text("Mô tả ảnh") }, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                OutlinedTextField(credit, { credit = it.take(150) }, label = { Text("Nguồn ảnh") }, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                OutlinedTextField(order, { order = it.take(5) }, label = { Text("Thứ tự ảnh") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
                if (formError != null) Text(formError!!, color = C.Error)
            } }, confirmButton = { TextButton({ store.perform(onSuccess = { editImage = null; imageVersion++ }, onError = { formError = it }) {
                store.api.request("PATCH", "/admin/restaurants/$restaurantId/images/${image.getString("id")}", JSONObject().put("altText", alt.trim())
                    .put("credit", credit.trim().takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                    .put("sortOrder", order.toIntOrNull() ?: throw IllegalArgumentException("Thứ tự ảnh cần số nguyên.")))
            } }, enabled = !store.busy) { Text("Lưu ảnh") } }, dismissButton = { TextButton({ editImage = null }) { Text("Hủy") } })
    }
}
