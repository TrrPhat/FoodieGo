# Hướng dẫn MySQL và dữ liệu quán FoodieGo

Bộ SQL khởi tạo cho MySQL 8.0.16 trở lên. Thiết kế bám mô hình FoodieGo hiện tại, gồm 8 bảng. Các file này mới được chuẩn bị trong project, chưa được import vào server của bạn và chưa làm app Android chuyển sang dùng MySQL.

## 1. Chọn đúng server

Máy hiện có:

- MySQL Community Server/client 8.0.46, dịch vụ `MySQL80`; khi kiểm tra dịch vụ đang dừng.
- MySQL Workbench 8.0: công cụ giao diện quản lý cơ sở dữ liệu, không phải server.
- XAMPP: chương trình có tên `mysql.exe` nhưng là MariaDB 10.4.32.

Với đề cương yêu cầu MySQL, dùng MySQL Server 8.0 và Workbench. Không cần bật MySQL trong XAMPP nếu đang dùng MySQL80. Nếu hai server cùng dùng một cổng thì chỉ khởi động server bạn chọn.

Mở Windows Services, tìm `MySQL80` và chọn Start. Sau đó mở Workbench, dùng connection MySQL của bạn. Nếu chưa có connection, tạo connection với hostname `127.0.0.1`, port theo cấu hình server (thường `3306`) và tài khoản MySQL bạn đã tạo khi cài. Nhập mật khẩu của bạn trong Workbench.

Chạy câu này trước:

```sql
SELECT VERSION() AS server_version, @@port AS server_port;
```

Kết quả giúp xác nhận server thực tế, thay vì suy ra từ tên phần mềm. Nếu có chữ MariaDB, bạn đang kết nối vào server của XAMPP.

## 2. Hiểu tám bảng

| Bảng | Mục đích | Quy tắc chính |
| --- | --- | --- |
| `users` | Tên, email, mật khẩu băm, vai trò | Email không trùng; mặc định USER |
| `categories` | Danh mục chính của quán | Tên và slug không trùng |
| `restaurants` | Thông tin quán, khu vực, khoảng giá, tọa độ | Một danh mục chính; giá thấp nhất không vượt giá cao nhất |
| `restaurant_images` | Nhiều ảnh của một quán | Ảnh có sort_order nhỏ nhất là ảnh bìa |
| `reviews` | Đánh giá của người dùng cho quán | 1–5 sao; một đánh giá cho mỗi cặp người dùng/quán |
| `comments` | Bình luận dưới đánh giá | Có người viết và đánh giá cha |
| `favorites` | Các quán một người dùng đã lưu | Cặp user_id/restaurant_id không trùng |
| `user_preferences` | Các danh mục một người dùng yêu thích | Cặp user_id/category_id không trùng |

`PRIMARY KEY` là khóa xác định duy nhất một bản ghi. `FOREIGN KEY` nối một bản ghi tới bản ghi của bảng khác. Ví dụ, `restaurants.category_id` phải trỏ tới một `categories.id` có thật. `UNIQUE` ngăn dữ liệu trùng; `CHECK` kiểm tra các điều kiện như số sao và khoảng giá.

```mermaid
erDiagram
    categories ||--o{ restaurants : "danh mục chính"
    restaurants ||--o{ restaurant_images : "có ảnh"
    users ||--o{ reviews : "viết"
    restaurants ||--o{ reviews : "được đánh giá"
    reviews ||--o{ comments : "có bình luận"
    users ||--o{ comments : "viết"
    users ||--o{ favorites : "lưu"
    restaurants ||--o{ favorites : "được lưu"
    users ||--o{ user_preferences : "chọn gu ăn"
    categories ||--o{ user_preferences : "được chọn"
```

Thiết kế một danh mục chính mỗi quán để khớp app hiện có. Nếu sau này bổ sung thực đơn và quay món ăn, thêm bảng món ăn liên kết với quán; chưa cần thiết kế toàn bộ thực đơn ở bước này.

## 3. Tạo database và bảng

Trong Workbench, chọn **File → Open SQL Script**, mở:

```text
D:\FoodieGo\database\01_schema.sql
```

Đọc nội dung rồi chạy toàn bộ script bằng nút Execute. File tạo database `foodiego` và tám bảng, dùng `utf8mb4` cho nội dung tiếng Việt và InnoDB cho khóa ngoại.

