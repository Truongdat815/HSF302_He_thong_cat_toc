# Kế hoạch Phân công Task (TV1 – TV5) — Barbershop Appointment Booking System

**Dự án:** `HSF302_he_thong_cat_toc` (Spring Boot 4.2 + JPA + Thymeleaf + Supabase PostgreSQL)  
**Package gốc:** `com.BarbershopAppointmentBooking.mvc`  
**Hiện trạng nền tảng:** Đã kết nối Supabase PostgreSQL qua `.env` và đã tạo sẵn 32 Entity trong `entity/` (trên nhánh `feature/base-config-set-up`).  
**Phạm vi tài liệu đối chiếu:** Barbershop Logical Data Model — **32 bảng**, **45 quan hệ FK**, **34 luồng nghiệp vụ (`F01`–`F34`)**, **32 màn hình HTML** trong `src/main/resources/templates/`.

> [!IMPORTANT]
> **Chiến lược chia task (Fullstack theo phân hệ):**  
> Giao diện tĩnh (HTML/CSS/JS) đã có sẵn trong `templates/`. Mỗi thành viên phụ trách **trọn gói Backend + nối Frontend Thymeleaf** cho cụm tính năng của mình để đảm bảo **không đụng file template**, **không đụng Controller** và hạn chế tối đa Git conflict.

---

## 1. Tổng quan phân bổ TV1 – TV5 (2 Dễ – 3 Khó, phủ 32/32 bảng & 34/34 flows)

| Thành viên | Phân hệ phụ trách | Số bảng | Flows phụ trách | Màn hình HTML (`templates/`) | Độ khó |
| :--- | :--- | :---: | :--- | :--- | :---: |
| **TV1** | **Auth, Account, Session & Customer** | 5 | `F01`, `F02`, `F03`, `F04`, `F31` | `index`, `auth/*`, `customer/profile`, `admin/customers` (5 trang) | **Dễ** |
| **TV2** | **Catalog: Service, Stage, Skill, Level & Giá** | 9 | `F06`, `F07`, `F08`, `F09`, `F12`, `F27` | `customer/home`, `services`, `barbers`, `admin/barbers`, `services` (5 trang) | **Dễ** |
| **TV3** | **Branch, Schedule, Leave & Barber Portal** | 6 | `F05`, `F10`, `F11`, `F14`, `F19`, `F22`, `F32` | Toàn bộ `barber/*`, `admin/schedules`, `states/barber-day-off`, `slots-booked` (8 trang) | **Khó** |
| **TV4** | **Core Booking Engine & Appointment Lifecycle** | 4 | `F15`, `F16`, `F17`, `F18`, `F20`, `F21`, `F30`, `F33`, `F34` | `customer/booking*`, `my-appointments`, `admin/appointments` | **Khó** |
| **TV5** | **Payment, Review, Badge, Article & Reports** | 8 | `F13`, `F23`, `F24`, `F25`, `F26`, `F28`, `F29` | `customer/barber-profile`, `admin/dashboard`, `reports` + UI Article/Badge (3+ trang) | **Khó** |

---

## 2. Sơ đồ phụ thuộc giữa các phân hệ

```mermaid
flowchart LR
    BASE["Nền có sẵn: Supabase DB + 32 Entities (dev)"]
    TV1["TV1 (Dễ): Auth & Customer"]
    TV2["TV2 (Dễ): Catalog, Services & Levels"]
    TV3["TV3 (Khó): Branch, Schedule & Barber Portal"]
    TV4["TV4 (Khó): Core Booking Engine"]
    TV5["TV5 (Khó): Payment, Review, Badge & Reports"]

    BASE --> TV1
    BASE --> TV2
    BASE --> TV3
    TV1 --> TV4
    TV2 --> TV4
    TV3 --> TV4
    TV4 --> TV5
    TV2 --> TV5
```

---

## 3. Chi tiết công việc từng thành viên (Backend + Frontend Thymeleaf)

### TV1 — Auth, Account, Session & Customer *(Độ khó: Dễ)*
**Mục tiêu:** Làm xác thực đăng nhập/đăng ký, phân quyền 3 role theo Session (`BR14`), tách layout dùng chung và quản lý hồ sơ khách hàng.

