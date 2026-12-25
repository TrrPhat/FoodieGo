# FoodieGo — kiểm tra trước demo

> Tài liệu ghi lại một thời điểm trong quá khứ. Đường dẫn file bên dưới theo cấu trúc cũ; cấu trúc hiện tại xem [android-source-map.md](android-source-map.md) và [backend/README.md](../backend/README.md).

Ngày kiểm tra: 25/12/2026 (UTC+7). Workspace: `D:\FoodieGo`.

**Kết luận: NEEDS WORK.** Kết nối API/DB và build debug hoạt động; Android instrumentation hiện có 8/18 bài thất bại. Cần xử lý chức năng Community, khả năng phục hồi màn Chi tiết, điều kiện ẩn quán OSM và các lỗi/giả định kiểm thử trước khi xác nhận sẵn sàng demo.

Rà soát độc lập bằng hai vai trò Reality Checker và Backend Architect, kết hợp đọc mã và chạy các lệnh bên dưới. Không sửa logic ứng dụng, không đổi cấu hình đăng nhập, không migrate DB chính. Giữ nguyên các thay đổi giao diện đang có trong working tree.

## Kết quả thực thi

| Hạng mục | Kết quả | Phạm vi / giới hạn |
|---|---|---|
| Backend `npm test` | PASS: 15/15 | Trong sandbox bị `spawn EPERM`; chạy lại với quyền tạo tiến trình con ngoài sandbox đã đạt toàn bộ, 0 skip. |
| `node --test --test-isolation=none test/*.test.js` | PASS: 15/15 | Phương án đối chứng trong sandbox, chạy chính các file test hiện có trong một tiến trình. Không cộng trùng vào số test. |
| `npm run check:db` | PASS | MariaDB 10.11.16; 13 danh mục, 2.903 quán đang hiển thị; chi tiết/ảnh truy xuất được. |
| `npm run test:integration` | PASS: 191 kiểm tra | HTTP/dữ liệu trên DB tạm, đã xóa DB tạm; số hàng DB gốc không thay đổi theo kiểm tra của script. |
| `node scripts/test-password-recovery.js` | PASS: 30 kiểm tra | Hết hạn, giới hạn thử, dùng mã đồng thời, thu hồi session, đăng nhập cũ và đổi mật khẩu; mock mailbox, không gửi email thật. |
| `node --check` cho toàn bộ JS trong `src/`, `scripts/`, `test/` | PASS | Backend dùng JS trực tiếp, không có script build trong package.json. |
| `npm start` + `GET /api/health` | PASS | API khởi động trên loopback cổng 3000; health báo DB connected. |
| Android `:app:testDebugUnitTest` | PASS: 15/15 | DiscoveryLogicTest 11, RestaurantSearchTest 3, ExampleUnitTest 1; 0 lỗi/0 thất bại. |
| Android `:app:assembleDebug` | PASS | APK debug tạo mới; toàn bộ lệnh test/lint/build kết thúc BUILD SUCCESSFUL trong 5 phút 48 giây. |
| Android `:app:lintDebug` | PASS, còn cảnh báo | 0 error, 46 warning, 1 hint trong báo cáo mới. Có cảnh báo performClick/accessibility của RestaurantMapView, kích thước Configuration, dependency và mã/tài nguyên chưa dùng. |
| Android `:app:connectedDebugAndroidTest` | FAIL: 10/18 đạt, 8 thất bại | 17 luồng ứng dụng + 1 bài mẫu; 0 error, 0 skip. Emulator Android 16/API 36, API riêng cổng 3001 và DB tạm; `apiTestMode=true`. Thời gian toàn lệnh 6 phút 42 giây. |

DB từng trả `ER_ACCESS_DENIED_ERROR` ở lần đầu, nhưng các lần kiểm tra lại và tích hợp đã đạt. Không coi đây là blocker hiện tại; chưa xác định nguyên nhân tạm thời nên nên chạy lại check:db ngay trước demo.

