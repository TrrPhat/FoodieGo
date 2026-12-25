# FoodieGo UI v6 — "Gánh Phố"

Giao diện lấy từ biển hiệu vẽ tay của quán vỉa hè Đà Nẵng: sơn vàng nghệ, đỏ ớt, xanh ghế nhựa, nét cọ nâu dày và khối gỗ đóng nổi. Mỗi màn phải nhận ra được là FoodieGo khi che mất logo.

## Ba dấu hiệu nhận diện

1. **Khối biển hiệu** (`PopBlock.kt`): viền nâu `2dp` và bóng cứng lệch `4dp`, không làm mờ. Khối bấm được có bóng và lún xuống khi nhấn; khối chỉ để đọc nằm phẳng. Không dùng `shadowElevation`, không gradient trang trí.
2. **Mái bạt** (`AwningEdge`): riềm sọc đỏ và kem ở đầu trang Khám phá và màn chào.
3. **Bếp Pin rao hàng** (`ChefPinMascot`, `SpeechBubble`): linh vật nói một câu ngắn ở nơi người dùng cần quyết định.

## Màu (`Color.kt`)

| Vai trò | Sáng | Tối |
| --- | --- | --- |
| `Background` | `#FFF4D6` giấy gạo | `#24140E` cà phê rang |
| `Surface` / `SurfaceVariant` | `#FFFFFF` / `#FFE9B8` | `#3A241A` / `#4C3125` |
| `Outline` | `#3A1F14` | `#B98A6B` |
| `Ink` / `InkSecondary` / `Muted` | `#3A1F14` / `#5E3A2A` / `#74492F` | `#FFF1D0` / `#EBD3B4` / `#D9B79C` |
| `Primary` đỏ ớt | `#BF2E1C` | `#FF8A6B` |
| `Secondary` xanh rau | `#2F6B2A` | `#A9CF6E` |
| `Blue` ghế nhựa | `#1B5FAA` | `#8CC4E8` |
| `Error` củ dền | `#A3123F` | `#FF9BB0` |

**Màu sơn `Paint*`** (vàng `#FFC93C`, xanh `#8CC4E8`, lá `#A9CF6E`, hồng `#F3A5A0`, kem `#FFF4D6`) giữ nguyên ở cả hai chế độ và luôn đi với chữ `PaintInk #3A1F14`. Vàng là màu tô, không dùng làm chữ trên nền sáng.

`FoodieContrastTest` kiểm tra mọi cặp chữ/nền đạt WCAG AA `4.5:1`, viền và biểu tượng đạt `3:1`, ở cả hai chế độ. Thêm cặp màu mới thì thêm vào test này.

## Chữ (`Type.kt`)

- **Quicksand Bold** cho tiêu đề và số lớn, **Plus Jakarta Sans** cho phần đọc. Cả hai nằm sẵn trong `res/font`.
- `tabularNumbers()` chỉ dùng cho giá, điểm, khoảng cách và bộ đếm.

## Hình khối và lề (`AdaptiveLayout.kt`)

- Bo góc: `compact 10`, `control 14`, `card 18`, `hero 24`.
- Nét: `chip 1.5`, `card 2`. Bóng: `drop 4`, `dropSmall 3`. Bóng vẽ ngoài khung, nên khối nổi cần `padding(end = 4.dp)`.
- Lề ngang `14 / 16 / 20 / 28dp` theo bề rộng máy. Hàng chip cuộn ngang dùng `bleedHorizontally` để chạy tới mép màn hình.
- Lưới quán 2 cột, về 1 cột khi máy dưới `330dp` hoặc cỡ chữ từ `1.35x`.

## Từng màn