- **Tables sở hữu (5):** `account`, `customer`, `admin`, `customer_tier`, `password_reset_token`.
- **Hạ tầng chung nhỏ (làm đầu Sprint 1):**
  - Tạo Auth Interceptor / Session Filter phân quyền `ADMIN` / `BARBER` / `CUSTOMER` (`BR14`) và helper hash mật khẩu.
  - Chuẩn hóa Thymeleaf fragments dùng chung (header/sidebar) và sửa đường dẫn tĩnh `../../static/...` $\rightarrow$ `th:src="@{/img/...}"`, `th:href="@{/css/...}"`.
- **Backend + Flows (5):**
  - `F01`: Đăng ký Customer (chuẩn hóa SĐT, kiểm tra trùng, hash mật khẩu, tạo `account` + `customer` trong 1 transaction).
  - `F02`: Đăng nhập/Đăng xuất (kiểm tra `status = ACTIVE`, suy role từ profile `admin`/`barber`/`customer`, điều hướng đúng portal).
  - `F03`: Quên mật khẩu (tạo token hash một lần trong `password_reset_token`, kiểm tra hạn dùng & cập nhật mật khẩu).
  - `F04`: Khách cập nhật hồ sơ cá nhân, chọn `favorite_barber`, lưu `default_hair_note`.
  - `F31`: Admin quản lý danh sách khách hàng, tìm kiếm, xem số lượt ghé/chi tiêu ròng và gán `customer_tier`.
- **Frontend Thymeleaf (5 trang):**
  - `index.html`, `auth/login.html`, `auth/register.html`, `customer/profile.html`, `admin/customers.html`.

---

### TV2 — Catalog, Services, Stages, Levels & Public Discovery *(Độ khó: Dễ)*
**Mục tiêu:** Quản lý danh mục dịch vụ, quy trình các giai đoạn (`service_stage`), năng lực thợ, bảng giá theo cấp bậc và trang khám phá công khai.

- **Tables sở hữu (9):** `service_category`, `service`, `service_stage`, `specialty`, `barber_specialty`, `barber_service`, `barber_level`, `service_level_price`, `certification`.
- **Backend + Flows (6):**
  - `F06`: Admin thêm/sửa/ngừng hoạt động hồ sơ thợ (`barber` thuộc `branch`), gắn chuyên môn (`barber_specialty`), dịch vụ làm được (`barber_service`) và `barber_level` (không xóa lịch sử `BR12`).
  - `F07`: Admin CRUD `service_category`, `service` (kể cả `is_combo`) và các `service_stage` theo thứ tự, thời lượng, gap (bắt buộc $\ge 1$ stage trước khi `ACTIVE`).
  - `F08`: Quản lý `barber_level` và bảng giá `service_level_price` (unique theo `service_id`, `barber_level_id`); cung cấp `PricingService` cho TV4 tra giá khi đặt lịch (`BR08`).
  - `F09`: Lưu & Admin duyệt chứng nhận nghề nghiệp `certification` (`PENDING`/`VERIFIED`/`REJECTED`, kiểm tra `expires_on`).
  - `F12`: Tìm kiếm/lọc dịch vụ và thợ theo branch, category, từ khóa, giá theo cấp bậc, thời lượng tổng từ `service_stage`, phân trang.
  - `F27`: Hiển thị xu hướng dịch vụ/thợ nổi bật trên trang chủ (đếm từ `appointment_service` & `DISTINCT appointment`, không phóng đại do nhiều stage).
- **Frontend Thymeleaf (5 trang):**
  - `customer/home.html`, `customer/services.html`, `customer/barbers.html`, `admin/barbers.html`, `admin/services.html`.

---

### TV3 — Branch, Schedule, BarberLeave & Barber Portal *(Độ khó: Khó)*
**Mục tiêu:** Quản lý giờ mở cửa chi nhánh, lịch làm việc của thợ, duyệt nghỉ phép, thuật toán tính giờ trống và toàn bộ cổng làm việc của thợ.

