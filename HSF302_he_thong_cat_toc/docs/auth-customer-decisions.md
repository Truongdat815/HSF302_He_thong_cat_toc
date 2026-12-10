# Quyết định nghiệp vụ xác thực và khách hàng — TV1

Ngày ghi nhận: 10/12/2026 (Asia/Ho_Chi_Minh).

Nguồn quyết định: 4 câu trả lời của TV1 trong buổi chốt ngày 10/12/2026. Số Q dưới đây chỉ bộ câu hỏi của buổi này, không phải Q01–Q10 trong mục 8.2 của `System_Flows_and_Entities(1).docx`.

Mục ghi **TV1 đề xuất** là cách TV1 tự chọn khi triển khai vì chưa có quyết định của nhóm. Nhóm có thể đổi; khi đổi, cập nhật tài liệu này trước rồi mới sửa code.

## 1. Quyết định theo từng câu trả lời

| Câu | Quyết định |
| --- | --- |
| Q1 | Dùng **Spring Security**: đăng nhập bằng form, lưu phiên trong session, hash mật khẩu BCrypt, bật CSRF. Thay cho "Auth Interceptor / Session Filter" ghi trong `task-allocation.md` §3. |
| Q2 | Khách xem dịch vụ, thợ, giờ trống và đi qua bước 1–3 của luồng đặt lịch **không cần đăng nhập**. Từ bước 4 (xác nhận), khi gửi đặt lịch và ở trang lịch hẹn của tôi thì **bắt buộc đăng nhập role CUSTOMER**. |
| Q3 | TV1 **sửa trực tiếp** các lỗ hổng phân quyền nằm trong code của TV4, không chỉ ghi lại. Báo TV4 trước khi merge. |
| Q4 | Đợt này làm: tài liệu, nền xác thực chung, F01 (đăng ký), F02 (đăng nhập, đăng xuất). F03, F04, F31 làm ở đợt sau. |

### Bổ sung ngày 10/12/2026: F04 và header chung

| Câu | Quyết định |
| --- | --- |
| Q5 | Số điện thoại trong hồ sơ **chỉ xem, không sửa**, vì là tên đăng nhập. |
| Q6 | "Lần ghé tiệm" và "Lịch sắp tới" **đếm thật từ bảng `appointment`**: hoàn thành = `COMPLETED`; sắp tới = `PENDING`, `CONFIRMED`, `CHECKED_IN`, `IN_PROGRESS` (cùng nhóm trang lịch hẹn của TV4 dùng). |
| Q7 | TV1 **sửa 1 dòng trong `customer/catalog-fragments.html` của TV2**: thay nút "Đăng nhập" cố định bằng menu người dùng dùng chung. Báo TV2. |
| Q8 | Danh sách thợ yêu thích gồm **mọi thợ `ACTIVE`, kèm tên chi nhánh**. |

### Bổ sung ngày 10/12/2026: F31 Admin quản lý khách

| Câu | Quyết định |
| --- | --- |
| Q9 | **Admin tự chọn hạng** cho từng khách (không tự xếp theo chi tiêu). |
| Q10 | Admin **thêm, sửa, ngừng dùng hạng** ngay trên trang Quản lý khách hàng. Ngừng dùng thì khách đang giữ hạng vẫn giữ, không gán mới được. File `002_seed_test_accounts.sql` tạo sẵn 3 hạng: Khách mới, Thân thiết, VIP Gold. |
| Q11 | Admin được **khóa / mở khóa** tài khoản khách (`ACTIVE` / `INACTIVE`). Khách bị khóa không đăng nhập được; phiên đang mở vẫn dùng tới khi hết hạn (giới hạn đã biết). |

Số lượt đến, lần ghé gần nhất và tổng chi tiêu ròng lấy từ `CustomerMetricsService` của TV5, không tự tính lại.

### Bổ sung ngày 10/12/2026: F03 quên mật khẩu (sau review của lead)

