package com.app.foodiego.ui.screens.community

import com.app.foodiego.ui.components.common.CategoryChips
import com.app.foodiego.ui.components.common.EmptyState
import com.app.foodiego.ui.components.common.ErrorContent
import com.app.foodiego.ui.components.common.Glyph
import com.app.foodiego.ui.components.common.LoadingContent
import com.app.foodiego.ui.components.common.MainEffect
import com.app.foodiego.ui.components.common.PrimaryButton
import com.app.foodiego.ui.components.common.Tag
import com.app.foodiego.ui.components.common.foodieTextFieldColors

import androidx.compose.ui.text.style.TextOverflow
import com.app.foodiego.ui.components.mascot.ChefPinMascot
import com.app.foodiego.ui.theme.rememberAdaptiveMetrics
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.components.common.popSurface
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.app.foodiego.data.remote.encoded
import com.app.foodiego.data.remote.nullableString
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.viewmodel.FoodieStore
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

private val reportFields = linkedMapOf(
    "address" to "Địa chỉ hoặc vị trí", "hours" to "Giờ mở cửa", "price" to "Khoảng giá",
    "closed" to "Quán đã đóng cửa", "other" to "Thông tin khác"
)

@Composable
fun ContributionForm(slug: String?, store: FoodieStore, onSent: () -> Unit, onError: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var district by rememberSaveable { mutableStateOf(store.district.takeUnless { it == "Đà Nẵng" }.orEmpty()) }
    var field by rememberSaveable { mutableStateOf("address") }
    var note by rememberSaveable { mutableStateOf("") }
    if (slug == null) {
        Text("Đề xuất địa điểm ăn uống tại Đà Nẵng. Quán sẽ được kiểm tra trước khi xuất hiện.", color = C.Muted)
        OutlinedTextField(name, { name = it.take(150) }, Modifier.fillMaxWidth(), label = { Text("Tên quán") }, singleLine = true, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
        OutlinedTextField(address, { address = it.take(255) }, Modifier.fillMaxWidth(), label = { Text("Địa chỉ") }, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
        OutlinedTextField(district, { district = it.take(100) }, Modifier.fillMaxWidth(), label = { Text("Khu vực") }, singleLine = true, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
    } else {
        Text("Bạn thấy thông tin nào cần cập nhật?", color = C.Muted)
        CategoryChips(reportFields.values.toList(), reportFields.getValue(field)) { label ->
            field = reportFields.entries.first { it.value == label }.key
        }
    }
    OutlinedTextField(note, { note = it.take(1000) }, Modifier.fillMaxWidth(),
        label = { Text(if (slug == null) "Ghi chú (không bắt buộc)" else "Thông tin cần sửa") },
        placeholder = { Text(if (slug == null) "Giờ mở cửa, khoảng giá hoặc vị trí bản đồ" else "Cho biết thông tin đúng hoặc cách kiểm tra") },
        minLines = 2, shape = RoundedCornerShape(FoodieRadii.control), colors = foodieTextFieldColors())
    val ready = if (slug == null) name.trim().length >= 2 && address.trim().length >= 8 && district.trim().length >= 2 else note.trim().length >= 5
    PrimaryButton("Gửi để xem xét", Modifier.fillMaxWidth(), enabled = ready && !store.busy) {
        store.perform(onSuccess = onSent, onError = onError) {
            val body = JSONObject().put("note", note.trim())
            if (slug == null) {
                body.put("name", name.trim()).put("address", address.trim()).put("district", district.trim())
                store.api.request("POST", "/me/contributions", body)
            } else {
                store.api.request("POST", "/restaurants/${encoded(slug)}/reports", body.put("field", field))
            }
            store.contributionVersion++
        }
    }
}

@Composable
fun ContributionSummary(row: JSONObject) {
    val details = row.getJSONObject("details")
    val suggestion = row.getString("kind") == "suggestion"
    Text(if (suggestion) details.optString("name") else row.nullableString("restaurantName") ?: "Quán đã xóa", style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    Text(if (suggestion) details.optString("address") + " · " + details.optString("district")
        else reportFields[details.optString("field")] ?: "Báo thông tin sai", color = C.Muted)
    details.nullableString("note")?.let { Text(it) }
}

@Composable
fun ContributionsScreen(store: FoodieStore, onSuggest: () -> Unit, onLogin: () -> Unit) {
    val userId = store.profile?.id
    if (userId == null) {
        Box(Modifier.padding(horizontal = rememberAdaptiveMetrics().horizontalPadding, vertical = 12.dp)) {
            EmptyState("Đóng góp cho FoodieGo", "Đăng nhập để gửi đề xuất và theo dõi phản hồi.", "Đăng nhập", Glyph.Pin, onLogin)
        }
        return
    }
    var rows by remember(userId) { mutableStateOf<List<JSONObject>?>(null) }
    var error by remember(userId) { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    MainEffect(userId, store.contributionVersion, retry) {
        error = null
        try { rows = store.api.pages("/me/contributions").distinctBy { it.getString("id") } }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { store.reportFailure(failure); error = failure.message ?: "Không tải được góp ý." }
    }
    LazyColumn(contentPadding = PaddingValues(horizontal = rememberAdaptiveMetrics().horizontalPadding, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                ChefPinMascot(size = 84.dp, description = "Bếp Pin")
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Góc đóng góp", style = MaterialTheme.typography.headlineSmall, color = C.Ink)
                    Text("Mỗi cập nhật giúp bản đồ ngon hơn cho cả cộng đồng.", style = MaterialTheme.typography.bodyMedium, color = C.InkSecondary)
                    rows?.takeIf { it.isNotEmpty() }?.let { Text("Bạn đã gửi ${it.size} góp ý", style = MaterialTheme.typography.labelLarge, color = C.Ink) }
                }
            }
        }
        item { PrimaryButton("Đề xuất quán mới", Modifier.fillMaxWidth().padding(end = 4.dp), onClick = onSuggest) }
        when {
            error != null -> item { ErrorContent(error!!) { retry++ } }
            rows == null -> item { LoadingContent("Đang tải đóng góp…", showSkeleton = false) }
            rows.orEmpty().isEmpty() -> item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .popSurface(C.SurfaceVariant)
                        .padding(20.dp)
                ) {
                    Text("Bạn chưa gửi đề xuất hoặc báo sai.", color = C.Muted)
                }
            }
            else -> items(rows.orEmpty(), key = { it.getString("id") }) { row ->
                val status = row.optString("status")
                Column(
                    Modifier
                        .fillMaxWidth()
                        .popSurface(C.Surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Tag(
                        text = when (status) {
                            "accepted" -> if (row.optString("kind") == "suggestion") "Đã duyệt" else "Đã xử lý"
                            "rejected" -> "Không được duyệt"
                            else -> "Chờ xem xét"
                        },
                        containerColor = when (status) {
                            "accepted" -> C.SuccessSoft
                            "rejected" -> C.ErrorSoft
                            else -> C.WarningSoft
                        },
                        contentColor = when (status) {
                            "accepted" -> C.OnSuccessSoft
                            "rejected" -> C.OnErrorSoft
                            else -> C.OnWarningSoft
                        }
                    )
                    ContributionSummary(row)
                }
            }
        }
    }
}
