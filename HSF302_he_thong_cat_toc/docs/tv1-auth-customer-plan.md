# Plan TV1: Auth, Account, Session và Customer

Theo dõi tiến độ phần TV1 (F01, F02, F03, F04, F31). Quyết định nghiệp vụ ở [auth-customer-decisions.md](auth-customer-decisions.md).

| Đợt | Nội dung | Trạng thái |
| --- | --- | --- |
| 1 | Nền xác thực, F01 đăng ký, F02 đăng nhập/đăng xuất, vá lỗ hổng phân quyền | Xong, chờ review |
| 2 | F04 hồ sơ khách, menu người dùng dùng chung ở header | Xong, chờ review |
| 3 | F03 quên mật khẩu, đăng xuất cổng thợ (sau review của lead) | Xong, nhánh `feat/auth-forgot-password` |
| 4 | F31 Admin quản lý khách và hạng | Xong, chờ review |
| — | Trang `index` | Xong: giữ làm mục lục giao diện, ứng dụng không dùng |
| — | Tài khoản test các role (`db/manual/002_seed_test_accounts.sql`) | Xong, chờ chạy trên Supabase |

## Quy tắc chung

- Spring Security; khách đăng nhập khi xác nhận đặt lịch; TV1 sửa luôn lỗ hổng trong code TV4 (Q1–Q3).
- Không đổi database: `ddl-auto=none`, chỉ dùng các cột có sẵn. Bảng của người khác (`appointment`, `barber`, `branch`) chỉ đọc.
- Giữ nguyên tên session/request attribute mà TV3, TV4 đang đọc; không bắt họ đổi code để chạy được.
- ID người thao tác luôn lấy từ người đăng nhập, không nhận từ form hay query.
- MVC truyền thống; mỗi service có interface và implementation; giao diện giữ thiết kế, chỉ thay dữ liệu giả bằng dữ liệu thật.
- Làm trên nhánh `feat/auth-customer`, pull request vào `dev`.

## Đợt 1: nền xác thực, F01, F02 và vá lỗ hổng