| Câu | Quyết định |
| --- | --- |
| Q12 | Gửi link đặt lại mật khẩu **qua email bằng SMTP**. Dùng dịch vụ gửi mail (**Brevo**) với email người gửi đã có sẵn và đã xác minh, không tạo hộp thư mới. Đổi nhà cung cấp chỉ cần sửa `MAIL_*` trong `.env`. |
| Q13 | **Bắt buộc email** khi đăng ký và khi lưu hồ sơ. Tài khoản chưa có email không lấy lại mật khẩu được (nhận cùng thông báo như mọi trường hợp), liên hệ tiệm. |
| Q14 | Cổng thợ có nút **Đăng xuất dạng `POST /logout`** (lead yêu cầu), cả ở trang lịch làm của thợ. |

Cách triển khai F03:
- Nhập SĐT → nếu là tài khoản `ACTIVE` có email: tạo token ngẫu nhiên 32 byte, **chỉ lưu SHA-256** vào `password_reset_token`, hạn **15 phút**, vô hiệu các token cũ còn mở, gửi link.
- Mọi trường hợp (SĐT không có, tài khoản khóa, không email, gửi mail lỗi) đều hiện **cùng một thông báo**, để không dò được SĐT nào đã đăng ký.
- Chống gửi dồn: mỗi tài khoản tối đa 1 mail / 60 giây.
- Link dựng từ `APP_BASE_URL` trong cấu hình, **không lấy từ header Host** của request, để kẻ xấu không đổi được tên miền trong link gửi cho nạn nhân.
- Đặt mật khẩu mới: token đúng, chưa hết hạn, chưa dùng; đổi mật khẩu, đánh dấu `used_at`, vô hiệu mọi token còn mở. Mỗi link dùng một lần.
- Chưa cấu hình `MAIL_HOST` thì không gửi mail, link được ghi ra log (chỉ để thử khi phát triển).
- Mail gửi qua dịch vụ ngoài nhưng ghi người gửi `@gmail.com` có thể vào mục Spam; nhắc người thử kiểm tra Spam.

## 2. Cách hiểu thống nhất để triển khai

### Tài khoản và role

- Bảng `account` không có cột role. Role suy từ việc `account_id` có trong bảng hồ sơ nào. Nếu một account có nhiều hồ sơ, ưu tiên `ADMIN`, rồi `BARBER`, rồi `CUSTOMER` (**TV1 đề xuất**). Account không có hồ sơ nào thì không đăng nhập được.
- Chỉ `status = ACTIVE` đăng nhập được. Mọi giá trị khác đều bị chặn.
- Tên đăng nhập là số điện thoại. Cùng một cách chuẩn hóa dùng cho đăng ký, đăng nhập và Admin tìm khách: bỏ khoảng trắng, dấu chấm, gạch ngang, ngoặc; đổi `+84` hoặc `84` ở đầu thành `0`; kết quả phải khớp `^0\d{9}$`. Ví dụ `+84 901 111 222` được lưu là `0901111222`.
- Mật khẩu 6–72 ký tự (72 là giới hạn của BCrypt), lưu ở `password_hash` dạng BCrypt (`$2a$...`). Dữ liệu mẫu đưa thẳng vào DB cũng phải là hash BCrypt, không để mật khẩu thô.
- Sai số điện thoại, sai mật khẩu hay tài khoản bị khóa đều nhận **cùng một thông báo**, để người ngoài không dò được SĐT nào đã đăng ký.

### Đăng ký khách (F01)

- Nhập họ tên (2–150 ký tự), số điện thoại, email (không bắt buộc, lưu chữ thường), mật khẩu.
- Số điện thoại đã có (kể cả khác cách viết) thì báo lỗi ngay dưới ô số điện thoại.
- Tạo `account` (`ACTIVE`) và `customer` trong **một transaction**. Lỗi ở bước nào thì không bảng nào được ghi.
- Thành công thì chuyển sang trang đăng nhập kèm thông báo; không tự đăng nhập luôn (**TV1 đề xuất**).
- Chỉ khách tự đăng ký qua web. Tài khoản ADMIN và BARBER được tạo ở nơi khác (dữ liệu mẫu hoặc chức năng F06 của TV2).

### Đăng nhập, đăng xuất (F02)

- Sau khi đăng nhập, điều hướng theo thứ tự: trang người dùng đang định mở trước khi bị yêu cầu đăng nhập; nếu là khách đang có bản nháp đặt lịch thì về `/booking/step4`; còn lại về trang theo role.

| Role | Trang sau đăng nhập |
| --- | --- |
| ADMIN | `/admin/appointments` (dashboard của TV5 chưa có route) |
| BARBER | `/barber/dashboard` |
| CUSTOMER | `/my-appointments` |

