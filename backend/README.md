# FoodieGo API

Backend Node.js + Express cho database FoodieGo (MySQL 8 hoặc MariaDB/XAMPP). Cung cấp danh mục/quán, tài khoản, phiên đăng nhập, sở thích, yêu thích, đánh giá/bình luận, quản trị, upload ảnh, tìm quán gần, gợi ý và Food Roulette.

## Cấu trúc mã nguồn

```text
backend/src/
├── server.js                  # Điểm khởi chạy
├── app.js                     # Ghép route, header bảo mật, xử lý lỗi
├── config/                    # Đọc .env, tạo kết nối database
├── routes/                    # Nhận request, kiểm tra đầu vào, trả JSON
├── middleware/                # Chặn khi chưa đăng nhập hoặc không phải admin
├── repositories/              # Truy vấn SQL
├── services/                  # Gửi email, quy tắc tâm trạng
└── utils/                     # Kiểm tra dữ liệu, băm mật khẩu, token
```

Luồng xử lý: `routes` → `middleware` → `repositories` → database. Khi thêm API mới: viết route trong `routes/`, câu SQL trong `repositories/`, rồi gắn route vào `app.js`. Một số route (cộng đồng, hộ chiếu) còn chứa SQL trực tiếp.

## Khởi chạy

Máy hiện có Node 24.11.1. Dùng Node >=20.13. Cấu hình database trong `.env` (đã bị loại khỏi Git); `.env.example` là mẫu. Không đưa mật khẩu MySQL vào Android.

```powershell
cd D:\FoodieGo\backend
npm.cmd ci --ignore-scripts
npm.cmd run migrate
npm.cmd run check:db
npm.cmd start
```

`migrate` bổ sung phiên đăng nhập, cộng đồng, bộ sưu tập và bảng nguồn OSM trên database đã có 8 bảng nền từ `../database/01_schema.sql`. Chạy migration trước khi khởi động API mới.

Địa điểm OpenStreetMap là dữ liệu ứng viên riêng trong `osm_places`, nhập từ snapshot có ghi nguồn trong `../database/imports/openstreetmap/`. Chạy `npm.cmd run import:openstreetmap` để nạp lại có tính lặp an toàn. Quán trùng tên/vị trí với FoodieGo được giữ trong bảng nguồn nhưng ẩn khỏi danh sách để tránh trùng. API công khai `GET /api/open-data/openstreetmap.json` cho phép tải phần OSM theo ODbL-1.0; cần ghi công OpenStreetMap khi hiển thị và giữ bản dữ liệu này tách biệt.

- Người dùng theo dõi đề xuất quán và báo sai trong **Cá nhân → Đóng góp của tôi**. Quản trị viên xử lý tại tab **Đóng góp**. Khi duyệt quán mới, thông tin công khai và trạng thái đề xuất được lưu cùng giao dịch.
- Review hỗ trợ một ảnh JPEG tối đa 1 MB. Trường `photo` là Base64 khi thêm hoặc thay ảnh, `null` khi bỏ ảnh. Bỏ qua trường này để giữ ảnh hiện có. API ảnh công khai áp dụng điều kiện hiển thị của review.
- Bộ sưu tập thuộc từng tài khoản và nhóm các quán đã lưu. Bỏ lưu quán sẽ bỏ quán đó khỏi các bộ sưu tập. Xóa bộ sưu tập vẫn giữ quán trong danh sách đã lưu.

Server kiểm tra database và bảng phiên trước khi mở cổng. Cấu hình máy hiện tại: loopback `http://127.0.0.1:3000`, database `foodiego` trên MariaDB 10.4.32 của XAMPP. Giữ XAMPP MySQL hoạt động khi chạy API. Lệnh `npm.cmd run dev` tự nạp lại khi sửa mã.

## Tài khoản và quyền

Đăng ký luôn tạo USER; request không được tự gán role. Mật khẩu được băm có salt bằng scrypt ở backend. API không chấp nhận hash của bản Android demo.

Đăng ký/đăng nhập trả `{data: {user, token, expiresAt}}`. Phiên có hiệu lực 7 ngày. Chỉ hash của token được lưu trong database; gửi token gốc qua header `Authorization: Bearer <token>` khi gọi API riêng tư. Đăng xuất xóa phiên hiện tại. Khóa tài khoản hủy các phiên; mọi request kiểm tra lại vai trò/trạng thái tài khoản từ database.