- [x] Nền chung: thêm `spring-boot-starter-security`, `spring-boot-starter-security-test`. `SecurityConfig` theo bảng phân quyền; `AccountUserDetailsServiceImpl` tìm theo SĐT đã chuẩn hóa, chặn tài khoản không `ACTIVE`, suy role từ bảng hồ sơ; `RoleRedirectSuccessHandler` ghi khóa session dùng chung và điều hướng; `AuthenticatedAccountFilter` đặt `authenticatedAccountId` cho TV3. API trả 401, trang chuyển về `/login`, sai role 403.
- [x] Gỡ chặn 503 tạm của TV3: xóa `ScheduleWebConfig`, thay bằng phân quyền ADMIN/BARBER thật.
- [x] F01: `RegisterRequest` (validation), `AuthService.registerCustomer` chuẩn hóa SĐT, chống trùng, hash BCrypt, tạo `account` và `customer` trong một transaction. Lỗi hiện đúng ô, giữ dữ liệu đã nhập.
- [x] F02: form đăng nhập gửi thật lên `POST /login`; một thông báo chung cho mọi lỗi đăng nhập; thông báo sau đăng xuất và sau đăng ký; `POST /logout`.
- [x] Giao diện `auth/login.html`, `auth/register.html`: bỏ `demo-mock.js`, nút đăng nhập nhanh, giá trị điền sẵn; đường dẫn tĩnh dùng `@{...}`; `/register` mở sẵn tab đăng ký.
- [x] Vá lỗ hổng trong code TV4 (bảng "Lỗ hổng đã xử lý" trong file quyết định): `BookingController`, `AdminAppointmentController`, `BookingServiceImpl`, form hủy lịch ở `admin/appointments.html` và `customer/my-appointments.html`.
- [x] `CustomerService.findCustomerIdByPhone` cho Admin tạo lịch hộ.
- [x] Ghép với `dev` mới (PR #9 catalog của TV2): gộp `AccountRepository`; mở công khai `/customer/home`, `/customer/services`, `/customer/barbers`; `/auth/login`, `/auth/register` chuyển sang `/login`, `/register`; 3 test của TV2 thêm đăng nhập ADMIN và CSRF.
- [x] Test: `AuthIntegrationTest` 10 test; sửa 2 test của TV3 đang chờ 503 thành kiểm tra 401/302/403.

## Đợt 2: F04 hồ sơ khách và menu người dùng

- [x] Route `GET/POST /customer/profile`, chỉ role CUSTOMER, có CSRF.
- [x] Trang hồ sơ hiện dữ liệu thật: họ tên, SĐT (chỉ đọc, Q5), email, hạng khách (ẩn nếu chưa có), số lần ghé và số lịch sắp tới đếm từ `appointment` (Q6), thợ yêu thích, ghi chú tóc. Bỏ dữ liệu giả và `demo-mock.js`.
- [x] Lưu họ tên, email (chữ thường), thợ yêu thích (mọi thợ `ACTIVE` kèm chi nhánh, Q8; kiểm tra còn hoạt động khi lưu), ghi chú tóc (tối đa 1000 ký tự). Lưu xong hiện thông báo, tên trên header đổi theo.
- [x] Nút "Đặt lịch nhanh với thợ quen" mở `/booking?barberId=...` khi đã chọn thợ. Đăng xuất trên trang hồ sơ là form `POST /logout`.
- [x] Menu người dùng `fragments/user-menu.html`: chưa đăng nhập hiện "Đăng nhập"; đã đăng nhập hiện tên, liên kết theo role và "Đăng xuất". `CurrentUserAdvice` đưa `currentUser` vào mọi trang, không truy vấn DB. Gắn vào header các trang khách của TV2 (Q7).
- [x] Sửa lỗi khi chạy thật "Cannot create a session after the response has been committed": token CSRF tạo ngay đầu request thay vì giữa lúc render trang.
- [x] Test: `CustomerProfileIntegrationTest` 5 test (xem hồ sơ, lưu, validation, thợ không hợp lệ, phân quyền và CSRF, menu header).

## Ghép với dev sau PR #11 (TV5)

- [x] Merge `origin/dev` vào nhánh (không force push). Trùng `AdminRepository`: lấy bản của TV5 (đầy đủ hơn). Bản vá của TV1 trong `BookingServiceImpl`, menu header, form hủy lịch vẫn giữ sau khi gộp tự động.
- [x] `CurrentActorResolver` của TV5 đọc `authenticatedAccountId` và `loggedInCustomerId` do TV1 cung cấp, không cần sửa.
- [x] Mở công khai trang của TV5: `/customer/barbers/{id}`, `/customer/barber-profile`, `/customer/articles/**`, `/customer/barbers/*/fragments/available-slots`. `/api/admin/**` cần ADMIN; `/reviews/**` cần CUSTOMER.
- [x] Form hoàn tiền `admin/payments.html` thêm `th:action` để có token CSRF.
- [x] 5 test của TV5 thêm đăng nhập (`@WithMockUser`) và CSRF; `LocalE2eRenderSmokeTest` mở `/my-appointments` với khách cụ thể vì trang không còn hiện lịch của mọi khách.
- [x] TV5 đã có `CustomerMetricsService` (lượt ghé, chi tiêu): F31 dùng lại.

## Đợt 4: F31 Admin quản lý khách và hạng

- [x] `GET /admin/customers`: danh sách khách 20 dòng/trang, tìm theo tên hoặc SĐT (chấp nhận khoảng trắng, +84), lọc theo hạng và trạng thái tài khoản. Cột: khách, thợ quen, số lượt đến, lần gần nhất, tổng chi tiêu ròng (từ `CustomerMetricsService` của TV5), hạng, tài khoản.
- [x] Gán / bỏ hạng cho từng khách, chỉ hạng đang dùng (Q9). Khóa / mở khóa tài khoản khách (Q11); khách bị khóa đăng nhập thất bại.
- [x] Thêm, sửa, ngừng dùng / dùng lại hạng, chống trùng tên không phân biệt hoa thường, hiện số khách mỗi hạng (Q10).
- [x] Dùng khung giao diện admin chung của TV5 (`admin/fragments`). Thêm nút "Đăng xuất" vào sidebar và menu di động của khung này.
- [x] Sau thao tác quay lại đúng trang và bộ lọc đang xem; chỉ nhận đường dẫn nội bộ `/admin/customers` để tránh chuyển hướng ra ngoài.
- [x] Thêm 3 hạng mặc định vào `002_seed_test_accounts.sql`.
- [x] Test: `AdminCustomerIntegrationTest` 7 test (danh sách, tìm kiếm, lọc, gán hạng, khóa/mở khóa và đăng nhập, quản lý hạng, chỉ ADMIN và CSRF, chặn returnUrl ra ngoài).

## Đợt 3: F03 quên mật khẩu và đăng xuất cổng thợ

Lead review PR #10 (đã merge) báo thiếu F03 và nút đăng xuất `POST` ở cổng thợ. Làm trên nhánh mới `feat/auth-forgot-password` từ `dev`.

- [x] `GET/POST /forgot-password`, `GET/POST /reset-password` (công khai, có CSRF). Hai trang mới `auth/forgot-password.html`, `auth/reset-password.html` cùng phong cách trang đăng nhập.
- [x] `PasswordResetService`: token 32 byte, lưu SHA-256, hạn 15 phút, dùng một lần, vô hiệu token cũ, chống gửi dồn 60 giây, cùng một thông báo cho mọi trường hợp (Q12–Q13).
- [x] `PasswordResetNotifier`: gửi mail SMTP (`spring-boot-starter-mail`), cấu hình qua `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `APP_BASE_URL` (mẫu trong `.env.example`, ví dụ Brevo). Chưa cấu hình thì ghi link ra log.
- [x] Bắt buộc email khi đăng ký và khi lưu hồ sơ; trang đăng nhập có link "Quên mật khẩu?" và thông báo sau khi đổi mật khẩu.
- [x] Cổng thợ: nút "Đăng xuất" (form `POST /logout`) ở header `barber/fragments.html` và trang lịch `schedule/workspace.html` (Q14).
- [x] Test: `PasswordResetIntegrationTest` 6 test (trang công khai, link lấy từ `APP_BASE_URL` dù đổi Host, chỉ lưu hash, cùng thông báo cho SĐT lạ / tài khoản khóa / không email, chống gửi dồn, đổi mật khẩu một lần và mật khẩu cũ hết dùng, token hết hạn, thiếu CSRF). Cập nhật test đăng ký, hồ sơ cho email bắt buộc; test cổng thợ kiểm tra có form đăng xuất.
- [x] Đăng ký Brevo, xác minh email người gửi, điền `.env`, thử gửi mail thật: Brevo báo Delivered và khách đã mở thư (10/12/2026). Brevo tự đổi người gửi `@gmail.com` sang tên miền `brevosend.com`. Lưu ý: gửi tới email không tồn tại sẽ bị hard bounce và Brevo chặn địa chỉ đó cho các lần sau.
- [x] Ghi log lý do bỏ qua yêu cầu đặt lại mật khẩu (SĐT lạ, tài khoản khóa, chưa có email, gửi dồn) và log khi gửi thành công; người dùng vẫn chỉ thấy một thông báo chung.
- [x] Header 6 trang đặt lịch của TV4 (`my-appointments`, `booking`, các bước 2–4, `booking-success`): gắn menu người dùng; link "Quản trị lịch" chỉ hiện với ADMIN (khách bấm vào bị 403).

## Đợt 2 nhóm (task-allocation-phase2): khách tại quầy và dọn UI

Nhánh `fix/tv1-ui-customer`, tách từ `demo`.

- [x] Nút "Thêm khách hàng" và hộp thoại trên `admin/customers.html`, gửi `POST /admin/customers`. Nhập họ tên, SĐT (10 số, bắt đầu bằng 0, không trùng), email (không bắt buộc), mật khẩu ban đầu (6–72 ký tự) và hạng (chỉ hạng đang dùng). Tạo `account` ACTIVE (BCrypt) và `customer` trong một transaction; khách đăng nhập ngay bằng SĐT và mật khẩu đó. Lỗi thì mở lại hộp thoại, giữ dữ liệu đã nhập trừ mật khẩu.
- [x] Thay `rounded-DEFAULT` (Tailwind không sinh class này, nên góc bị vuông 0px) bằng `rounded-xl` (12px, đúng giá trị DEFAULT trong cấu hình) trên 8 trang: `auth/login`, `auth/register`, `auth/forgot-password`, `auth/reset-password`, `customer/dashboard`, `customer/profile`, `customer/portal-fragments`, `admin/customers`.
- [x] Sửa câu chữ: bỏ "ưu đãi thành viên" (chưa có tính năng), "chỉ trong một chạm", "y hệt"; "Đội ngũ Barber" → "Đội ngũ thợ"; nhãn email hồ sơ "nhận hóa đơn" → "dùng để lấy lại mật khẩu"; bỏ dòng sai "Cập nhật tự động khi đặt lịch".
- [x] Test `AdminCustomerIntegrationTest` thêm 3 test: tạo khách và đăng nhập được; chặn SĐT sai / trùng / mật khẩu ngắn / hạng ngừng dùng; chỉ ADMIN có CSRF.

## Còn lại

- [ ] Thử trên trình duyệt với Supabase: đăng ký, đăng nhập 3 role, hồ sơ, đặt lịch đến bước xác nhận, hủy lịch, trang lịch của TV3.

## File thay đổi

| Loại | File |
| --- | --- |
| Mới | `config/SecurityConfig`, `security/` (`AccountPrincipal`, `AuthenticatedAccountFilter`, `RoleRedirectSuccessHandler`, `AuthSessionKeys`, `Roles`), `controller/AuthController`, `controller/CustomerProfileController`, `controller/CurrentUserAdvice`, `service/AuthService`, `service/CustomerService`, `service/AccountUserDetailsService` + `impl/`, `repository/AdminRepository`, `dto/request/RegisterRequest`, `dto/request/ProfileRequest`, `dto/response/CustomerProfileViews`, `exception/AuthException`, `utils/PhoneNumbers`, `templates/fragments/user-menu.html`, test `security/AuthIntegrationTest`, `security/CustomerProfileIntegrationTest` |
| Sửa (TV1) | `pom.xml`, `repository/CustomerRepository`, `templates/auth/login.html`, `templates/auth/register.html`, `templates/customer/profile.html` |
| Sửa (TV4) | `BookingController`, `AdminAppointmentController`, `BookingServiceImpl`, `templates/admin/appointments.html`, `templates/customer/my-appointments.html` |
| Mới (F31) | `controller/AdminCustomerController`, `service/AdminCustomerService` + `impl/`, `repository/CustomerTierRepository`, `dto/request/CustomerTierRequest`, `dto/response/AdminCustomerViews`, `exception/CustomerManagementException`, test `security/AdminCustomerIntegrationTest`; viết lại `templates/admin/customers.html` |
| Sửa (TV5) | `templates/admin/fragments.html` (thêm nút Đăng xuất) |
| Sửa (TV2) | `repository/AccountRepository` (thêm 2 hàm), `templates/customer/catalog-fragments.html` (1 dòng), `AdminServiceIntegrationTest`, `CustomerAndAdminCatalogIntegrationTest`, `ServiceCategoryIntegrationTest` |
| Sửa (TV3) | `ScheduleIntegrationTest`, `BarberPortalIntegrationTest` (2 test chờ 503) |
| Xóa (TV3) | `config/ScheduleWebConfig` |

## Giới hạn hiện tại

- Trang Admin, Barber chưa có menu người dùng; các bạn gắn `~{fragments/user-menu :: userMenu}` vào header của mình (menu giả định nền header tối).
- `templates/index.html` là trang mục lục giao diện từ giai đoạn thiết kế (dùng cho bản xem thử tĩnh trên Vercel). Ứng dụng không hiện trang này: `GET /` chuyển theo role, chưa đăng nhập thì về `/customer/home` của TV2. Nhóm chốt giữ nguyên, không nối dữ liệu.
- Tài khoản bị khóa khi đang đăng nhập vẫn dùng được tới khi đăng xuất hoặc hết hạn session.
- Đổi tên ở hồ sơ chỉ cập nhật header của phiên hiện tại; phiên ở máy khác thấy tên mới sau khi đăng nhập lại.
- Admin tạo lịch hộ chỉ dùng được cho khách đã có tài khoản.
- Tài liệu `schedule-implementation.md` của TV3 vẫn nhắc chặn 503; TV3 cập nhật khi xem lại.

## Kết quả xác minh ngày 10/12/2026

- [x] Sau F03: Maven `test` **97 test, 0 lỗi** (thêm 6 test `PasswordResetIntegrationTest`).
- [x] Sau F31: Maven `test` **91 test, 0 lỗi** (thêm 7 test `AdminCustomerIntegrationTest`).
- [x] Maven `clean` + `test` trên máy TV1 (JDK 21, IntelliJ, H2, không đụng Supabase), sau khi ghép PR #11: **84 test, 0 lỗi** — `ScheduleIntegrationTest` 22, `AuthIntegrationTest` 10, `BarberPortalIntegrationTest` 8, `PaymentAndNotificationIntegrationTest` 7, `CustomerProfileIntegrationTest` 5, `ArticleIntegrationTest` 5, `ReportAndMetricsIntegrationTest` 5, `ReviewBadgeProfileIntegrationTest` 5, `CustomerAndAdminCatalogIntegrationTest` 4, `TimeRangeTest` 4, `AdminServiceIntegrationTest` 3, `ServiceCategoryIntegrationTest` 2, `ScheduleDtoContractTest` 2, `LocalE2eRenderSmokeTest` 1, `contextLoads` 1.
- Lần chạy đầu của đợt 1 có 1 test lỗi: `ScheduleDtoContractTest` yêu cầu mọi `@Service` nằm trong `service.impl`, tên kết thúc `Impl` và có interface cùng tên. Đã tách `AccountUserDetailsService` thành interface + `impl/AccountUserDetailsServiceImpl`.
- [ ] Chưa thử trên trình duyệt với Supabase.

## Cần báo nhóm trước khi merge

- **TV3:** chặn 503 đã gỡ; 2 test sửa sang kiểm tra 401/302/403. `authenticatedAccountId` có thật khi Barber/Admin đăng nhập.
- **TV4:** 4 file được sửa để vá lỗ hổng; không còn chọn khách mặc định; Admin tạo lịch hộ tìm khách theo SĐT (cần xác nhận). Form `POST` mới phải dùng `th:action`.
- **TV2:** header trang khách đã có menu người dùng (sửa 1 dòng `catalog-fragments.html`); 3 test admin thêm đăng nhập ADMIN và CSRF; `GET /` khi chưa đăng nhập về `/customer/home`.
- **TV5:** đã mở công khai các trang hồ sơ thợ, bài viết; form hoàn tiền thêm `th:action`; 5 test thêm đăng nhập và CSRF. `LocalE2eApplication` (chạy demo H2) giờ cần đăng nhập bằng tài khoản demo có mật khẩu BCrypt.
- **TV2, TV5:** trang công khai mới phải thêm vào nhóm "Mọi người" trong `SecurityConfig`; mọi form `POST` và `fetch` ghi dữ liệu phải gửi token CSRF.
- **Người dựng DB:** cho biết unique của `account.phone` và tạo tài khoản ADMIN/BARBER mẫu với hash BCrypt.
