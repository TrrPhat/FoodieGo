# FoodieGo Android API Integration

> Tài liệu ghi lại một thời điểm trong quá khứ. Đường dẫn file bên dưới theo cấu trúc cũ; cấu trúc hiện tại xem [android-source-map.md](android-source-map.md) và [backend/README.md](../backend/README.md).

Ngày: 2026-10-29.

## Đường dữ liệu

Android FoodieStore (AndroidViewModel) → ApiClient (HttpURLConnection, Dispatchers.IO) → Express → MariaDB/MySQL. Quán/danh mục và nội dung tài khoản được lấy từ API. Các fixture ba quán chỉ còn trong app/src/test, không được dùng để che lỗi server.

Mã chính:

- data/ApiClient.kt: HTTP JSON, timeout, lỗi thân thiện, phân trang, ánh xạ ID/giá/tọa độ.
- data/FoodieStore.kt: trạng thái tài khoản, yêu thích, reviews/comments, gọi search/recommendation/roulette/nearby.
- data/TokenVault.kt: token mã hóa bằng Android Keystore AES-GCM, không lưu mật khẩu.
- ui/NetworkRoutes.kt: trạng thái tải/lỗi/thử lại cho feed và chi tiết; hủy tìm kiếm cũ khi tham số đổi.
- ui/AdminScreens.kt: quản lý quán/danh mục, tài khoản, đánh giá và upload/metadata ảnh theo quyền server.
- ui/NearbyScreen.kt: xin vị trí lúc người dùng bấm nút, gọi radius API và mở Google Maps ngoài app.

Tất cả request/ảnh từ Android dùng origin BuildConfig.API_BASE_URL. Debug mặc định 127.0.0.1:3000 qua adb reverse; HTTP debug chỉ mở cho host local. Release chặn HTTP, phải cấu hình backend HTTPS thật.

## Các luồng thay đổi

- Đăng nhập/đăng ký tạo phiên server; logout thu hồi token, xóa phiên trên máy. Khôi phục app đọc token đã mã hóa và xác thực /me.
- Saved/preferences không lưu chung kiểu khách cục bộ; gắn với user server. Chưa đăng nhập thì hiển thị yêu cầu đăng nhập.
- Gửi/sửa/xóa review/comment dùng ID server và quyền tác giả; lỗi giữ form và hiện thông báo, chỉ đóng khi request thành công.
- Admin chỉ hiển thị cho ADMIN; API tiếp tục kiểm tra role. Không tự nâng quyền người dùng chính.
- Roulette gọi backend chọn quán, UI quay đến ô tương ứng. Danh sách quán thay đổi giữa lượt quay có thông báo mở lại vòng quay.
- Nearby không giả tọa độ. Ba quán gốc chưa có tọa độ; trường hợp rỗng có hướng dẫn tăng bán kính/chuyển sang khu vực. Không có bản đồ SDK nhúng.

## Cách xác minh

Các bài Android UI phải chạy cùng scripts/android-test-server.js của backend và adb reverse tcp:3000 tcp:3001. Test kiểm tra /api/test-marker trước khi ghi dữ liệu; script tạo database foodiego_android_test_* riêng. Không ghi review/tài khoản/category thử vào foodiego.

Build, unit test và Lint dùng Gradle. Log UI API: preview/api-ui-test-results.txt. Số test thực thi phải đúng với phần tổng kết OK; không xem 0 tests là đạt.

## Kết quả cuối

- Debug APK build thành công, đã cài trên emulator Pixel 8 Android 17.
- 9 unit test qua: 5 logic discovery, 3 search/filter, 1 bài mẫu.
- Android Lint: 0 lỗi, 19 cảnh báo và 1 hint; không có baseline che lỗi mới.
- UI/API integration chạy đủ 6 bài, `OK (6 tests)` trong 88.385 giây. Log ở `preview/api-ui-test-results.txt`.
- Các luồng: login sai/đúng với ADMIN và thêm danh mục qua UI; khách tìm kiếm/lọc và yêu cầu login khi lưu; đăng ký/lưu quán/sở thích/sửa hồ sơ/khôi phục phiên/logout; gửi review và comment rồi đọc lại qua API để xác nhận lưu trên server; lỗi kết nối thân thiện không xóa token; mood/Roulette chọn quán qua backend và mở chi tiết.
- Kiểm thử dùng MariaDB thật qua API thử cổng 3001 trong database riêng có marker bảo vệ. Không tạo tài khoản admin hoặc review thử trong database chính.
- Đã dọn đúng hai database thử của đợt này bằng tên xác định: foodiego_android_test_1793253753314_870ef791 và foodiego_android_test_1793254561592_40a1e344.
- Đã khôi phục adb reverse tcp:3000 tcp:3000 và mở app với backend chính. `check:db`: 4 danh mục, 3 quán; truy vấn chi tiết/ảnh thành công. Ảnh trang chủ: `preview/api-home.png`.
- Các thao tác trong danh sách dài được kiểm tra bằng accessibility action ở nơi tap vị trí dễ bị ảnh hưởng bởi cuộn/lazy layout. Đây không phải kết quả kiểm thử thủ công đầy đủ trên mọi kích thước thiết bị.

## Giới hạn

- Chưa cấu hình Firebase FCM hoặc Google Maps SDK; mở Google Maps ngoài app bằng Intent.
- Chưa kiểm thử GPS thực ngoài trời; Android hỗ trợ từ chối quyền, lấy vị trí gần đúng và timeout. Backend nearby đã có kiểm thử khoảng cách/bán kính.
- HTTP localhost chỉ phục vụ phát triển; bản phát hành cần HTTPS và server có thể truy cập.
- Thông tin giá/giờ/tọa độ quán cần admin xác minh trước khi sử dụng thực tế.