Gradle chạy bằng bản 9.6.0 đã cài, dùng cache trong `build/demo-audit/gradle-home` và `-Pkotlin.compiler.execution.strategy=in-process` vì sandbox không cho ghi một số cache/temp của tài khoản. Cảnh báo Android analytics.settings không ghi được không chặn build. Các thay đổi này chỉ nằm trong cách gọi lệnh, không sửa cấu hình dự án.

## Kết quả kiểm thử thiết bị

Đã đạt: kiểm tra package mẫu; đăng nhập/quản trị; tìm kiếm và yêu cầu đăng nhập khi lưu; bản đồ/khu vực và nearby; gallery vuốt/zoom; tạo/gán/xóa bộ sưu tập; Food Tour/mascot/theme sáng tối; thông báo mất mạng và giữ token; check-in/Passport; lưới tìm kiếm và nút lưu riêng.

| Bài thất bại | Lỗi quan sát được | Đánh giá |
|---|---|---|
| reviewsAndCommentsReachDatabase | Chờ “Hôm nay bạn thấy sao?” quá 15 giây | Giả định vị trí cũ: tiêu đề MoodPanel ngoài viewport, test chưa cuộn. Chưa đi tới phần ghi review/comments của bài này. |
| registerSavePreferencesProfileAndRestoreSession | Cùng lỗi chờ tiêu đề MoodPanel | Cần sửa thao tác cuộn, sau đó chạy lại để kiểm tra lưu/preferences/session đầy đủ. |
| firstLaunchOnboardingAndSurveyPersonalizesApp | Cùng lỗi khi quay về Home | Đã đi qua các bước survey, nhưng các assertion cuối chưa được thực hiện. |
| fiveMoodsAndBudgetFallbackAreVisible | Không tìm thấy “Gợi ý cho bạn” trong container | Selector cũ sau thay đổi UI. |
| moodAndRouletteUseServer | Chờ “Gợi ý cho bạn” quá 15 giây | Selector cũ; chưa đủ bằng chứng cho toàn bộ roulette flow. |
| contributionAndReportReachAdminQueue | Timeout 10 giây tại dòng 115 | Chờ snackbar chào mừng biến mất trước khi vào Đóng góp. Bài chưa tới bước gửi API đóng góp; cần phân tích thời gian snackbar/test synchronization. |
| reviewPhotoDisplaysAndCanBeRemoved | Không tìm thấy “Bỏ ảnh” sau khi chọn sửa | Đã tải và hiển thị ảnh review; chưa xác minh được thao tác mở form/removal. Cần phân biệt form/state/định vị trước khi kết luận lỗi lưu DB. |
| changeAndRecoverPasswordThroughEmailCode | Không tìm thấy “Mật khẩu hiện tại” | Bài dừng sau thao tác mở Đổi mật khẩu; chưa gọi API đổi/reset. Backend password suite riêng vẫn đạt 30 kiểm tra. Cần tái hiện phần điều hướng/synchronization. |

Báo cáo máy: `app/build/reports/androidTests/connected/debug/index.html`; kết quả XML và log từng bài: `app/build/outputs/androidTest-results/connected/debug/`. Không xem lỗi assertion là crash của app; trong lượt này không ghi nhận FATAL EXCEPTION của FoodieGo trong phần log đã kiểm tra. Không suy rộng kết quả thành bảo đảm không crash ở mọi luồng.

Sau kiểm tra, API test đã xác nhận xóa DB tạm; emulator read-only và API chính do lượt audit khởi động cũng đã dừng. Cần khởi động lại dịch vụ theo checklist khi demo.

## Kiểm tra danh mục và tọa độ trên dữ liệu hiện tại

Mô phỏng đúng cách `ApiClient.pages()` tải danh mục: trang đầu 100 hàng, sau đó từng nhóm tối đa 6 request song song. Ba lượt qua HTTP loopback:

