# Tọa độ quán và bản đồ OSM

## Nguồn dữ liệu ngày 29/10/2026

| Quán/địa chỉ trong database | Vĩ độ | Kinh độ | Nguồn tọa độ |
| --- | --- | --- | --- |
| Mì Quảng Bà Mua, 19–21 Trần Bình Trọng | 16.0660130 | 108.2188160 | [Foody, đúng chi nhánh](https://www.foody.vn/da-nang/mi-quang-ba-mua-tran-binh-trong), meta place:location và dữ liệu Latitude/Longtitude |
| Bánh xèo Bà Dưỡng, K280/23 Hoàng Diệu | 16.0588034 | 108.2160349 | [OpenStreetMap node 4541527689](https://www.openstreetmap.org/node/4541527689), tra bằng Nominatim; địa chỉ trả về khớp số 23, kiệt 280 |
| Bún chả cá 109, Nguyễn Chí Thanh | 16.0743887 | 108.2207958 | [OpenStreetMap node 5484764821](https://www.openstreetmap.org/node/5484764821), tra bằng Nominatim; tên và đường khớp |

Đây là tọa độ tham khảo từ nguồn công khai, chưa khảo sát thực địa; không xác nhận quán đang hoạt động hay xác minh giá/giờ mở cửa. Bản ghi OSM Bà Mua tìm được ở Hồ Nghinh là chi nhánh khác nên không được dùng cho quán tại Trần Bình Trọng.

## Cập nhật database hiện có

```powershell
cd D:\FoodieGo\backend
npm.cmd run migrate:coordinates
```

Script chạy trong transaction, lưu dữ liệu cũ vào `backend/backups/coordinates-*.json`, chỉ điền khi slug/địa chỉ vẫn khớp và cả hai tọa độ đang NULL. Tọa độ admin đã nhập được giữ lại. SQL: `database/06_restaurant_coordinates.sql`. Chạy lại không thay các tọa độ đã có; không chạy lại schema hoặc seed.

## Bản đồ trong app

`ui/components/map/OsmRestaurantMap.kt` dùng MapLibre Native 13.7.1 bản OpenGL ES và tile raster HTTPS của OpenStreetMap. Chọn OpenGL ES vì emulator hiện tại không khởi tạo được Vulkan. Không dùng Google Cloud, API key hay billing. Ghim cam mở chi tiết quán; ghim xanh là vị trí GPS. Không cấp quyền GPS vẫn xem được quán theo khu vực. Dữ liệu quán luôn lấy từ MySQL qua API, không tự lấy danh sách quán từ OSM.

Tile có HTTP cache 50 MB, giữ header cache của server; User-Agent nhận diện FoodieGo. Có ghi công và liên kết OpenStreetMap rõ ràng. Chỉ tải tile của bản đồ đang xem; không có tải trước, tải hàng loạt hoặc tải ngoại tuyến. Máy chủ cộng đồng không có cam kết hoạt động; dùng phải tuân theo [Tile Usage Policy](https://operations.osmfoundation.org/policies/tiles/). Không được xem đây là dịch vụ miễn phí không giới hạn.

Nếu vẫn không tìm thấy quán: kiểm tra tọa độ GPS hiển thị trên màn hình. Android Emulator có thể đang ở Mỹ. Trong cửa sổ emulator, mở Extended controls (…) → Location, nhập latitude `16.0678`, longitude `108.2208`, bấm Set location; sau đó bấm Vị trí của tôi trong app. Đây là vị trí mô phỏng trung tâm Đà Nẵng dành cho demo, không thay vị trí thực trên điện thoại.

Sau khi cập nhật tọa độ, dùng Đồng bộ dữ liệu ở Cá nhân hoặc mở lại app để tải dữ liệu mới.

## Kết quả kiểm tra ngày 29/10/2026

- Đã cập nhật 3 dòng trong database `foodiego`; có bản sao trước thay đổi trong `backend/backups/`.
- API nearby với tâm `16.0678, 108.2208`, bán kính 2 km trả Mì Quảng Bà Mua (0,29 km), Bún chả cá 109 (0,73 km), Bánh xèo Bà Dưỡng (1,12 km); `missingCoordinates=0`.
- APK build thành công, 9 unit test đạt; mã UI test biên dịch thành công.
- Kiểm tra thủ công trên emulator: nền tile OSM tải được, 3 ghim quán hiển thị, chạm ghim Mì Quảng mở đúng chi tiết, quay lại màn bản đồ được; GPS mô phỏng tại trung tâm Đà Nẵng hiển thị ghim xanh cùng tọa độ đúng.
- Chưa chạy lại toàn bộ bộ UI integration dùng database thử riêng.