- Đăng xuất bằng `POST /logout` (có token CSRF), hủy session, về `/login?logout`. Link `GET` không đăng xuất được.

### Hợp đồng với code của thành viên khác

Chỉ backend ghi các giá trị này, không bao giờ lấy từ dữ liệu client gửi lên.

| Tên | Nơi đặt | Kiểu | Khi nào có | Ai đọc |
| --- | --- | --- | --- | --- |
| `loggedInCustomerId` | session | `Long` | Chỉ khi role là CUSTOMER | Controller đặt lịch, lịch hẹn của TV4 |
| `currentUserRole` | session | `ADMIN` / `BARBER` / `CUSTOMER` | Mọi role | TV4 (`isSessionAdmin`) |
| `currentAccountId` | session | `Long` | Mọi role | Dự phòng cho thành viên khác |
| `authenticatedAccountId` | request attribute | `Long` | Mọi request đã đăng nhập | Controller của TV3 |
| `_csrf` | request attribute | token | Mọi trang | Form `th:action`, meta `csrf-token` của TV3 |

Các tên này khai báo trong `security/AuthSessionKeys.java`. Muốn đổi tên phải sửa ở đó và báo người đang đọc.

### Bảng phân quyền

Luật đầu tiên khớp sẽ được dùng. Đường dẫn không có trong bảng thì **bắt buộc đăng nhập** (mặc định chặn).

| Đường dẫn | Ai được vào |
| --- | --- |
| `/login`, `/register`, `/error`, `/favicon.svg`, `/css/**`, `/js/**`, `/img/**` | Mọi người |
| `/api/schedule/catalog`, `/api/schedule/availability`, `/customer/booking-step3-time` | Mọi người (TV3 yêu cầu) |
| `GET /`, `GET /booking`, `/booking/step2`, `/booking/step3`, `/api/booking/slots`; `POST /booking/step1..3` | Mọi người (Q2) |
| `/booking/step4`, `/booking/confirm`, `/booking/confirm-multi-stage`, `/my-appointments/**` | CUSTOMER |
| `/booking/success/**`, `/booking/ics/**` | CUSTOMER hoặc ADMIN, và chỉ lịch hẹn của chính khách đó |
| `/admin/**`, `/api/schedule/admin/**`, Swagger (`/swagger-ui/**`, `/v3/api-docs/**`) | ADMIN |
| `/barber/**`, `/api/barber/**`, `/api/schedule/barber/**` | BARBER |

- Chưa đăng nhập: API (`/api/**`) trả **401**, trang HTML chuyển về `/login`.
- Đăng nhập nhưng sai role: **403**.
- Trang công khai mới (ví dụ `customer/home`, `services`, `barbers` của TV2) phải được thêm vào nhóm "Mọi người" trong `config/SecurityConfig.java`, nếu không người chưa đăng nhập sẽ bị chuyển về `/login`.

### CSRF

- Form `POST` viết bằng `th:action` tự có ô ẩn `_csrf`. Form mà JavaScript đổi `action` lúc chạy vẫn phải có `th:action` để có token.
- `fetch` gửi `PUT`/`POST`/`DELETE` phải kèm header lấy từ meta `csrf-token` và `csrf-header`. TV3 đã làm sẵn trong `barber/fragments.html`, `schedule/workspace.html`.
- Thiếu token: **403**.

### Lỗ hổng đã xử lý

