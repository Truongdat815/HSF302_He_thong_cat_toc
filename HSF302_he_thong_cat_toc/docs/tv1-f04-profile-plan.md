# Plan TV1: F04 hồ sơ khách và menu người dùng dùng chung

## Quy tắc đã chốt

- Theo Q5–Q8 trong [auth-decisions.md](auth-decisions.md): SĐT chỉ xem; số liệu đếm thật từ `appointment`; sửa 1 dòng fragment của TV2; thợ yêu thích là mọi thợ `ACTIVE` kèm chi nhánh.
- ID khách luôn lấy từ người đăng nhập (`authenticatedAccountId`), không nhận từ form.
- Không đổi database; chỉ đọc `appointment`, `barber`, `branch`, không ghi.
- Làm tiếp trên nhánh `feat/auth-customer`, commit mới tự vào pull request đang mở.

## Các bước và tiêu chí hoàn thành

- [x] Route `GET/POST /customer/profile`, chỉ role CUSTOMER, có CSRF.
- [x] Trang hồ sơ hiện dữ liệu thật: họ tên, SĐT (chỉ đọc), email, hạng khách (ẩn nếu chưa có), số lần ghé, số lịch sắp tới, thợ yêu thích, ghi chú tóc. Bỏ dữ liệu giả và `demo-mock.js`.
- [x] Lưu họ tên, email (chữ thường), thợ yêu thích (kiểm tra còn `ACTIVE`), ghi chú tóc (tối đa 1000 ký tự). Lỗi hiện đúng ô, giữ dữ liệu đã nhập. Lưu xong hiện thông báo, tên trên header đổi theo.
- [x] Nút "Đặt lịch nhanh với thợ quen" mở `/booking?barberId=...` khi đã chọn thợ.
- [x] Đăng xuất trên trang hồ sơ là form `POST /logout`.
- [x] Menu người dùng dùng chung `fragments/user-menu.html`: chưa đăng nhập hiện "Đăng nhập"; đã đăng nhập hiện tên, liên kết theo role (Hồ sơ, Lịch hẹn / Trang quản trị / Cổng thợ) và "Đăng xuất". `CurrentUserAdvice` đưa `currentUser` vào mọi trang, không truy vấn DB.
- [x] Gắn menu vào header các trang khách của TV2 (`customer/catalog-fragments.html`).
- [x] Sửa lỗi khi chạy thật: "Cannot create a session after the response has been committed". Token CSRF giờ được tạo ngay đầu request thay vì giữa lúc render trang.
- [x] Test: `CustomerProfileIntegrationTest` 5 test (xem hồ sơ, lưu, validation, thợ không hợp lệ, phân quyền và CSRF, menu header).
- [ ] Thử trên trình duyệt với Supabase.

## File thay đổi

| Loại | File |
| --- | --- |
| Mới | `controller/CustomerProfileController`, `controller/CurrentUserAdvice`, `dto/request/ProfileRequest`, `dto/response/CustomerProfileViews`, `templates/fragments/user-menu.html`, test `security/CustomerProfileIntegrationTest` |
| Sửa (TV1) | `config/SecurityConfig`, `security/AuthSessionKeys`, `security/RoleRedirectSuccessHandler`, `repository/CustomerRepository`, `service/CustomerService` + `impl/`, `templates/customer/profile.html` |
| Sửa (TV2) | `templates/customer/catalog-fragments.html` (1 dòng) |

## Giới hạn

- Trang Admin, Barber chưa có menu người dùng; các bạn gắn `~{fragments/user-menu :: userMenu}` vào header của mình (menu giả định nền header tối).
- Đổi tên ở hồ sơ chỉ cập nhật header của phiên hiện tại; phiên đăng nhập ở máy khác thấy tên mới sau khi đăng nhập lại.

## Kết quả xác minh ngày 10/12/2026

- [x] Maven `test` trên máy TV1: **61 test, 0 lỗi** (thêm 5 test của F04).
- [ ] Chưa thử trên trình duyệt với Supabase.