**Quyết định nghiệp vụ cập nhật:** [schedule-decisions.md](schedule-decisions.md). Admin phân lịch cho Barber và quản lý cấu hình riêng từng branch. Barber không tự sửa lịch làm; thay đổi/thu hồi nghỉ cần liên hệ quản lý để Admin xử lý. Q4 chấp nhận quy tắc cùng bộ type/status tại §5.1; riêng `PENDING` chờ thanh toán giữ chỗ 15 phút (Q11). Đặt trước tối đa 2 tuần, tương đương 14 ngày (Q12).

- **Tables sở hữu (6):** `branch`, `branch_schedule`, `barber`, `schedule_template`, `barber_leave`, `barber_schedule`.
- **Backend + Flows (7):**
  - `F05`: Admin CRUD chi nhánh `branch` và lịch `branch_schedule` (`OPEN`/`CLOSED`; kiểm tra booking bị ảnh hưởng nếu đổi giờ).
  - `F10`: Admin cấu hình mẫu tuần `schedule_template` (`WORKING`/`BREAK`) có ngày hiệu lực, giữ lịch sử và sinh `barber_schedule` theo khoảng truy vấn (chống trùng theo unique `(schedule_template_id, starts_at)`); Admin quản lý lịch bận `PERSONAL`. Cho nhiều khoảng không chồng nhau cùng loại; `BREAK` nằm trong `WORKING`, ca nằm trong giờ mở cửa. Chỉ thay lịch tương lai sau khi xử lý booking bị ảnh hưởng qua TV4 và kiểm tra lại trước khi lưu; không tự hủy/đổi thợ.
  - `F11`: Thợ gửi `BarberLeave` vào bảng `barber_leave` (`PENDING`) với khoảng bắt đầu/kết thúc rõ ràng, có thể qua nhiều ngày. Chặn khoảng đã kết thúc hoặc giao đơn `PENDING`/`APPROVED` của cùng thợ; không thêm hạn báo trước. Admin duyệt (`APPROVED` $\rightarrow$ tạo `LEAVE ACTIVE` sau khi xử lý booking bị ảnh hưởng qua TV4 và kiểm tra lại trước khi lưu; `PENDING`/`REJECTED` không khóa lịch). Admin xử lý thu hồi và cập nhật khóa lịch tương ứng, giữ lịch sử.
  - `F14`: **Thuật toán tính giờ trống (`ScheduleService` cung cấp cho TV4)** theo `BR01`:
    `available = (OPEN ∩ WORKING) - (CLOSED ∪ BOOKING ∪ BREAK ∪ LEAVE ∪ PERSONAL ACTIVE)`.  
    Trả về danh sách slot khả dụng hoặc trạng thái hết chỗ / thợ nghỉ. Bước chọn giờ bắt đầu 30 phút, loại giờ đã qua, kiểm tra đủ duration; không thêm buffer/hạn báo trước. TV2/TV4 cung cấp thợ đủ điều kiện và duration; TV3 tính cho các ứng viên/ngày được yêu cầu. Đặt trước tối đa 14 ngày; kiểm tra giới hạn khi tìm slot và khi lưu đặt/đổi lịch. Booking thành công thêm khoảng `BOOKING` liên kết detail trong ca, không chuyển cả ca `WORKING` thành `BOOKING`.
  - `F19`: Xác nhận tự động khi khách thanh toán đủ cọc đúng hạn: chuyển các phần `PENDING` hợp lệ của appointment/dịch vụ/buổi/phân công sang `CONFIRMED`, giữ `BOOKING ACTIVE`. Barber không xác nhận tay; không có bước nhận/từ chối thủ công trong luồng này. Callback lặp không lùi trạng thái, không hồi sinh lịch đã hủy/hết hạn. TV5 ghi payment đã xác minh rồi gọi service TV3.
  - `F22`: Thợ bắt đầu phục vụ (`IN_PROGRESS`) và hoàn thành (`COMPLETED`) từng `appointment_detail`, roll-up trạng thái lên buổi/dòng/đơn (`BR06`).
  - `F32`: Thợ cập nhật hồ sơ cá nhân (`avatar_url`, `bio`, `instagram_url`) và thêm/sắp xếp ảnh `barber_portfolio`.
- **Frontend Thymeleaf (8 trang):**
  - `barber/dashboard.html`, `barber/calendar.html`, `barber/schedule.html`, `barber/profile.html`, `barber/appointment-detail.html`
  - `admin/schedules.html`
  - `states/barber-day-off.html`, `states/slots-booked.html`

