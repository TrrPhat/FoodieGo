# Nhập danh sách quán của FoodieGo

Đã chuẩn hóa file `D:\Bot\ket_qua\danh_sach_quan.csv` gồm **195 dòng**, đủ trường gốc. File nguồn không bị sửa. Chưa nhập vào database chính.

## File dùng để nhập

**`import_quan_foodiego.sql`** là file SQL hoàn chỉnh dành cho database `foodiego` đã có cấu trúc FoodieGo.

1. Bật MySQL trong XAMPP và mở phpMyAdmin.
2. Chọn database **foodiego**.
3. Chọn **Import / Nhập** → chọn file `D:\FoodieGo\database\imports\danh-sach-quan\import_quan_foodiego.sql`.
4. Chọn định dạng SQL, mã hóa UTF-8 và bấm **Go / Thực hiện**.
5. Khi xong, kết quả kiểm tra cần có `csv_rows=195`, `linked_rows=195`, `unresolved_rows=0`. Ở database hiện tại có ba quán gốc, lần đầu sẽ có `inserted_restaurants=194` và tổng 197 quán. Chạy lại sẽ thêm 0 quán.
6. Trong app chọn **Cá nhân → Đồng bộ dữ liệu**, hoặc mở lại app. Backend cần đang chạy.

Không chạy lại `01_schema.sql` hay `02_seed.sql`. File này không có DROP DATABASE, TRUNCATE hay DELETE; DROP TEMPORARY TABLE chỉ dọn bảng tạm của phiên nhập.

## File SQL làm gì?

- Giữ các danh mục đang có và thêm Bún bò Huế, Bánh mì, Món chay. Mì Quảng dùng `mi-quang`; Bún chả cá dùng danh mục `bun-ca` hiện có, không tạo danh mục trùng Bún cá.
- Chuẩn hóa khoảng trắng, Unicode NFC và bỏ tiền tố Quận/Huyện khỏi khu vực để khớp dữ liệu FoodieGo.
- Tạo slug ổn định từ URL kèm dấu nhận diện nguồn; không gán cứng ID quán hoặc danh mục.
- Thêm quán đang hiển thị với mô tả từ dữ liệu nguồn, nhãn **Giá ước tính** và **Chưa xác minh thực đơn**.
- Không cập nhật đè quán đã nhận diện. Bản ghi Bún chả cá 109 được đối chiếu cả tên/địa chỉ trước khi ghép với `bun-cha-ca`; ảnh, giá, tọa độ, đánh giá và yêu thích cũ được giữ.
- Tạo thêm duy nhất bảng `restaurant_import_sources` để giữ toàn bộ dữ liệu CSV gốc: tên/địa chỉ, phân loại nguồn, từ khóa tìm kiếm, cả link Foody và ShopeeFood, thời điểm thu thập, trạng thái xác minh. Bảng này cũng giữ ghi chú cần duyệt và cách ước tính giá; liên kết bằng restaurant_id.
- Nếu có xung đột không tự ghép được, kết quả cuối sẽ liệt kê dòng chưa xử lý để kiểm tra. Không lấy ID của quán khác để bỏ qua xung đột.

## Giá đã điền theo yêu cầu

Các khoảng sau là **ước tính bằng quy tắc theo loại món cho một người**, không được tra hoặc xác nhận từ thực đơn từng quán:

| Loại món | Khoảng giá ước tính |
| --- | --- |
| Mì Quảng | 30.000–60.000đ |
| Bún chả cá | 25.000–50.000đ |
| Bún bò Huế | 30.000–60.000đ |
| Bánh mì | 15.000–35.000đ |
| Món chay | 25.000–60.000đ |

Quán mới có `prices_verified=0`. Giá hiện có của quán cũ được giữ nguyên. Sửa lại giá trong Không gian quản trị khi có thực đơn thật.

## Những trường còn thiếu và cần duyệt

- Ảnh: không tạo dòng trong `restaurant_images`, không dùng ảnh món khác làm ảnh thật; app hiện “Chưa có ảnh”. Quán cũ giữ ảnh cũ.
- Tọa độ và giờ mở cửa: để NULL. Quán mới hiện trong Khám phá/tìm kiếm nhưng chưa có ghim hoặc kết quả GPS; chỉ các quán có tọa độ mới được tìm theo bán kính.
- Điểm đánh giá: không tạo đánh giá giả; điểm được tính từ review thực trong FoodieGo.
- Dữ liệu nguồn chỉ khớp từ khóa tìm kiếm, chưa xác nhận thực đơn hay quán đang hoạt động.
- Dòng CSV 6: tên là Bánh mì O Linh nhưng tìm kiếm ra nhóm Bún chả cá; phân loại Bánh mì theo tên và đánh dấu cần duyệt. Địa chỉ nguồn ghi “Vĩnh Tuế”, tên/link ghi “Vĩnh Tế”; giữ nguyên nguồn để kiểm tra, không tự sửa địa chỉ.
- Dòng 193: Tịnh Hiên ghi Ẩm thực chay; chuyển danh mục Món chay để duyệt, chưa khẳng định có bún bò Huế.
- Dòng 120 là Shop Online; địa chỉ chưa được xem là nơi tiếp khách đã xác minh.
- 9 dòng không có link ShopeeFood trong nguồn; giữ trống, không tự tạo link.
- CSV có Cẩm Lệ, Liên Chiểu và Hòa Vang. Quán vẫn hiện khi chọn toàn Đà Nẵng; danh sách chọn khu vực trong Android hiện chưa có đủ ba khu vực này.

## File kèm theo

- `danh_sach_quan_chuan_hoa.csv`: bản dễ mở bằng Excel, gồm thông tin nhập, giá ước tính, trường còn trống và ghi chú.
- `bao_cao_chuan_hoa.json`: thống kê, các dòng cần duyệt và tất cả bản ghi gốc.
- `verification.json`: kết quả chạy thử SQL trên MariaDB/XAMPP riêng biệt: 194 quán mới + 1 quán ghép cũ, giữ nguyên ba quán gốc và dữ liệu nguồn, chạy lại không thay dữ liệu hoặc tạo trùng.

Tạo lại bộ file:

```powershell
cd D:\FoodieGo
python scripts\prepare-restaurant-import.py 'D:\Bot\ket_qua\danh_sach_quan.csv'
```

Kiểm tra bằng database thử tự tạo và tự dọn, không nhập vào database chính:

```powershell
cd D:\FoodieGo\backend
node scripts\verify-restaurant-import.js
```

Kết quả đã xác nhận trên MariaDB 10.4 của XAMPP; chưa chạy lại trên Oracle MySQL 8.
