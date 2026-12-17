# Design Spec: Thưởng Đánh Giá Tháng & Liên Kết Chi Tiết Đơn (TV5)

**Ngày:** 17/12/2026  
**Nhánh:** `feat/tv5-monthly-review-bonus` (từ `dev` @ `a1d899f`)

## 1. Mục tiêu & Phạm vi
1. **Cài đặt `MonthlyReviewBonusService`** cho luồng chốt lương TV3 (`PayrollReviews` / `PayrollPeriodServiceImpl.close()`), sử dụng quy tắc đếm số đơn đạt từ `4.5★` trở lên trong kỳ lương `[from, to)` theo chi nhánh của đơn.
2. **UI/UX Cấu hình & Xem trước (`admin/badges.html` Tab 3 + điều hướng từ `admin/reviews.html`, `admin/payroll.html`):** Cho phép Admin cấu hình các bậc thưởng đánh giá tháng theo chi nhánh (`Số đơn >= 4.5★ tối thiểu`, `% thưởng thêm`) và xem trước bảng dự kiến thưởng theo từng thợ trong kỳ lương.
3. **Khóa trần `<= 100%` đồng bộ trên 4 điểm nhập liệu:** Bổ sung kiểm tra `maxReview` vào `BadgeRuleServiceImpl` và `CatalogSettingsServiceImpl` (bao gồm kích hoạt lại cấp bậc), đồng thời chặn cấu hình review bonus vượt ngưỡng khả dụng của các khoản `OPEN` hiện hữu trong kỳ.
4. **UI/UX Thanh toán (`admin/payments.html`):** Gắn link xem chi tiết đơn (`/admin/appointments/{id}`) ở thẻ hóa đơn đang mở và ở từng dòng bảng lịch sử giao dịch, giữ nguyên thao tác bấm mã đơn để chọn hóa đơn.

## 2. Hợp đồng Nghiệp vụ & Dữ liệu
- **Đơn vị & Thời điểm đếm:** Nhóm `Review` (`status = 'PUBLISHED'`, `AppointmentDetail.status = 'COMPLETED'`) theo `(barber_id, appointment_id)` thuộc đúng `appointment.branch.id = branchId` có `review.created_at ∈ [from, to)`.
- **Điều kiện đạt chuẩn `>= 4.5★`:** Dùng số học chính xác `BigDecimal`: `sum(rating) * 2 >= count(rating) * 9` (tương đương TB các công đoạn của thợ trong đơn `>= 4.50★`, đơn lẻ là `rating >= 4.5`). Mỗi đơn chỉ tính tối đa 1 lần cho một thợ.
- **Lưu trữ:** Cột `branch.payroll_review_tiers JSONB` (`019_review_bonus.sql`), mặc định `NULL` (= không thưởng / `0%`, giữ an toàn cho dữ liệu & test hiện có).
- **Cấu hình bật tích hợp:** `payroll.review-enabled=true` ở `application.properties` & `application-local-postgres.properties`; giữ `false` ở `application-test.properties` cho test cũ, test mới bật `true` tường minh.
- **Thứ tự khóa chống deadlock:** Lưu theo chi nhánh khóa `Branch` (`findByIdForUpdate`) trước; lưu toàn hệ thống (`BadgeRule`, `BarberLevel`) khóa toàn bộ `branch` theo `branch_id ASC` trước. Trang `GET` xem trước chỉ đọc (`readOnly`), không gọi `PayrollPeriodService.cycle()/resolve()`.