---

### TV4 — Core Booking Engine & Appointment Lifecycle *(Độ khó: Khó)*
**Mục tiêu:** Xây dựng toàn bộ luồng đặt lịch (1 dịch vụ, nhiều dịch vụ, nhiều giai đoạn), chống đặt trùng giờ song song, đổi lịch, hủy lịch, đặt lại và xuất lịch `.ics`.

- **Tables sở hữu (4):** `appointment`, `appointment_service`, `appointment_schedule`, `appointment_detail` *(gọi Service của TV3 để khóa/nhả `barber_schedule` loại `BOOKING`)*.
- **Backend + Flows (9):**
  - `F15`: Đặt 1 buổi hoặc nhiều dịch vụ — chốt giá `agreed_price` + snapshot liên hệ & chính sách hủy. **Chống double booking**: khóa Pessimistic Lock các dòng `barber` theo thứ tự `barber_id` tăng dần $\rightarrow$ kiểm tra lại overlap $\rightarrow$ ghi đơn + `BOOKING` trong 1 transaction.
  - `F16`: Đặt dịch vụ nhiều giai đoạn (`service_stage`) ở nhiều ngày/nhiều thợ — kiểm tra đủ stage bắt buộc, đúng thứ tự và `minimum_gap_minutes` (`BR03`), không cộng lặp giá gói (`BR08`).
  - `F17`: Chế độ "Bất kỳ thợ nào" — tìm thợ cùng branch có đủ năng lực, chọn giờ sớm nhất còn trống (tie-break theo `barber_id` nhỏ nhất), gán `barber_id` cụ thể trước khi commit.
  - `F18`: Danh sách & chi tiết lịch hẹn cho Customer (`my-appointments` tách sắp tới/lịch sử) và Admin (`admin/appointments` lọc theo ngày, thợ, trạng thái).
  - `F20`: Đổi ngày/giờ/thợ nguyên tử — kiểm tra chính sách hủy/đổi (`BR07`), khóa cả thợ cũ & thợ mới, loại trừ chính `BOOKING` đang sửa khi check overlap, rollback nếu xung đột.
  - `F21`: Hủy lịch theo hạn hủy (khách $\ge 120$ phút; Admin can thiệp có lý do), giải phóng `barber_schedule(BOOKING -> CANCELLED)`, giữ nguyên phần đã `COMPLETED`.
  - `F30`: Đặt lại từ lịch sử (copy dịch vụ & thợ sang luồng đặt mới, kiểm tra lại giá/năng lực/slot hiện tại).
  - `F33`: Xuất file `.ics` (iCalendar) cho từng `appointment_schedule`.
  - `F34`: Xử lý trạng thái rỗng và lỗi tranh chấp slot khi đặt song song.
- **Frontend Thymeleaf:**
  - `customer/booking.html`, `customer/booking-step2-barber.html`, `customer/booking-step3-time.html`, `customer/booking-step4-confirm.html`, `customer/booking-success.html`, `customer/my-appointments.html`
  - `admin/appointments.html`
  - Các hộp thoại/trạng thái ghép vào trang trên: `states/booking-error.html`, `states/cancel-dialog.html`, `states/reschedule-conflict.html`, `states/empty-state.html`, `states/tables-empty-loading.html`

---

### TV5 — Payment, Reviews, Badges, Articles, Notifications & Reports *(Độ khó: Khó)*
**Mục tiêu:** Hoàn thiện thu/hoàn tiền phân bổ theo dịch vụ, đánh giá thợ, tính danh hiệu Kéo Vàng/Bạc, bài viết, thông báo outbox và báo cáo KPI cho Admin.

