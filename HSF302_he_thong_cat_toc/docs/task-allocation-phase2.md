# Kế hoạch Phân công Task Đợt 2 (TV1 – TV5) — Review & Nâng cấp Nghiệp vụ

**Dự án:** `HSF302_he_thong_cat_toc` (Spring Boot 4.2 + JPA + Thymeleaf + PostgreSQL)  
**Nhánh làm việc gốc:** `demo`  
**Đối chiếu phân công cũ:** [task-allocation.md](task-allocation.md)  
**Nguyên tắc phân công:** Ai từng phụ trách phân hệ nào thì tiếp tục sửa/nâng cấp đúng phân hệ đó; thành viên ít task nghiệp vụ hơn sẽ hỗ trợ dọn UI/chính tả ở các file độc lập để **tránh Git conflict**.

---

## PHẦN A — CHỐT NGHIỆP VỤ CHI TIẾT CHO CÁC LUỒNG THAY ĐỔI LỚN

### 1. Luồng tính lương & hoa hồng thợ mới

#### 1.1. Nguyên tắc cốt lõi
- **Không trả lương cứng theo giờ trống**: Thu nhập thợ phát sinh từ các dịch vụ / combo đã hoàn thành trong tháng.
- **1 Combo = 1 Thợ duy nhất đảm nhiệm trọn gói**:
  - Bỏ cơ chế chia nhỏ công đoạn của cùng 1 combo cho nhiều thợ khác nhau.
  - Khi khách đặt 1 Combo (ví dụ *Combo Cắt + Uốn + Nhuộm 500.000 đ*), chỉ **1 thợ duy nhất** đủ chuyên môn đảm nhiệm trọn gói combo đó và nhận trọn hoa hồng tính trên giá combo (không tách từng stage lẻ chia nhiều người).
- **Công thức tính `% hoa hồng cuối cùng` của thợ trong tháng**:
  $$\text{Tỷ lệ cuối (\%)} = \text{Tỷ lệ cơ bản theo dịch vụ/công đoạn} + \text{Thưởng theo số ca/giờ làm trong tháng} + \text{Thưởng theo Danh hiệu} + \text{Thưởng theo Trình độ}$$

#### 1.2. Các thành phần tham số cấu hình
1. **Tỷ lệ cơ bản theo dịch vụ/combo & thợ** (VD: Cắt tóc thường `25%`, Combo `30%`).
2. **Bậc thưởng theo số ca/giờ làm trong tháng** (do Admin cấu hình ngưỡng):
   - Dưới 10 ca trong tháng: `+0%` (mức cơ bản).
   - Từ 10 đến 19 ca trong tháng: `+5%`.
   - Từ 20 ca trở lên trong tháng: `+10%`.
3. **Thưởng theo Danh hiệu (`BadgeRule`)**:
   - Ví dụ: *Thợ Triển Vọng* `+1%`, *Cây Kéo Bạc* `+3%`, *Cây Kéo Vàng* `+6%` (lấy động theo danh hiệu hiện tại của thợ).
4. **Thưởng theo Trình độ (`BarberLevel`)**:
   - Ví dụ: *Stylist* `+0%`, *Senior Barber* `+3%`, *Master Barber* `+5%`.

#### 1.3. Ràng buộc Validate BẮT BUỘC — Không bao giờ vượt quá 100%
- **Chặn ngay lúc lưu cấu hình (Frontend + Backend)**:
  - Mọi tham số `%` phải thỏa `0 <= value <= 100`.
  - Khi lưu bất kỳ tỷ lệ cơ bản / bậc ca / thưởng danh hiệu / thưởng trình độ nào, backend bắt buộc tính tổng tối đa có thể đạt (`maxPossiblePercent`):
    `maxBaseRate + maxShiftTierBonus + maxBadgeBonus + maxLevelBonus <= 100%`
    Nếu vượt `100%` → từ chối lưu và trả thông báo lỗi rõ ràng.
- **Lớp bảo vệ thứ 2 lúc tính hoa hồng thực tế (`PayrollServiceImpl`)**:
  - Luôn đảm bảo `effectivePercent <= 100%` và `commissionAmount <= agreedPrice`.

