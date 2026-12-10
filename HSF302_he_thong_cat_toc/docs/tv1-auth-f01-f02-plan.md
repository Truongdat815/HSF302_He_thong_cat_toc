# Plan TV1: nền xác thực, F01, F02 và vá lỗ hổng phân quyền

## Quy tắc đã chốt

- Theo [auth-decisions.md](auth-decisions.md): Spring Security, khách đăng nhập khi xác nhận đặt lịch, TV1 sửa luôn lỗ hổng trong code TV4.
- Không đổi database: `ddl-auto=none`, chỉ dùng các cột có sẵn của `account`, `customer`, `admin`.
- Giữ nguyên tên session/request attribute mà TV3, TV4 đang đọc; không bắt họ đổi code để chạy được.
- MVC truyền thống; mỗi service có interface và implementation; giao diện giữ nguyên thiết kế, chỉ thay dữ liệu giả bằng form thật.
- Không làm F03, F04, F31 trong đợt này.

## Các bước và tiêu chí hoàn thành

- [x] Nền chung: thêm `spring-boot-starter-security` và `spring-boot-starter-security-test` vào `pom.xml`. `SecurityConfig` theo bảng phân quyền; `AccountUserDetailsServiceImpl` tìm theo SĐT đã chuẩn hóa, chặn tài khoản không `ACTIVE`, suy role từ bảng hồ sơ; `RoleRedirectSuccessHandler` ghi khóa session dùng chung và điều hướng; `AuthenticatedAccountFilter` đặt `authenticatedAccountId` cho TV3. API trả 401, trang chuyển về `/login`, sai role 403.
- [x] Gỡ chặn 503 tạm của TV3: xóa `ScheduleWebConfig`, thay bằng phân quyền ADMIN/BARBER thật.
- [x] F01: `RegisterRequest` (validation), `AuthService.registerCustomer` chuẩn hóa SĐT, chống trùng (kể cả khi hai yêu cầu chạy song song nếu DB có unique), hash BCrypt, tạo `account` và `customer` trong một transaction. `AuthController` hiện lỗi đúng ô và giữ lại dữ liệu đã nhập.
- [x] F02: form đăng nhập gửi thật lên `POST /login`; một thông báo chung cho mọi lỗi đăng nhập; thông báo sau đăng xuất và sau đăng ký; `POST /logout`.
- [x] Giao diện `auth/login.html`, `auth/register.html`: bỏ `demo-mock.js`, nút đăng nhập nhanh và giá trị điền sẵn; đường dẫn tĩnh dùng `@{...}`; JS chỉ kiểm tra nhanh rồi để form gửi lên server; `/register` mở sẵn tab đăng ký.
- [x] Vá lỗ hổng trong code TV4 (bảng "Lỗ hổng đã xử lý" trong `auth-decisions.md`): `BookingController`, `AdminAppointmentController`, `BookingServiceImpl`, form hủy lịch ở `admin/appointments.html` và `customer/my-appointments.html`.
- [x] Thêm `CustomerService.findCustomerIdByPhone` cho Admin tạo lịch hộ (dùng lại ở F31).
- [x] Test: `AuthIntegrationTest` 10 test (render trang, đăng ký, trùng SĐT, validation, thiếu CSRF, đăng nhập theo role, thông báo lỗi chung, phân quyền, đăng xuất, service không trả lịch của mọi khách). Sửa 2 test của TV3 đang chờ 503 thành kiểm tra 401/302/403.
- [x] Biên dịch và chạy toàn bộ test bằng Maven `test`: 47/47 test đạt.
- [ ] Thử trên trình duyệt với Supabase: đăng ký, đăng nhập 3 role, đặt lịch đến bước xác nhận, hủy lịch, trang lịch của TV3.

## File thay đổi