- **Tables sở hữu (8):** `payment`, `payment_allocation`, `review`, `badge_rule`, `barber_portfolio` *(view công khai)*, `article`, `article_service`, `notification`.
- **Backend + Flows (7):**
  - `F13`: Trang hồ sơ công khai của thợ — tổng hợp `review` (`PUBLISHED`) tính điểm trung bình, số lượt đánh giá, phân bố 1–5 sao, danh sách comment, portfolio ảnh, chứng nhận `VERIFIED` và danh hiệu hiện tại.
  - `F23`: Ghi nhận thanh toán (`COLLECTION`) và hoàn tiền (`REFUND` trỏ `original_payment_id`) có `idempotency_key`, ghi `payment_allocation` phân bổ vào từng `appointment_service` (`SUM(allocation.amount) == payment.amount` khi `SUCCEEDED` — `BR09`).
  - `F24`: Khách viết review 1–5 sao & comment cho từng `appointment_detail` đã `COMPLETED` (unique 1 review/detail); Admin kiểm duyệt chuyển `PUBLISHED` / `HIDDEN`.
  - `F25`: Admin cấu hình `badge_rule` (Kéo Vàng / Kéo Bạc với `minimum_review_count`, `minimum_average_rating`, `rank_order`) và tính danh hiệu động (`BR10`).
  - `F26`: Admin CRUD & xuất bản bài viết `article` (`DRAFT`/`PUBLISHED`/`ARCHIVED`) gắn dịch vụ qua `article_service`; khách đọc bài và chuyển sang đặt dịch vụ.
  - `F28`: Admin Dashboard & Báo cáo vận hành — tính KPI lượt đặt, tỷ lệ hủy/hoàn thành, doanh thu thu ròng theo `service_category` từ `payment_allocation` (tính tổng từng tập trước khi join để tránh nhân đôi `BR13`).
  - `F29`: Bảng `notification` outbox — cung cấp `NotificationService.enqueue(...)` cho TV4 gọi sau khi đặt/đổi/hủy lịch + Scheduled job giả lập gửi/cập nhật trạng thái `SENT`/`CANCELLED`.
- **Frontend Thymeleaf (3 trang có sẵn + bổ sung UI thiếu):**
  - `customer/barber-profile.html`, `admin/dashboard.html`, `admin/reports.html`
  - Bổ sung UI chưa có trong prototype: quản lý **Article** (`admin/articles.html`, `customer/article-detail.html`) và cấu hình **Badge Rule** (`admin/badges.html`).

---

## 4. Lộ trình triển khai 3 Sprint

- **Sprint 1 — Luồng cốt lõi (MVP chạy được end-to-end):**
  - **TV1:** Session Auth + Layout chung + `F01`, `F02`, `F04`.
  - **TV2:** `F06`, `F07`, `F12` (Catalog dịch vụ 1 stage + thợ + Home).
  - **TV3:** `F05`, `F10`, `F14` (Lịch mở cửa + Ca thợ + Tìm giờ trống).
  - **TV4:** `F15`, `F18`, `F21` (Đặt lịch 1 buổi + Xem lịch + Hủy lịch).
  - **TV5:** `F23` (Thu tiền cơ bản), `F24` (Viết review), `F28` (Dashboard KPI cơ bản).
- **Sprint 2 — Nghiệp vụ nâng cao (Đạt chuẩn Spec):**
  - **TV1:** `F03` (Quên mật khẩu), `F31` (Quản lý khách & hạng).
  - **TV2:** `F08` (Giá theo level), `F09` (Chứng nhận), `F27` (Xu hướng).
  - **TV3:** `F11` (Xin nghỉ & duyệt nghỉ), `F19` (Tự xác nhận sau cọc), `F22` (Bắt đầu/Hoàn thành), `F32` (Portfolio).
  - **TV4:** `F16` (Nhiều stage nhiều ngày), `F17` (Bất kỳ thợ nào), `F20` (Đổi lịch nguyên tử + khóa Pessimistic Lock).
  - **TV5:** `F13` (Hồ sơ thợ đầy đủ), `F25` (Danh hiệu Kéo Vàng/Bạc), `F28` (Báo cáo doanh thu theo category).
- **Sprint 3 — Hoàn thiện, Tiện ích & Kiểm thử:**
  - `F26` (Bài viết), `F29` (Notification outbox), `F30` (Đặt lại), `F33` (Xuất `.ics`), `F34` (Trạng thái lỗi/rỗng).
  - Test song song (2 người bấm đặt cùng 1 slot 1 thợ $\rightarrow$ 1 thành công, 1 rollback).
  - Gỡ sạch `mock-db.js` / `demo-mock.js` khỏi toàn bộ trang HTML.

---

## 5. Quy tắc Git & Chốt nhanh trước khi code