#### 1.4. UX Cấu hình tỷ lệ hàng loạt (`admin/payroll.html`)
- **Chế độ 1 (Theo Dịch vụ/Combo → nhiều Thợ)**: Chọn 1 dịch vụ/combo → tích chọn nhiều thợ (có nút *Chọn tất cả*) → nhập `%` + ngày hiệu lực → lưu 1 lần cho tất cả thợ đã chọn.
- **Chế độ 2 (Theo 1 Thợ → nhiều Dịch vụ/Công đoạn)**: Chọn 1 thợ → nhập `%` cho nhiều dịch vụ/công đoạn cùng lúc → lưu hàng loạt trong 1 transaction.
- **Bảng tham số cộng thêm**: Cho phép Admin thêm/sửa/xóa các mốc **Bậc số ca tháng**, **Thưởng Danh hiệu**, **Thưởng Trình độ** kèm thanh preview *"Tỷ lệ tối đa có thể đạt: XX% / 100%"*.

---

### 2. Cơ chế 1 Combo = 1 Thợ duy nhất & Tách riêng Tạo mới / Sửa Dịch vụ & Combo

- **Vấn đề hiện tại**:
  - `admin/services.html` đang gộp cứng tiêu đề modal *"Thêm / Sửa Dịch vụ"*.
  - Chỉ có 1 checkbox `Gói Combo` nhỏ ở đáy form, không có chỗ chọn các dịch vụ lẻ gộp thành combo, không tự cộng thời lượng / giá gốc / tiền tiết kiệm.
- **Thiết kế lại**:
  1. **Tách 2 nút tạo rõ ràng**:
     - **`+ Thêm dịch vụ lẻ`** (`GET /admin/services/new`) → form *Thêm dịch vụ mới* (`isCombo = false`).
     - **`+ Tạo gói Combo`** (`GET /admin/services/combos/new`) → form *Tạo gói Combo mới* (`isCombo = true`, chọn chi nhánh → tích chọn tối thiểu 2 dịch vụ lẻ → tự cộng Tổng thời lượng, Tổng giá gốc → nhập Giá Combo để tự tính Tiết kiệm).
  2. **Tách chế độ Sửa**:
     - Tiêu đề rõ *Chỉnh sửa dịch vụ* hoặc *Chỉnh sửa gói Combo*, nút lưu đổi nhãn thành *Cập nhật*.
  3. **Luồng Đặt lịch Combo**:
     - 1 Combo chỉ chọn **1 thợ duy nhất** đủ kỹ năng làm toàn bộ dịch vụ trong combo và rảnh xuyên suốt tổng thời lượng.
     - Khi đổi thợ (Proposal), đổi nguyên gói Combo sang 1 thợ thay thế duy nhất sau khi khách xác nhận.

---

### 3. Đánh giá sao số lẻ (0.5 sao) & Làm tròn điểm trung bình

- **Vấn đề hiện tại**: `Review.rating` đang là `Short` (chỉ nhận số nguyên `1..5`), khách không thể đánh giá `4.5 sao` / `3.5 sao`.
- **Cách sửa chuẩn**:
  - Migration SQL đổi `barbershop.review.rating` từ `SMALLINT` → `NUMERIC(2,1)` với `CHECK (rating >= 1.0 AND rating <= 5.0 AND (rating * 2) = FLOOR(rating * 2))`.
  - Đổi `Review.rating` và DTO sang `BigDecimal`.
  - UI chấm sao cho phép chọn tự do theo bước `0.5` (`1.0, 1.5, 2.0, ..., 4.5, 5.0`), **không tự làm tròn số khách nhập**.
  - Điểm trung bình (`AVG`) hiển thị trên toàn hệ thống làm tròn **1 chữ số thập phân** (`RoundingMode.HALF_UP`, VD: `4,5`, `4,7`).

---

## PHẦN B — KIỂM TOÁN CRUD THIẾU, LỖI UI ĐÈ & TỪ NGỮ AI HÓA