Đây là script khởi tạo một lần cho database mới. Nếu đã có database `foodiego`, đừng xóa nó để chạy lại; kiểm tra dữ liệu có sẵn trước. Nếu cần dùng tên database khác, sửa đồng nhất tên trong các file SQL trước khi chạy.

Các file không chứa lệnh DROP hoặc TRUNCATE. DDL không được bao bọc trong một transaction có thể rollback toàn bộ; nếu bị lỗi giữa chừng, hãy đọc lỗi và kiểm tra bảng đã tạo trước khi chạy tiếp.

## 4. Nhập ba quán mẫu

Mở và chạy một lần:

```text
D:\FoodieGo\database\02_seed.sql
```

File nhập 4 danh mục, 3 quán và 3 bản ghi ảnh từ app hiện có:

- Mì Quảng Bà Mua.
- Bánh xèo Bà Dưỡng.
- Bún chả cá 109.

Giá là giá minh họa của prototype, nên `prices_verified = 0`. Tọa độ và giờ mở cửa chưa được xác minh nên giữ `NULL`. Không tạo đánh giá giả hay tài khoản có mật khẩu mẫu trong SQL. Bảng users sẽ được điền khi xây API đăng ký với cơ chế băm mật khẩu ở backend.

Không chạy lại seed trên database đã có dữ liệu: slug/id trùng sẽ báo lỗi. Nếu có lỗi khi nhập, chạy `ROLLBACK;` trong cùng phiên để hủy các thay đổi chưa commit, xem lỗi rồi kiểm tra dữ liệu trước khi thử lại.

## 5. Kiểm tra kết quả

Mở và chạy:

```text
D:\FoodieGo\database\03_verify.sql
```

Kết quả mong đợi ngay sau khi nhập:

| Mục | Số lượng |
| --- | --- |
| Bảng | 8 |
| Danh mục | 4 |
| Quán | 3 |
| Ảnh | 3 |
| Người dùng | 0 |
| Đánh giá | 0 |

Tên tiếng Việt phải hiển thị đúng dấu. Seed gốc để latitude/longitude NULL. Để bổ sung tọa độ tham khảo của ba quán vào database đã có, chạy `npm.cmd run migrate:coordinates` trong `backend`; xem [nguồn và cách cập nhật](../docs/restaurant-coordinates.md). Có thể mở cây Schemas → foodiego → Tables để xem từng bảng; bấm Refresh nếu chưa xuất hiện.

`04_example_queries.sql` có các truy vấn chỉ đọc: danh sách quán, ảnh bìa, điểm đánh giá, lọc giá/khu vực, chi tiết, quán đã lưu và quán đã có tọa độ.

## 6. Thu thập dữ liệu quán thật

Dùng `restaurant-data-template.csv` làm phiếu thu thập dữ liệu; file đã có ba dòng mẫu. Đây chưa phải file có thể import trực tiếp vào bảng restaurants bằng wizard, vì `category_slug` cần được tra thành category_id và ảnh được nhập vào bảng riêng.

Mỗi quán cần tối thiểu:

1. **Slug:** mã ổn định không dấu, ví dụ `mi-quang`. Không đổi chỉ vì sửa tên hiển thị.
2. **Tên quán và danh mục chính:** category_slug phải có trong categories.
3. **Địa chỉ, thành phố và khu vực:** kiểm tra đúng chi nhánh, ghi thống nhất tên khu vực để bộ lọc hoạt động.
4. **Khoảng giá/người:** nhập số thuần VND, ví dụ 35000; không nhập chuỗi `35k`. Chỉ đánh dấu prices_verified = 1 sau khi kiểm tra nguồn giá.
5. **Tọa độ:** lấy từ vị trí quán đã đối chiếu trên bản đồ, ghi cả vĩ độ và kinh độ. Chưa xác minh thì để trống trong CSV và NULL trong SQL; không dùng 0,0 để thay dữ liệu thiếu.
6. **Ảnh và nguồn:** ghi đường dẫn ảnh tương đối, người/đơn vị cung cấp và trang nguồn.
7. **Giờ mở cửa:** chỉ điền khi có thông tin đã kiểm tra.

Nên bổ sung quán ở nhiều khu vực, loại món và mức giá để kiểm thử các bộ lọc. Có thể bắt đầu với khoảng 10–15 quán được kiểm tra thông tin, thay vì thêm nhiều dòng không đủ dữ liệu.