1. **Nhánh Git (tách từ `dev` sau khi merge bộ Entity):**
   - **TV1:** `feat/auth-customer`
   - **TV2:** `feat/catalog-service`
   - **TV3:** `feat/schedule-barber`
   - **TV4:** `feat/booking-core`
   - **TV5:** `feat/payment-report`
2. **6 điểm mở (§8.2 PDF) cần thống nhất nhanh trong nhóm:**
   - **Q04:** Ngưỡng Kéo Vàng / Kéo Bạc (VD: Bạc $\ge 10$ review & $\ge 4.5\star$; Vàng $\ge 30$ review & $\ge 4.8\star$).
   - **Q05:** Chốt giá theo `pricing_barber` chính khi nhiều thợ cùng làm 1 dịch vụ nhiều stage.
   - **Q07 — đã cập nhật:** Barber không xác nhận tay; khách hoàn tất cọc đúng hạn thì booking được xác nhận tự động. Thay đổi phân công sau đó do quản lý/TV4 điều phối, không tự hủy hoặc đổi thợ.
   - **Q08:** Chốt phương thức thanh toán MVP và điều kiện áp dụng cọc với TV4/TV5. Chỗ giữ chờ thanh toán/cọc có thời hạn 15 phút từ khi giữ chỗ thành công; hết hạn chưa hoàn tất khoản thanh toán cần thiết thì nhả chỗ. Không mặc định mọi booking đều phải đặt cọc hoặc mọi `PENDING` đều hết hạn.
   - **Q09:** Kênh gửi thông báo / quên mật khẩu (MVP lưu outbox DB + log console hoặc Email SMTP).
   - **Q10:** Khoảng thời gian tính xu hướng `F27` (VD: 30 ngày gần nhất).

---

## 6. Hợp đồng giao tiếp BE $\leftrightarrow$ FE giữa TV1 – TV5

| Trang FE (Chủ sở hữu) | Cần dữ liệu / hành động từ ai? | Hợp đồng Service / URL cần cung cấp |
| :--- | :--- | :--- |
| `customer/home.html`, `barbers.html` **(TV2)** | **TV5** (sao, số review, badge) | `ReviewQueryService.getBarberStats(barberId)` $\rightarrow$ `{avgRating, reviewCount, badgeName}` |
| `customer/booking*.html` **(TV4)** | **TV2** (dịch vụ, stage, giá theo level) | `PricingService.resolvePrice(serviceId, barberId)` & `CatalogService.getActiveStages(serviceId)` |
| `customer/booking-step3-time.html` **(TV4)** | **TV3** (slot trống, ngày nghỉ) | `ScheduleService.getAvailableSlots(branchId, barberId, date, durationMinutes)` |
| `customer/booking-step4-confirm.html` **(TV4)** | **TV5** (gửi thông báo sau commit) | `NotificationService.enqueue(scheduleId, type)` |
| `customer/my-appointments.html` **(TV4)** | **TV5** (viết review đơn đã xong) | Link/form gửi sang `POST /reviews` (kèm `appointmentDetailId`) |
| `admin/appointments.html` **(TV4)** | **TV5** (ghi nhận thu/hoàn tiền) | Nút/modal thu tiền gửi sang `POST /admin/payments` (kèm `appointmentId`) |
| `customer/barber-profile.html` **(TV5)** | **TV2** (level/specialty), **TV3** (slot trống), **TV4** (đặt lịch) | Gọi `CatalogService`, `ScheduleService`, nút đặt lịch link tới `/booking?barberId={id}` |
| `admin/customers.html` **(TV1)** | **TV4/TV5** (lượt ghé & chi tiêu ròng) | `CustomerMetricsService.getVisitAndSpend(customerId)` |

> **Lưu ý khi chuyển HTML mẫu sang Thymeleaf:**
> 1. Đổi toàn bộ đường dẫn tĩnh `../../static/img/...`, `../../static/css/...` sang `th:src="@{/img/...}"`, `th:href="@{/css/...}"` và bỏ `mock-db.js` khi trang đã nối DB thật.
> 2. 7 file trong `templates/states/` là mẫu trạng thái UI / Modal để ghép `th:if` vào các trang chính, không cần tạo 7 Controller riêng.