Ví dụ đăng ký bằng PowerShell (mật khẩu nhập trong terminal, không cần ghi vào file):

```powershell
$taskPassword = Read-Host 'Mật khẩu FoodieGo' -MaskInput
$taskRegister = @{name='Tên của bạn'; email='your-email@example.com'; password=$taskPassword} | ConvertTo-Json
$taskSession = Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:3000/api/auth/register' -ContentType 'application/json; charset=utf-8' -Body ([Text.Encoding]::UTF8.GetBytes($taskRegister))
$taskHeaders = @{Authorization="Bearer $($taskSession.data.token)"}
Invoke-RestMethod 'http://127.0.0.1:3000/api/me' -Headers $taskHeaders
```

Dùng email và mật khẩu của bạn. `Read-Host -MaskInput` cần PowerShell 7; nếu dùng Windows PowerShell 5.1, nhập request bằng Postman thay vì ghi mật khẩu vào script.

Để tạo quản trị viên đầu tiên, đăng ký tài khoản của bạn rồi chạy lệnh cục bộ, chỉ định email cần nâng quyền:

```powershell
npm.cmd run promote:admin -- your-email@example.com --confirm
```

Không có endpoint công khai cấp ADMIN và không có tài khoản admin/mật khẩu mặc định. Chưa tự nâng quyền bất kỳ tài khoản nào trong database chính.

## API công khai

| Method/path (tiền tố /api) | Nội dung |
| --- | --- |
| GET /health | Kết nối database |
| GET /categories | Danh mục |
| GET /restaurants | Danh sách có lọc, sắp xếp, phân trang |
| GET /restaurants/nearby | Quán trong bán kính, gần trước |
| GET /restaurants/:slug | Chi tiết và ảnh |
| GET /restaurants/:slug/reviews | Đánh giá đang hiển thị |
| GET /reviews/:id/comments | Bình luận của đánh giá đang hiển thị |
| GET /discovery/recommendations | Tối đa 2 quán theo quy tắc |
| GET /discovery/roulette | Chọn ngẫu nhiên 1 quán hoặc data=null khi hết kết quả |
| POST /auth/register | JSON {name, email, password} |
| POST /auth/login | JSON {email, password} |

Phân trang danh sách: `page` mặc định 1 và `limit` mặc định 20, tối đa 100. JSON `{data: [...], pagination: {page, limit, total, totalPages}}`. Chi tiết trả `{data: {...}}`.

Bộ lọc quán:

- `q`: tối đa 150 ký tự/8 từ; tìm không dấu trong tên, danh mục, địa chỉ. Các ký tự % và _ được tìm như văn bản, không biến thành SQL wildcard.
- `category`: slug như `mi-quang`. Bỏ tham số khi chọn tất cả.
- `city`, `district`: tên khu vực. Bỏ district khi chọn toàn thành phố.
- `budget`: `all`, `under50` (min_price < 50000), `50to100` (khoảng giá giao với 50000–100000).
- `sort`: `suggested` (thứ tự ID, nhãn “Mặc định”), `rating` (điểm trung bình giảm dần; bằng điểm ưu tiên nhiều đánh giá hơn, sau đó ID tăng dần; quán chưa có đánh giá ở cuối), `price`, `name`. Chỉ tính bài đánh giá đang hiển thị.

Giá là khoảng giá/người. Chưa có mô hình thực đơn/món riêng. Điểm trung bình được tính từ đánh giá hiển thị; chưa có đánh giá thì averageRating=null, reviewCount=0. id trả chuỗi để giữ độ chính xác BIGINT; giá/tọa độ/điểm trả số, cờ trả boolean. URL ảnh tương đối như `/uploads/restaurants/mi-quang.jpg` được ghép với địa chỉ backend.

### Quán gần bạn

Ví dụ: `/api/restaurants/nearby?latitude=16.06&longitude=108.22&radiusKm=5`.

`radiusKm`: 1, 2, 5 hoặc 10; mặc định 5. Cần cả latitude (-90..90) và longitude (-180..180). Có thể kèm bộ lọc và phân trang như trên, nhưng thứ tự luôn theo khoảng cách. Trả distanceKm đường chim bay và meta.missingCoordinates cho các quán chưa có tọa độ trong tập đã lọc.