## 7. Cách lưu giá, ảnh và điểm đánh giá

- `min_price` và `max_price` hiện là khoảng giá ước tính/người của quán. Không dùng hai cột này để khẳng định một món cụ thể có giá dưới 30.000đ.
- Ảnh nằm trong file storage hoặc thư mục uploads của backend. MySQL chỉ lưu `image_path`, không lưu số R.drawable của Android hay ảnh dưới dạng base64.
- Ví dụ đường dẫn `restaurants/mi-quang.jpg` sẽ được backend ghép với địa chỉ phục vụ ảnh khi xây API. Hiện chưa có backend để phục vụ URL đó.
- Điểm trung bình và số lượt đánh giá được tính từ reviews đang hiển thị; không nhập cứng điểm 4.8 hoặc 5.0 cho quán chưa có đánh giá.
- Không JOIN thẳng nhiều ảnh với nhiều reviews rồi COUNT reviews, vì có thể đếm lặp. Truy vấn mẫu đã tách riêng phần tổng hợp.

Ảnh mẫu hiện có trong project:

| image_path trong SQL | File hiện có |
| --- | --- |
| restaurants/mi-quang.jpg | app/src/main/res/drawable-nodpi/mi_quang.jpg |
| restaurants/banh-xeo.jpg | app/src/main/res/drawable-nodpi/banh_xeo.jpg |
| restaurants/bun-cha-ca.webp | app/src/main/res/drawable-nodpi/bun_cha_ca.webp |

## 8. Quy tắc dữ liệu đã đưa vào schema

- Không xóa danh mục đang được quán sử dụng; chuyển quán sang danh mục khác trước.
- Có thể ẩn quán bằng is_active = 0 thay vì xóa vật lý.
- Xóa vật lý quán sẽ xóa ảnh, đánh giá, bình luận liên quan và yêu thích thông qua các quan hệ CASCADE. API quản trị sau này cần xử lý thao tác này rõ ràng.
- Không xóa vật lý tài khoản đang có đánh giá/bình luận; có thể khóa bằng is_active = 0.
- Lưu yêu thích hai lần không tạo hai dòng vì khóa chính gồm user_id và restaurant_id.
- Một người sửa đánh giá cũ thay vì tạo nhiều đánh giá cho cùng quán, khớp logic bản Android.
- Mốc thời gian dùng TIMESTAMP; các script đặt session về UTC. Backend sau này cũng cần thống nhất múi giờ kết nối.
- Cột role chỉ lưu vai trò. API vẫn phải xác thực người gọi và kiểm tra quyền trước thao tác quản trị.

## 9. Bước tiếp theo sau database

Android sẽ gọi API Node.js/Express; API truy cập MySQL. Không cấu hình tài khoản MySQL trực tiếp trong app Android.

API đầu tiên nên làm: lấy danh mục, danh sách quán và chi tiết quán từ database vừa tạo. Tiếp theo mới nối đăng ký/đăng nhập, đánh giá, bình luận, yêu thích, sở thích và quản trị.

Backend hiện đã có các API này. Chạy `npm.cmd run migrate` trong thư mục backend để bổ sung bảng thứ 9 `auth_sessions` cho phiên đăng nhập. File `05_sessions.sql` chỉ thêm bảng, không chạy lại schema/seed cũ. Database thật đã kiểm tra là MariaDB 10.4.32 của XAMPP; các truy vấn backend và migration đã được kiểm tra trên server này. Xem `backend/README.md` để chạy server và kiểm thử.

Giữ slug của ba quán mẫu để dễ đối chiếu với id chuỗi hiện tại trong Android; các quan hệ nội bộ MySQL dùng khóa số id.

## Tài liệu tham khảo

- [MySQL CREATE TABLE](https://dev.mysql.com/doc/refman/8.0/en/create-table.html)
- [MySQL foreign keys](https://dev.mysql.com/doc/refman/8.0/en/create-table-foreign-keys.html)
- [MySQL CHECK constraints](https://dev.mysql.com/doc/refman/8.0/en/create-table-check-constraints.html)
- [MySQL utf8mb4](https://dev.mysql.com/doc/refman/8.0/en/charset-unicode-utf8mb4.html)