| Loại | File |
| --- | --- |
| Mới | `config/SecurityConfig`, `security/` (`AccountPrincipal`, `AuthenticatedAccountFilter`, `RoleRedirectSuccessHandler`, `AuthSessionKeys`, `Roles`), `controller/AuthController`, `service/AuthService`, `service/CustomerService`, `service/AccountUserDetailsService` + `impl/`, `repository/AccountRepository`, `repository/AdminRepository`, `dto/request/RegisterRequest`, `exception/AuthException`, `utils/PhoneNumbers`, test `security/AuthIntegrationTest` |
| Sửa (TV1) | `pom.xml`, `templates/auth/login.html`, `templates/auth/register.html` |
| Sửa (TV4) | `BookingController`, `AdminAppointmentController`, `BookingServiceImpl`, `templates/admin/appointments.html`, `templates/customer/my-appointments.html` |
| Sửa (TV2) | `repository/AccountRepository` (thêm 2 hàm), `AdminServiceIntegrationTest`, `CustomerAndAdminCatalogIntegrationTest`, `ServiceCategoryIntegrationTest` |
| Sửa (TV3) | `ScheduleIntegrationTest`, `BarberPortalIntegrationTest` (2 test chờ 503) |
| Xóa (TV3) | `config/ScheduleWebConfig` |

## Giới hạn của đợt này

- Chưa có nút đăng xuất trên các trang Admin, Barber, khách; header/sidebar dùng chung làm ở đợt sau cùng F04.
- `index.html` (trang demo cũ) chưa nối; `GET /` chuyển hướng theo role, chưa đăng nhập thì về `/booking`.
- Link "Quên mật khẩu?" chưa hoạt động (F03).
- Tài khoản bị khóa khi đang đăng nhập vẫn dùng được tới khi đăng xuất hoặc hết hạn session.
- Admin tạo lịch hộ chỉ dùng được cho khách đã có tài khoản.
- Tài liệu `schedule-implementation.md` của TV3 vẫn nhắc chặn 503; TV3 cập nhật khi xem lại.

## Kết quả xác minh ngày 10/12/2026

- [x] Chạy `mvn clean` rồi `mvn test` trên máy TV1 (JDK 21, IntelliJ): **47 test, 0 lỗi** — `AuthIntegrationTest` 10, `ScheduleIntegrationTest` 22, `BarberPortalIntegrationTest` 8, `TimeRangeTest` 4, `ScheduleDtoContractTest` 2, `contextLoads` 1. Dùng H2, không đụng Supabase.
- Lần chạy đầu có 1 test lỗi: `ScheduleDtoContractTest` yêu cầu mọi `@Service` nằm trong `service.impl`, tên kết thúc `Impl` và có interface cùng tên. Đã chuyển `AccountUserDetailsService` thành interface `service/AccountUserDetailsService` + `service/impl/AccountUserDetailsServiceImpl`.
- [x] Đưa lên trên `dev` mới nhất (sau PR #9 catalog của TV2). Gộp `AccountRepository` (TV2 tạo trước, TV1 thêm `findByPhone`, `existsByPhone`); mở công khai `/customer/home`, `/customer/services`, `/customer/barbers`; thêm `/auth/login`, `/auth/register` chuyển sang `/login`, `/register` vì giao diện TV2 dùng link này; 3 test của TV2 thêm đăng nhập ADMIN (`@WithMockUser`) và token CSRF. Chạy lại `clean` + `test`: **56 test, 0 lỗi**.
- [ ] Chưa thử trên trình duyệt với Supabase thật (đăng ký, đăng nhập 3 role, đặt lịch tới bước xác nhận, hủy lịch, trang lịch của TV3).

## Cần báo nhóm trước khi merge

- **TV3:** chặn 503 đã gỡ; 2 test được sửa sang kiểm tra 401/302/403. `authenticatedAccountId` giờ có thật khi Barber/Admin đăng nhập.
- **TV4:** 4 file được sửa để vá lỗ hổng; không còn chọn khách mặc định; Admin tạo lịch hộ tìm khách theo SĐT. Form `POST` mới phải dùng `th:action`.
- **TV2:** 3 test admin được thêm đăng nhập ADMIN và CSRF; `GET /` khi chưa đăng nhập chuyển về `/customer/home`.
- **TV2, TV5:** trang công khai mới phải thêm vào nhóm "Mọi người" trong `SecurityConfig`; mọi form `POST` và `fetch` ghi dữ liệu phải gửi token CSRF.
- **Người dựng DB:** cho biết unique của `account.phone` và tạo tài khoản ADMIN/BARBER mẫu với hash BCrypt.