| # | Lỗ hổng | Cách xử lý | File |
| --- | --- | --- | --- |
| 1 | Chưa đăng nhập vào `/my-appointments` thấy lịch hẹn của **mọi khách** | Route cần CUSTOMER; service trả danh sách rỗng khi không có khách | `SecurityConfig`, `BookingServiceImpl.getCustomerAppointments` |
| 2 | Đặt lịch không có ID khách thì gán cho **khách đầu tiên trong DB** | Bắt buộc có ID khách, không còn chọn mặc định | `BookingServiceImpl.resolveCustomer` |
| 3 | Form đặt lịch nhận `customerId` do client gửi, có thể đặt dưới tên người khác | Luôn lấy ID khách từ session | `BookingController` (2 hàm xác nhận) |
| 4 | Kiểm tra chủ lịch hẹn bị bỏ qua khi ID khách là `null` (hủy, đổi giờ, đặt lại, xuất `.ics`) | `null` được coi là không có quyền | `BookingServiceImpl` (4 chỗ) |
| 5 | Ai biết mã lịch hẹn cũng xem được trang đặt thành công | Chỉ chủ lịch hẹn hoặc Admin; người khác nhận 404 | `BookingController.showBookingSuccess` |
| 6 | `/admin/appointments` không có kiểm tra quyền | Cần ADMIN | `SecurityConfig` |
| 7 | Admin tạo lịch hộ cũng rơi vào lỗi #2 | Tìm khách theo số điện thoại liên hệ; không có tài khoản thì báo lỗi (**TV1 đề xuất**, cần TV4 xác nhận) | `AdminAppointmentController` |
| 8 | Trang, API của TV3 đang trả 503 chờ xác thực | Thay bằng phân quyền thật; `authenticatedAccountId` lấy từ người đã đăng nhập, request attribute do client đặt bị xóa trước | Xóa `ScheduleWebConfig`, thêm `AuthenticatedAccountFilter` |
| 9 | Hai form hủy lịch không có token CSRF (đổi `action` bằng JS) | Thêm `th:action` để có ô `_csrf` | `admin/appointments.html`, `customer/my-appointments.html` |

## 3. Điểm còn mở

| Mục | Cần ai | Ảnh hưởng |
| --- | --- | --- |
| `account.status` có những giá trị nào ngoài `ACTIVE`; cột `phone` trên Supabase có ràng buộc unique không | Người dựng DB | Không có unique thì hai người đăng ký cùng lúc cùng SĐT có thể đều thành công |
| Tài khoản ADMIN, BARBER mẫu với hash BCrypt | TV2 (F06) hoặc người dựng DB | Chưa có thì không thử được cổng Admin, Barber |
| Tài khoản Brevo và email người gửi đã xác minh; điền `MAIL_*` vào `.env` của người chạy demo | TV1 | Chưa điền thì F03 chỉ ghi link ra log |
| Menu người dùng (`fragments/user-menu.html`) mới gắn vào header các trang khách của TV2 và trang hồ sơ | TV2–TV5 tự gắn vào header của mình | Trang Admin, Barber chưa có nút đăng xuất |
| Tài khoản bị khóa khi đang đăng nhập vẫn dùng được tới khi đăng xuất hoặc hết hạn session | Cả nhóm | Giới hạn đã biết của đợt này |

## 4. Kịch bản nghiệm thu

- Đăng ký với `+84 901 111 222` tạo đủ `account` và `customer`, SĐT lưu `0901111222`, mật khẩu trong DB là hash.
- Đăng ký lại cùng số với cách viết khác bị từ chối; không có bản ghi nào được tạo thêm.
- Họ tên dưới 2 ký tự, mật khẩu dưới 6 ký tự hiện lỗi đúng ô; dữ liệu đã nhập (trừ mật khẩu) được giữ lại.
- Gửi form không có token CSRF bị 403.
- Khách đăng nhập về `/my-appointments`; Admin về `/admin/appointments`; Barber về `/barber/dashboard`.
- Sai mật khẩu, SĐT không tồn tại và tài khoản `INACTIVE` đều hiện cùng một thông báo.
- Chưa đăng nhập: `/my-appointments`, `/admin/**`, `/barber/**`, `/booking/step4` chuyển về `/login`; `/api/barber/**`, `/api/schedule/admin/**` trả 401.
- Khách vào `/admin/**` hoặc `/barber/**` bị 403; Admin vào `/barber/**` bị 403.
- Khách chọn giờ ở bước 3 rồi bị yêu cầu đăng nhập, đăng nhập xong quay lại bước 4 với lựa chọn cũ.
- Gửi `customerId` của người khác trong form đặt lịch vẫn tạo lịch cho chính người đang đăng nhập.
- Mở `/booking/success/{mã}` của người khác nhận 404.
- Admin tạo lịch hộ với SĐT chưa đăng ký nhận thông báo lỗi, không tạo lịch.
- Barber đã đăng nhập mở được trang lịch của TV3; các thao tác `PUT`/`POST` trên trang vẫn chạy (token CSRF được gửi).