### 1. Bảng kiểm toán chức năng GET được nhưng thiếu Create / Edit / UI
| # | Trang / Module | Đang có | Đang thiếu | Phụ trách |
|---|---|---|---|---|
| 1 | `admin/services.html` | GET danh sách dịch vụ lẻ & tab Gói Combo | Nút & form **Tạo gói Combo** riêng (chọn dịch vụ con gộp lại); tách riêng tiêu đề/form Tạo mới vs Sửa | **TV2** |
| 2 | `admin/catalog-settings.html` | GET + POST tạo mới + Ngừng hoạt động cho Level, Specialty, ServiceLevelPrice | Chức năng **Sửa (Edit)** cho Cấp bậc, Chuyên môn, Giá theo cấp bậc | **TV2** |
| 3 | `admin/customers.html` | GET danh sách khách, gán hạng, khóa/mở khóa, CRUD hạng | Nút & modal **Thêm khách hàng mới** (`POST /admin/customers`) cho khách tại quầy | **TV1** |
| 4 | `admin/payroll.html` | GET bảng kê, POST lưu 1 thợ + 1 công đoạn | Cấu hình hàng loạt nhiều thợ/nhiều công đoạn, Sửa/Xóa tỷ lệ, UI cấu hình bậc ca + danh hiệu + trình độ | **TV3** |
| 5 | `admin/schedules.html` | Backend `ScheduleController` đã có `POST/PUT /admin/branches` | Hoàn thiện UI tạo/sửa **Chi nhánh** trực quan trên tab *Giờ mở cửa & Chi nhánh* | **TV3** |
| 6 | `/reviews` & `admin/reviews.html` | Chỉ chấm sao nguyên `1–5` | Hỗ trợ chấm sao số lẻ `0.5` (`1.0 → 5.0`) + làm tròn `AVG` 1 chữ số thập phân | **TV5** |

### 2. Danh sách lỗi UI/UX, đè chữ, vuông góc & từ ngữ AI hóa
1. **`admin/payments.html` (L64–L75)**: Ẩn/xóa dải chip *"Còn phải thu"* (`div.invoice-queue`) bên dưới dropdown vì đã có dropdown chọn lịch hẹn rồi.
2. **`admin/reports.html` (L267–L305)**: Sửa tràn ngang cắt mất cột *Doanh thu* trong bảng *Hiệu suất thợ cắt tóc* (thu gọn padding, cho badge danh hiệu wrap gọn, hiển thị đủ cột trên laptop 1280px–1366px).
3. **Lỗi `rounded-DEFAULT` (gây góc vuông cứng 0px trên 22 file active)**:
   - TV1: `auth/login.html`, `auth/register.html`, `auth/forgot-password.html`, `auth/reset-password.html`, `customer/dashboard.html`, `customer/profile.html`, `customer/portal-fragments.html`, `admin/customers.html`.
   - TV2: `admin/services.html`, `admin/barbers.html`, `admin/barber-certifications.html`, `admin/catalog-settings.html`, `admin/service-categories.html`.
   - TV3: `barber/calendar.html`, `barber/schedule.html`.
   - TV5: `admin/fragments.html`, `admin/reviews.html`, `admin/articles.html`, `admin/badges.html`, `admin/dashboard.html`, `admin/reports.html`, `admin/notifications.html`.
4. **Từ ngữ "AI hóa" / lộ mã kỹ thuật cần viết lại tự nhiên**:
   - `admin/reviews.html`: *"duyệt công bố tác phẩm"* → *"duyệt hiển thị tác phẩm"*; *"2 nháp · 6 công bố"* → *"2 chờ duyệt · 6 đang hiển thị"*; *"Đã công bố / Nháp"* → *"Đang hiển thị / Chờ duyệt"*.
   - `barber/profile.html` & `customer/barber-profile.html`: *"lưu ở trạng thái nháp / chưa có tác phẩm portfolio được công bố"* → *"chờ quản lý duyệt hiển thị / chưa có ảnh tác phẩm nào"*.
   - `admin/articles.html`: *"Bản nháp (DRAFT)"* → *"Bản nháp"*; *"Về nháp"* → *"Chuyển về nháp"*.
   - `admin/services.html`: *"Thêm / Sửa Dịch vụ"* → tách rõ *"Thêm dịch vụ mới"*, *"Tạo gói Combo mới"*, *"Chỉnh sửa dịch vụ"*.
   - `admin/payroll.html`: *"Đã phát cho công tháng này"* → *"Đã chi tháng này"*; đơn giản hóa câu mô tả đối soát cho tự nhiên, dễ hiểu.

---

## PHẦN C — PHÂN CÔNG CHI TIẾT 5 THÀNH VIÊN (TRÁNH CONFLICT)

> **Quy tắc nhánh Git**: Tách nhánh từ `demo` (`fix/tv1-ui-customer`, `fix/tv2-combo-catalog`, `fix/tv3-payroll-schedule`, `fix/tv4-combo-booking`, `fix/tv5-review-payment-ui`). Mỗi thành viên chỉ sửa đúng tập file sở hữu bên dưới.