| Lượt | Tổng thời gian | Request | Hàng / slug duy nhất |
|---|---:|---:|---:|
| 1 | 2.253 ms | 30 | 2.903 / 2.903 |
| 2 | 2.132 ms | 30 | 2.903 / 2.903 |
| 3 | 1.938 ms | 30 | 2.903 / 2.903 |

- Không có slug trùng/thiếu so với pagination.total trong ba lượt khi dữ liệu không thay đổi.
- Không có cặp tọa độ thiếu một vế, số không hữu hạn hay ngoài [-90,90]/[-180,180]. Có 194 quán thiếu cả hai tọa độ; không thể đặt pin bản đồ cho những quán này. Ba quán seed đều đã có tọa độ.
- Đủ 17 bảng tính năng cần thiết; DB hiện tại có 1 review hiển thị và 0 quán OSM ẩn không trùng lặp.
- Đây là đo trên máy phát triển qua loopback, một luồng sử dụng; chưa đo tốc độ trên điện thoại, mạng yếu hoặc nhiều người dùng đồng thời.

## Lỗi cần xử lý

### P1 — Community chưa thực sự tải feed

`app/src/main/java/com/app/foodiego/ui/screens/CommunityScreen.kt:43` lấy duy nhất `store.reviews`, vốn được nạp khi vào Chi tiết (`viewmodel/FoodieStore.kt:309`). Mở Community ngay sau cold launch có thể hiện trống dù DB có review; danh sách phụ thuộc những quán người dùng vừa xem. Chưa có luồng tải feed riêng.

Đề xuất: endpoint feed có phân trang, state tải/lỗi riêng; kiểm tra cold launch với review đã tồn tại trong DB và không mở Chi tiết trước.

### P1 — Lỗi bình luận làm hỏng cả màn Chi tiết

`ui/screens/DetailRoute.kt:26` chờ `store.loadReviews()` trong cùng khối try tải quán; `viewmodel/FoodieStore.kt:309` tải comments tuần tự cho mọi review. Một request comments thất bại khiến màn Chi tiết chuyển sang error dù dữ liệu quán đã về. Nhiều review cũng làm tăng độ trễ tuyến tính.

Đề xuất: hiển thị dữ liệu quán ngay khi có, cô lập lỗi review/comments, tải comments khi mở hoặc với mức song song có giới hạn. Kiểm tra mất mạng ở bước comments. Đây là đường lỗi xác nhận qua mã, chưa phải crash đã tái hiện trên thiết bị.

### P2 — Quán OSM ẩn vẫn truy xuất được qua slug

`backend/src/repository.js:97` thiếu `o.is_active = TRUE` khi tải detail, trong khi list có lọc active. `backend/src/passport-routes.js:253` cũng dùng cùng repository cho check-in. Đã tái hiện HTTP trên DB test riêng: fixture OSM `is_active=FALSE` không xuất hiện trong list nhưng GET detail vẫn trả 200 (mong đợi 404). Fixture được xóa trong finally; không sửa dữ liệu DB chính. Hệ quả với check-in xác nhận qua mã, chưa gửi check-in cho fixture ẩn.

Đề xuất: đồng bộ điều kiện active và thêm test trên DB tạm: list không có, detail 404, check-in từ chối.

### P2 — Đổi khu vực không lọc lại Nearby khi GPS đang bật

`ui/screens/NearbyScreen.kt:99` chạy lại request khi đổi district, nhưng chỉ truyền latitude/longitude/radius. Danh sách theo district chỉ dùng khi chưa có location (`:106`). Người xem dễ hiểu nhầm bộ lọc đã áp dụng.

Đề xuất: xác định rõ lọc kết hợp district với GPS hoặc thể hiện khu vực không áp dụng ở chế độ gần tôi.

## Rủi ro dựng lại và bàn giao