Ba quán gốc đang có tọa độ NULL; API bỏ qua các quán này thay vì giả tọa độ. Android đã có nút lấy vị trí và gọi nearby, danh sách theo bán kính; bản đồ được mở ngoài app qua Google Maps. Chưa nhúng Google Maps SDK trong app và chưa có tính khoảng cách đường đi trong backend.

### Gợi ý và Roulette

Dùng bộ lọc quán, cộng `mood=comfort|happy|explore|surprise`:

- comfort: ưu tiên Mì Quảng/Bún cá.
- happy: ưu tiên Bánh xèo.
- explore: ưu tiên quán chưa lưu nếu có token tài khoản; khách không đăng nhập chưa có dữ liệu yêu thích để cá nhân hóa.
- surprise: chọn ngẫu nhiên trong tập phù hợp.

Recommendations không có mood và có token sẽ ưu tiên danh mục sở thích đã lưu nếu có quán phù hợp. Không có quán theo sở thích thì giữ tập đã lọc. Roulette có thể thêm `previousSlug` để tránh lặp ngay kết quả trước, nếu còn lựa chọn khác. Hết kết quả theo mood chỉ bỏ điều kiện mood, vẫn giữ nguyên giá, khu vực, loại món, từ khóa. Metadata báo moodFallback và số ứng viên. API chọn quán, không dùng mô hình AI. Hiệu ứng quay nằm ở client.

## API yêu cầu đăng nhập

| Method/path | Body/nội dung |
| --- | --- |
| POST /auth/logout | Thu hồi token hiện tại |
| GET /me | Hồ sơ |
| PATCH /me | {name} |
| GET /me/preferences | Danh mục yêu thích |
| PUT /me/preferences | {categoryIds:["1","2"]}; [] xóa hết lựa chọn |
| GET /me/favorites | Quán đã lưu, phân trang |
| PUT /me/favorites/:slug | Lưu quán, gọi lại không tạo trùng |
| DELETE /me/favorites/:slug | Bỏ lưu |
| GET /me/reviews | Lịch sử đánh giá của tài khoản |
| POST /restaurants/:slug/reviews | {rating:1..5, content:"10–1200 ký tự"}; mỗi người một đánh giá/quán |
| PATCH /reviews/:id | {rating, content}; chỉ tác giả, không tự khôi phục bài bị ẩn |
| DELETE /reviews/:id | Chỉ tác giả; xóa cả bình luận liên quan |
| POST /reviews/:id/comments | {content:"2–500 ký tự"} |
| PATCH /comments/:id | {content}; chỉ tác giả |
| DELETE /comments/:id | Chỉ tác giả |

Các API GET reviews/comments nhận page và limit. Bài bị ẩn không cho khách đọc hoặc thêm bình luận. Các thao tác sửa/xóa bài người khác trả 404.

## API quản trị

Mọi route dưới `/api/admin` yêu cầu token ADMIN, USER bị trả 403.

| Method/path | Body/nội dung |
| --- | --- |
| GET /admin/restaurants | Có cả quán ẩn; page, limit |
| POST /admin/restaurants | Tạo quán |
| PATCH /admin/restaurants/:id | Cập nhật các trường được phép |
| DELETE /admin/restaurants/:id | Ẩn quán (isActive=false), giữ dữ liệu |
| POST /admin/categories | {slug,name} |
| PATCH /admin/categories/:id | {slug,name} |
| DELETE /admin/categories/:id | Chặn nếu còn quán sử dụng |
| GET /admin/restaurants/:id/images | Ảnh theo thứ tự |
| POST /admin/uploads | Nội dung nhị phân JPEG/PNG/WebP, Content-Type tương ứng, tối đa 5 MB |
| POST /admin/restaurants/:id/images | {imagePath,altText,credit?,sourceUrl?,sortOrder?}; gắn ảnh đã upload |
| PATCH /admin/restaurants/:id/images/:imageId | altText,credit,sourceUrl,sortOrder |
| DELETE /admin/restaurants/:id/images/:imageId | Bỏ bản ghi ảnh; giữ file để tránh xóa ảnh đang dùng ở nơi khác |
| GET /admin/reviews | Mọi đánh giá, có page/limit |
| PATCH /admin/reviews/:id | {isVisible:true|false} |
| GET /admin/users | Danh sách tài khoản, không có password hash |
| PATCH /admin/users/:id | {isActive:true|false}; không khóa ADMIN qua route này |