### TV1 — Auth, Customer & Dọn UI nhóm Auth/Customer
- **File sở hữu**: `AdminCustomerController`, `AdminCustomerService*`, `CustomerProfileController`, `auth/*.html`, `customer/dashboard.html`, `customer/profile.html`, `customer/portal-fragments.html`, `admin/customers.html`.
- **Checklist**:
  - [ ] Thêm nút & modal **Thêm khách hàng mới** (`POST /admin/customers`) trên `admin/customers.html` (validate SĐT 10 số, không trùng).
  - [ ] Thay toàn bộ `rounded-DEFAULT` → `rounded-xl` / `rounded-2xl` trên 8 file HTML thuộc phạm vi TV1.
  - [ ] Rà soát chính tả, câu chữ tự nhiên, kiểm tra không đè chữ/tràn khung trên cả desktop & mobile.
- **Nghiệm thu**: Admin tạo được khách mới tại quầy, khách đăng nhập bình thường; 8 trang không còn lỗi bo góc hay đè chữ.

### TV2 — Dịch vụ, Gói Combo (Tách Tạo/Sửa) & Cài đặt Danh mục
- **File sở hữu**: `AdminServiceController`, `ServiceManagementService*`, `AdminCatalogSettingsController`, `AdminBarberController`, `AdminServiceCategoryController`, `ServiceForm`, `ComboForm`, `admin/services.html`, `admin/barbers.html`, `admin/barber-certifications.html`, `admin/catalog-settings.html`, `admin/service-categories.html`.
- **Checklist**:
  - [ ] Tách hẳn nút & form **Thêm dịch vụ lẻ**, **Tạo gói Combo mới**, và **Chỉnh sửa** trên `admin/services.html` (xóa tiêu đề gộp *"Thêm / Sửa Dịch vụ"*).
  - [ ] Luồng Tạo/Sửa Gói Combo cho chọn từ 2 dịch vụ lẻ trở lên theo chi nhánh, tự tính tổng thời lượng, tổng giá gốc và mức tiết kiệm.
  - [ ] Bổ sung nút & POST **Sửa (Edit)** cho `BarberLevel` (kèm trường `commissionBonusPercent` 0–100%), `Specialty`, `ServiceLevelPrice` trong `AdminCatalogSettingsController` & `admin/catalog-settings.html`.
  - [ ] Sửa toàn bộ `rounded-DEFAULT`, rà lỗi đè chữ/nút trên 5 trang Admin Catalog.
- **Nghiệm thu**: Tạo được dịch vụ lẻ & gói Combo riêng biệt, sửa được Level/Specialty/Price, Combo hiển thị chuẩn trên trang khách.

### TV3 — Luồng Lương/Hoa hồng mới, Cấu hình hàng loạt & Schedule/Barber Portal
- **File sở hữu**: `PayrollController`, `PayrollService*`, `BarberPayRate*`, `CommissionPolicy*`, `ScheduleController`, `BarberPortalController`, `admin/payroll.html`, `fragments/payroll.html`, `barber/*.html`, `admin/schedules.html`, `schedule/workspace.html`.
- **Checklist**:
  - [ ] Cài đặt công thức hoa hồng mới: `% cơ bản + % bậc số ca/giờ tháng (<10 ca vs >=10 ca) + % Danh hiệu + % Trình độ`.
  - [ ] Gộp Combo tính **1 khoản hoa hồng duy nhất** cho 1 thợ đảm nhiệm trọn gói.
  - [ ] Nâng cấp UI `admin/payroll.html`: cho chọn **nhiều thợ cùng lúc** cho 1 dịch vụ/combo, chọn **nhiều công đoạn/% cho 1 thợ cùng lúc**, thêm bảng cấu hình bậc ca + thưởng danh hiệu + thưởng trình độ (CRUD đầy đủ).
  - [ ] **Validate cứng ≤ 100%** ở cả Frontend & Backend cho mọi tham số và tổng tỷ lệ tối đa có thể đạt.
  - [ ] Kiểm tra & hoàn thiện UI tạo/sửa Chi nhánh trên `admin/schedules.html`; sửa từ ngữ AI hóa trên `admin/payroll.html` và `barber/profile.html`.