- **Bootstrap DB mới chưa đủ:** `README.md:67` hướng dẫn migrate, nhưng `backend/scripts/migrate.js:8` đã truy vấn bảng trước khi áp dụng migration, không khởi tạo `01_schema.sql`/`02_seed.sql`. Máy mới cần import schema/seed trước.
- **Migration chung bỏ qua tọa độ seed:** `migrate.js:10` không chạy `06_restaurant_coordinates.sql`; có script `migrate:coordinates` riêng. DB đang demo đã có tọa độ, rủi ro nằm ở việc dựng lại máy.
- **Nâng cấp DB OSM cũ:** SQL `09` dùng CREATE TABLE IF NOT EXISTS; không tự bổ sung `is_active` cho bảng cũ. `migrate:openstreetmap` riêng có ALTER bổ sung. DB hiện tại truy vấn list thành công nên chưa có blocker này.
- **Health chưa đủ chứng minh tất cả tính năng:** `backend/src/server.js:17` chỉ SELECT 1 và kiểm tra auth_sessions. Máy thiếu bảng Community/OSM/Passport/Survey vẫn có thể health xanh. DB hiện tại đã được kiểm tra đủ bảng bằng metadata; nên bổ sung readiness check schema.
- **Hiệu năng phân trang:** `repository.js:81` tải/sort toàn bộ core+OSM cho mỗi trang; `ApiClient.kt:55` tải mọi trang. Mẫu hiện tại đạt khoảng 2 giây qua loopback, nhưng 30 request và quét catalog lặp lại là rủi ro khi tăng dữ liệu/tải. Cần đo thiết bị trước, rồi chuyển sang phân trang thực sự nếu cần.
- **Instrumentation có giả định bố cục/selector cũ:** `FoodieGoPreviewTest.kt:269,323` còn chờ “Gợi ý cho bạn”, và `:324` chờ banner fallback của giao diện trước. Hai luồng review và onboarding chờ “Hôm nay bạn thấy sao?” ngay sau khi về Home mà không cuộn; tiêu đề vẫn tồn tại nhưng MoodPanel được đặt sau thẻ gợi ý lớn, nằm ngoài viewport trên emulator. Cần cập nhật thao tác cuộn và ưu tiên testTag ổn định; không suy diễn các lỗi định vị này thành lỗi backend.

Slug/ID Android và backend khớp theo chủ ý: slug là Restaurant.id phía UI; endpoint favorites/review/detail dùng slug. Chưa phát hiện null/tọa độ gây crash chắc chắn từ dữ liệu danh mục hợp lệ đang kiểm tra.

## Điều kiện demo

1. Khởi động DB, chạy `cd backend; npm run check:db`, rồi `npm start` trong terminal giữ mở.
2. App debug mặc định gọi `http://127.0.0.1:3000`. Thiết bị/emulator cần `adb reverse tcp:3000 tcp:3000`; `scripts/preview.ps1` đã có bước này.
3. Debug chỉ cho HTTP tới localhost/127.0.0.1/10.0.2.2. Đổi sang HTTP IP LAN sẽ bị network security chặn. Release cần HTTPS qua `-PfoodiegoApiUrl=https://...`.
4. Chạy thử cold launch → tìm kiếm → detail → bật/tắt mạng → bản đồ/GPS và quyền vị trí → đăng nhập/lưu/review → Community → Passport → Survey; xác nhận không mất dữ liệu khi refresh/khởi động lại.
5. Ưu tiên sửa hai lỗi P1, đồng bộ instrumentation với UI mới, rồi chạy lại bộ test trước khi xác nhận sẵn sàng demo.

Giới hạn test bản đồ hiện có: kiểm tra tiêu đề/bố cục, danh sách khu vực và API nearby với tọa độ cố định. Chưa tự động xác nhận tile thực sự tải, định vị GPS thực, quyền vị trí bị từ chối, hoặc mức mượt của bản đồ trên điện thoại thật.

Không chạy check:smtp vì chưa có yêu cầu gửi email thật. Chưa build release vì chưa có origin HTTPS để kiểm tra bản phát hành.