Tạo quán yêu cầu: slug, categoryId, name, description, city, district, address, minPrice, maxPrice.
Tùy chọn: pricesVerified, latitude/longitude (cả hai hoặc cùng null), openingHours, tags[], sourceUrl, isActive. PATCH cập nhật một phần nhưng vẫn kiểm tra giá/tọa độ sau khi ghép với dữ liệu cũ. Khôi phục quán qua PATCH {isActive:true}. Nhãn tags không dùng thay khóa danh mục.

Ví dụ upload bằng PowerShell:

```powershell
$taskUpload = Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:3000/api/admin/uploads' -Headers $taskHeaders -ContentType 'image/jpeg' -InFile 'D:\FoodieGo\backend\uploads\restaurants\mi-quang.jpg'
$taskUpload.data.imagePath
```

Sau đó POST metadata vào route ảnh của quán. File không tự được gắn vào quán. Ảnh nhỏ nhất theo sortOrder là ảnh bìa; thứ tự không được trùng trong một quán. Đường dẫn file do server tạo bằng UUID, không dùng tên file người dùng để ghi đường dẫn.

## Kiểm thử và kiểm tra dữ liệu

```powershell
npm.cmd test
npm.cmd run check:db
npm.cmd run test:integration
```

`npm test`: unit và Express in-process, không yêu cầu database. `test:integration`: cần server thật và quyền CREATE DATABASE; tạo database mới duy nhất `foodiego_test_*`, nhập dữ liệu mẫu, mở HTTP trên cổng tạm, kiểm thử CRUD/xác thực, sau đó dọn đúng database thử và file upload do bài test tạo. Không ghi hàng dữ liệu vào database FoodieGo chính; có so sánh số bản ghi trước/sau. Không chạy integration script đồng thời với migration.

`check:db` chỉ đọc database thật. Script không in mật khẩu. Các request có dữ liệu riêng tư được đặt Cache-Control: no-store. Tham số/body được giới hạn; duplicate trả 409; thiếu quyền 401/403; dữ liệu sai 400/413; database lỗi 503 không lộ SQL hoặc mật khẩu. Login/register giới hạn 30 lần mỗi 15 phút/IP trong tiến trình server. Đã có reset/đổi mật khẩu, chưa có xác minh email khi đăng ký.

## Khôi phục và đổi mật khẩu

- `POST /api/auth/forgot-password`: `{email}`, trả 202 với thông báo trung lập. Khi chưa cấu hình SMTP/secret trả 503; không tiết lộ mã qua API.
- `POST /api/auth/reset-password`: `{email, code, newPassword}`, mã gồm 8 chữ số. Thành công trả 204; mã sai/hết hạn/đã dùng trả 400.
- `POST /api/me/password`: Bearer token và `{currentPassword, newPassword}`, thành công trả 204.

Mã khôi phục có hạn 10 phút, tối đa 5 lần nhập sai, cấp lại sau 60 giây, lưu HMAC và gửi đến email lưu trong tài khoản. Đổi/reset thu hồi mọi phiên và mã cũ. SMTP Gmail/App Password và kiểm tra kết nối: [hướng dẫn](../docs/gmail-smtp.md). Chạy `npm.cmd run test:passwords` để kiểm tra bằng database riêng/hộp thư giả lập, không gửi email thật.

## Android và phạm vi còn lại

Android đã chuyển quán/danh mục, ảnh, đăng nhập/hồ sơ, sở thích, yêu thích, đánh giá/bình luận, quản trị, gợi ý/Roulette và nearby sang API. Script scripts/preview.ps1 ở gốc dự án chạy adb reverse tcp:3000 tcp:3000 để Android gọi loopback backend. App có quyền Internet; HTTP chỉ được cho phép cho host local trong bản debug. API mặc định vẫn chỉ nghe loopback.

Firebase FCM là phần mở rộng chưa cấu hình vì chưa có Firebase project/credential. Chưa có thực đơn món ăn riêng, thanh toán/đặt món hoặc chỉ đường. Không suy ra giờ hoạt động/giá/tọa độ thực từ dữ liệu mẫu. Quán gần bạn hiện tính trong Node từ danh sách đã lọc, phù hợp quy mô đồ án; khi dữ liệu lớn cần chuyển phần lọc vị trí vào SQL/spatial index.