- **Nghiệm thu**: Cấu hình hàng loạt nhiều thợ thành công; cố nhập tổng % > 100% bị chặn báo lỗi rõ; bảng kê hiển thị rõ breakdown từng thành phần %.

### TV4 — Core Booking: 1 Combo = 1 Thợ duy nhất & Đồng bộ Đổi thợ
- **File sở hữu**: `BookingController`, `BookingService*`, `CustomerAppointmentController`, `AdminAppointmentController`, `customer/booking*.html`, `customer/my-appointments.html`, `customer/appointment-detail.html`, `admin/appointments.html`.
- **Checklist**:
  - [ ] Cập nhật luồng đặt lịch Combo: 1 Combo chỉ chọn **1 thợ duy nhất** (hoặc *Bất kỳ thợ nào* → ưu tiên thợ ít giờ tháng nhất) đủ kỹ năng cho toàn bộ công đoạn và rảnh xuyên suốt tổng thời lượng combo; gỡ UI chia nhiều thợ trong 1 combo.
  - [ ] Cập nhật luồng Đề xuất đổi thợ (`Proposal`) cho Combo: đổi nguyên gói Combo sang 1 thợ thay thế duy nhất khi khách đồng ý.
  - [ ] Rà soát chính tả, câu chữ tự nhiên, không đè chữ/nút trên các trang Booking & Appointments.
- **Nghiệm thu**: Đặt Combo gán chung 1 `barber_id` cho mọi công đoạn; đổi thợ chuyển đồng bộ toàn bộ combo; `BookingIntegrationTest` và `AllRoutesRenderAuditTest` pass 100%.

### TV5 — Payment (Ẩn chip thừa), Đánh giá 0.5 sao, Báo cáo & Dọn UI toàn khu Admin
- **File sở hữu**: `Review.java`, `ReviewRepository`, `ReviewService*`, `CustomerReviewController`, `AdminReviewController`, `AdminPaymentController`, `AdminBadgeController`, `ReportServiceImpl`, `db/manual/013_decimal_review_rating.sql`, `admin/fragments.html`, `admin/payments.html`, `admin/reviews.html`, `admin/reports.html`, `admin/articles.html`, `admin/badges.html`, `admin/notifications.html`, `admin/dashboard.html`, `customer/barber-profile.html`, `customer/articles*.html`.
- **Checklist**:
  - [ ] Ẩn/xóa dải chip *"Còn phải thu"* dưới dropdown trên `admin/payments.html`.
  - [ ] Đổi `Review.rating` sang `BigDecimal(2,1)` + script SQL `013_decimal_review_rating.sql`, cho phép khách chọn bước `0.5` sao (`1.0 → 5.0`) không tự làm tròn; tính `AVG` làm tròn 1 chữ số thập phân.
  - [ ] Sửa bảng *Hiệu suất thợ cắt tóc* trên `admin/reports.html` hiển thị đủ cột không bị cắt ngang.
  - [ ] Bổ sung trường `% thưởng hoa hồng` (0–100%) trên `BadgeRule` (`admin/badges.html`) để TV3 đọc sang công thức lương.
  - [ ] Sửa `rounded-DEFAULT` trên `admin/fragments.html` (merge đầu tiên!) và toàn bộ 7 file Admin + sửa từ ngữ AI hóa ở `admin/reviews.html`, `admin/articles.html`, `customer/barber-profile.html`.
- **Nghiệm thu**: Khách chấm được `4.5 sao`, DB lưu `4.5`, AVG làm tròn 1 chữ số thập phân; `/admin/payments` gọn gàng không còn chip thừa; `/admin/reports` không bị cắt cột.

---

## PHẦN D — THỨ TỰ MERGE KHUYẾN NGHỊ
1. **TV5** sửa `admin/fragments.html` + thêm trường `% thưởng` trên `BadgeRule` + ẩn chip `admin/payments.html` → merge trước.
2. **TV2** tách modal Tạo/Sửa Dịch vụ & hoàn thiện Tạo Gói Combo + thêm `% thưởng` trên `BarberLevel` → merge tiếp.
3. **TV1**, **TV4**, **TV5** (phần review 0.5 sao & reports) làm song song → merge độc lập không conflict.
4. **TV3** ghép công thức lương mới (đọc danh hiệu từ TV5, trình độ từ TV2, 1 Combo = 1 Thợ từ TV4) + validate ≤ 100% → chạy toàn bộ `.\mvnw.cmd test` nghiệm thu cuối.
