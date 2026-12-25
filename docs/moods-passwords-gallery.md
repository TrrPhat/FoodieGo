# Năm tâm trạng, mật khẩu và thư viện ảnh

## Gợi ý theo tâm trạng

UI hiển thị Buồn, Vui, Hết tiền, Deadline, Hẹn hò. Backend và Android cùng dùng quy tắc tên/danh mục không dấu, khớp từ/cụm từ; đây không phải mô hình AI.

| Lựa chọn | Quy tắc ưu tiên |
| --- | --- |
| Buồn | Bún, mì, cháo, súp, lẩu, chè |
| Vui | Bánh xèo, ăn vặt, nướng, trà sữa, pizza, gà rán, lẩu |
| Hết tiền | Giá thấp nhất < 30.000đ, không có nghĩa mọi món trong quán đều dưới 30k |
| Deadline | Cà phê/cafe/coffee, bánh mì, cơm, mì, bún |
| Hẹn hò | Cà phê/cafe, nhà hàng, BBQ, pizza, lẩu, nướng, dessert, kem |

Gợi ý trả ngẫu nhiên tối đa 2 quán. Roulette chọn 1 quán. Chưa có bảng thực đơn nên không gợi ý 4 món riêng. Nếu không khớp tâm trạng, quay về tập quán đã lọc và thông báo fallback; không bỏ bộ lọc giá/khu vực/danh mục người dùng đặt. Giá có thể là ước tính/chưa xác minh. Các mood cũ comfort/explore/surprise vẫn được API chấp nhận để giữ tương thích với APK cũ, UI mới chỉ có 5 lựa chọn trên.

## Mật khẩu

- Đăng nhập → Quên mật khẩu → email → mã 8 chữ số + mật khẩu mới + xác nhận → đăng nhập lại.
- Cá nhân → Đổi mật khẩu → mật khẩu hiện tại + mật khẩu mới + xác nhận → đăng nhập lại.
- API mới: POST `/api/auth/forgot-password`, POST `/api/auth/reset-password`, POST `/api/me/password`.
- SQL thêm: `database/07_password_resets.sql`, chạy bằng `npm.cmd run migrate`.
- Gmail cần người dùng điền App Password vào `.env` theo [hướng dẫn Gmail](gmail-smtp.md). Không có mã demo hoặc endpoint trả mã trên backend chính.
- Mã băm HMAC, hết hạn 10 phút, tối đa 5 lần sai, cooldown cấp lại 60 giây, giới hạn IP. Thao tác reset dùng transaction/khóa để mã không dùng lại đồng thời; tất cả phiên và mã cũ bị thu hồi. Login đối chiếu hash đã xác thực để không tạo phiên bằng mật khẩu cũ khi trùng thời điểm thay đổi mật khẩu.

## Ảnh quán

Chi tiết quán lấy toàn bộ mảng `images` từ backend. Vuốt ngang hoặc dùng Ảnh trước/Ảnh sau, có số thứ tự và nguồn ảnh. Chạm ảnh/Phóng to mở trình xem toàn màn hình; vuốt đổi ảnh khi ở 100%, chụm để phóng to/di chuyển ảnh hoặc dùng nút. Zoom giới hạn 100–400%, có Đặt lại. Đóng ảnh giữ lại ảnh đang chọn trong thư viện.

Không gắn ảnh giả vào dữ liệu quán. Quán chưa có ảnh → app hiện ảnh minh họa món giấy phép mở, luôn có nhãn và nguồn; 1 ảnh → vẫn phóng to được; nhiều ảnh → vuốt đổi ảnh. Admin tiếp tục upload và gắn ảnh qua chức năng quản trị hiện có. URL ảnh chỉ được tải từ `/uploads/` của backend, không gửi token đăng nhập theo ảnh.

## Kiểm tra

```powershell
cd D:\FoodieGo\backend
npm.cmd test
npm.cmd run test:passwords
npm.cmd run test:integration
```

Kiểm thử mật khẩu tạo database riêng và bắt email trong bộ nhớ, không gửi Gmail thật và không ghi dữ liệu tài khoản chính. Kiểm thử Android dùng `scripts/android-test-server.js`, database thử và mailbox thử chỉ trên cổng loopback 3001; backend chính không có mailbox này. Xem README để chạy instrumentation. Chỉ kết nối SMTP thật sau khi đã điền cấu hình và chạy `npm.cmd run check:smtp`.

Kết quả ngày 29/10/2026: 11 backend unit test, 30 kiểm tra mật khẩu, 90 kiểm tra HTTP/database và 10 Android unit test đều đạt. Build APK và APK kiểm thử thành công; lint có 0 lỗi (30 cảnh báo, 1 gợi ý). Bộ UI integration đạt 9/9, bao gồm hiển thị năm tâm trạng, fallback ngân sách, đổi/khôi phục mật khẩu qua mailbox thử, đăng nhập lại, vuốt thư viện, phóng to/đặt lại/đóng ảnh. Log UI ở `preview/new-features-ui-results.txt`. Database thử đã dọn; adb reverse đã trả về cổng 3000 của backend thật và APK mới đã cài trên emulator. Gmail thật chưa gửi thử vì SMTP_USER/SMTP_PASSWORD vẫn chưa được điền.