- **Khám phá:** lời rao, tìm kiếm, bảng vòng quay vàng, tâm trạng, danh mục, một thẻ lớn rồi lưới quán. Thẻ lớn ưu tiên quán có ảnh và chưa đóng cửa; khi chọn tâm trạng thì giữ thứ hạng của tâm trạng và nói rõ lý do.
- **Vòng quay** (`RouletteSheet.kt`): bánh xe hội chợ có đèn; kết quả vẫn do server chọn.
- **Lộ trình:** bộ ghép ưu tiên quán có tọa độ để vẽ được đường đi và tránh lặp món. Không đủ tọa độ thì ghi "Chưa rõ", không ghi 0 km.
- **Bản đồ** (`OsmRestaurantMap.kt`): bản đồ tràn màn, ghim là biển món, danh sách trong bảng kéo. Giữ nguyên nguồn OSM, gom cụm và camera; chế độ tối chỉ giảm sáng lớp raster.
- **Chi tiết:** ảnh của quán hoặc ảnh minh họa món kèm tác giả, bảng thông tin, nút Check-in cố định ở đáy. Lỗi đánh giá không làm mất thông tin quán.
- **Cộng đồng:** bảng ghim giấy nhớ, đọc đánh giá của tối đa 8 quán nhiều chia sẻ nhất qua `FoodieStore.loadReviews`.
- **Hộ chiếu:** album sticker, lịch đóng dấu, thử thách, nhật ký.
- **Đã lưu, Cá nhân, Quản trị, biểu mẫu:** cùng `PopCard`, `PopChip`, `popSurface`.

## Chuyển động (`UxMotion.kt`)

- Lún khi nhấn, `popIn` lần lượt khi mở màn, lưu quán nảy nhẹ, vòng quay và pháo giấy khi có kết quả.
- Mọi hiệu ứng đi qua `areUxAnimationsEnabled()`: tắt hiệu ứng trong hệ thống thì nội dung hiện ngay. Không thêm chuyển động vào trạng thái lỗi hoặc trống.

## Linh vật và sticker

SVG nguồn và PNG `512×512` sinh từ `scripts/generate-mascot-assets.mjs`, lưu ở `docs/assets/mascot/` và `app/src/main/res/drawable-nodpi/`: 7 biến thể Bếp Pin, 14 sticker món. Sticker dùng cho ghim bản đồ, bộ lọc và hộ chiếu.

**Ảnh minh họa món:** quán chưa có ảnh riêng dùng ảnh chụp món ăn giấy phép mở, chọn theo tên quán và loại món (`domain/DishGroup.kt`). Mọi ảnh minh họa đều có nhãn: "Hình minh họa" trên thẻ, "Minh họa" trên ô nhỏ. Trang chi tiết ghi thêm tác giả, giấy phép và liên kết nguồn. Có ảnh thật của quán thì luôn dùng ảnh thật.

## Luật trước khi giao

- Loading, lỗi có nút **Thử lại**, và trống có bước tiếp theo là ba trạng thái tách biệt. Không hiện trống khi còn đang tải.
- Vùng chạm tối thiểu `48dp`.
- Tên quán và địa chỉ dài có giới hạn dòng và dấu ba chấm.
- Thiếu giá, giờ mở cửa hay tọa độ thì nói thẳng là chưa có, không điền số minh họa.
- Chưa tải được không phải là trống: danh sách của tài khoản chỉ hiện trạng thái trống khi đã tải xong; tải lỗi thì hiện lỗi kèm "Thử lại".
- Bộ lọc bị nới (lộ trình thiếu quán trong khu hoặc trong mức giá) thì ghi rõ ngay trong thẻ tóm tắt.
- Hộp thoại dùng `PopDialog`, dòng bật/tắt dùng `ToggleLine` để cả dòng là một vùng chạm và trình đọc màn hình đọc đủ nhãn.
- Nhắc giờ ăn chỉ hiện là đang bật khi Android thật sự cho phép thông báo.
- Màu, bo góc, nét chỉ lấy từ token. Ngoại lệ: nền trình xem ảnh toàn màn hình luôn tối.
