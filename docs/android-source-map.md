# Cấu trúc Android theo lớp và MVVM

Mã Kotlin nằm tại `app/src/main/java/com/app/foodiego/`. Mở `D:\FoodieGo` trong Android Studio như trước.

App theo mô hình MVVM. Thư mục chia theo lớp, riêng `ui/` chia tiếp theo tính năng.

- **Model**: `model/` và `data/`.
- **View**: các màn hình Jetpack Compose trong `ui/`.
- **ViewModel**: `FoodieStore` kế thừa AndroidViewModel, giữ trạng thái và xử lý thao tác của người dùng.

Luồng chính: giao diện gọi ViewModel → ViewModel gọi API hoặc `domain/` → cập nhật trạng thái → Compose vẽ lại giao diện.

```text
com.app.foodiego/
├── MainActivity.kt            # Khởi động app, splash, lấy ViewModel
├── model/                     # MODEL: kiểu dữ liệu Restaurant, Review, Profile, Passport...
├── data/                      # MODEL: nguồn dữ liệu
│   ├── remote/                #   ApiClient: gọi REST API, đọc JSON
│   └── local/                 #   TokenVault: token mã hóa bằng Android Keystore
├── domain/                    # Quy tắc thuần Kotlin: tìm kiếm, tâm trạng, Food Tour, giờ mở cửa...
├── viewmodel/                 # VIEWMODEL: FoodieStore (trạng thái, gọi API), PlaceListCache
├── notifications/             # Nhắc giờ ăn
└── ui/                        # VIEW: Jetpack Compose
    ├── navigation/            #   FoodieGoApp: khung app, điều hướng 5 tab
    ├── theme/                 #   Màu, font, kích thước
    ├── screens/               #   Mỗi tính năng một thư mục
    │   ├── onboarding/        #     Chào mừng, khảo sát gu ăn
    │   ├── auth/              #     Đăng nhập, đăng ký, mật khẩu
    │   ├── discovery/         #     Trang chủ, tìm kiếm
    │   ├── detail/            #     Chi tiết quán
    │   ├── foodtour/          #     Lộ trình Food Tour
    │   ├── map/               #     Bản đồ, quán gần bạn
    │   ├── saved/             #     Quán đã lưu, bộ sưu tập
    │   ├── passport/          #     Hộ chiếu ẩm thực
    │   ├── community/         #     Cộng đồng, đóng góp
    │   ├── profile/           #     Cá nhân, sửa hồ sơ, đánh giá của tôi
    │   └── admin/             #     Quản trị
    └── components/            #   Thành phần dùng lại
        ├── common/            #     Nút, thẻ, icon, trạng thái tải/lỗi, chuyển động
        ├── restaurant/        #     Thẻ quán, ảnh món, thư viện ảnh, đánh giá
        ├── discovery/         #     Bảng tâm trạng, vòng quay
        ├── map/               #     Bản đồ MapLibre
        ├── mascot/            #     Bếp Pin và sticker món
        └── sheets/            #     Bảng kéo từ dưới lên
```

| Công việc | Vị trí |
| --- | --- |
| Sửa kiểu dữ liệu | `model/` |
| Sửa cách gọi API hoặc đọc JSON | `data/remote/ApiClient.kt` |
| Sửa đăng nhập, yêu thích, hồ sơ, thao tác API | `viewmodel/FoodieStore.kt` |
| Sửa quy tắc tâm trạng, tìm kiếm, vòng quay, Food Tour | `domain/` |
| Sửa một màn hình | `ui/screens/<tính năng>/` |
| Sửa nút, thẻ, ảnh, bảng kéo | `ui/components/<nhóm>/` |
| Sửa tab hoặc điều hướng | `ui/navigation/FoodieGoApp.kt` |
| Sửa màu và font | `ui/theme/` |

**Quy ước khi thêm mới:** màn hình mới đặt trong `ui/screens/<tính năng>/`; thành phần dùng từ hai tính năng trở lên đặt trong `ui/components/`; quy tắc không cần Android đặt trong `domain/` và có unit test đi kèm.

**Giới hạn hiện tại:** các màn hình dùng chung một ViewModel (`FoodieStore`), chưa có repository và ViewModel riêng cho từng tính năng.

Dữ liệu quán mẫu chỉ nằm trong `app/src/test/java/com/app/foodiego/model/Fixtures.kt`. Unit test ở `app/src/test/`, mã UI test ở `app/src/androidTest/`.

Chạy kiểm tra trong PowerShell tại `D:\FoodieGo`:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME=Join-Path $env:USERPROFILE '.gradle'
.\gradlew.bat :app:assembleDebug :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest --no-configuration-cache
```

Lệnh build APK, biên dịch mã kiểm thử Android và chạy unit test. UI test trên emulator cần chạy riêng theo README.
