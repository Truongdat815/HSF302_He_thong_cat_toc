# TV3 — Hoàn thiện và tích hợp với code nhóm (10/12/2026)

## Cấu trúc và phạm vi

Đã đọc `.codegraph/codegraph.db` (nodes, edges và danh mục class), sau đó kiểm tra trực tiếp source hiện tại vì graph không có commit metadata để bảo đảm độ mới. Dự án dùng MVC phân lớp: controller → service/interface → service.impl → repository; dữ liệu nghiệp vụ mới đi qua DTO và convertToDto/convertToEntity. Không tạo package theo feature, không thêm test case, không đổi phiên bản dependency. Bổ sung giờ mở cửa định kỳ dùng migration 003 ở mốc dưới.

## Công việc

- [x] F05: quản lý thông tin, giờ mở/đóng cửa và trạng thái ACTIVE/INACTIVE của chi nhánh. Ngừng hoạt động giữ lịch sử, chặn nếu còn phân công tương lai/chưa phục vụ xong và trả ID cần điều phối. Cho kích hoạt lại.
- [x] F10/F11: nối trang quản lý lịch với menu Admin chung; giữ phân ca, mẫu tuần, PERSONAL, đơn nghỉ và kiểm tra xung đột. Cảnh báo xung đột có link sang `/admin/appointments?keyword=...`; lịch thợ có link đến công việc.
- [x] F14: TV4 gọi ScheduleService khi tìm giờ và kiểm tra trước khi lưu. Không còn mặc định thợ rảnh khi thiếu WORKING. Bước 30 phút, đủ duration, không quá 14 ngày, thời gian theo branch và Clock chung. Tạo/đổi/hủy booking dùng khóa branch trước các khóa barber để đồng bộ với TV3. Tạo/đổi gọi reserveBooking, hủy gọi releaseBooking; không còn cơ chế tạo khóa giờ riêng ở TV4. SlotQuery cho phép tính lại khi đổi lịch, bỏ qua đúng phân công đang đổi trong một lần tính.
- [x] F22: bắt đầu/hoàn thành phân công của chính Barber; kiểm tra trạng thái lịch, khoản cọc nếu có hold, khóa BOOKING và các giai đoạn trước. Chỉ bắt đầu từ giờ đã hẹn, không phục vụ hai công việc đồng thời. Hoàn thành lưu ghi chú và cập nhật buổi → dịch vụ → appointment trong cùng transaction. Click lặp không hạ trạng thái. Giữ khoảng BOOKING theo kế hoạch để bảo toàn lịch sử và không tự mở slot khi kết thúc sớm.
- [x] F32: giữ luồng hồ sơ/avatar/portfolio hiện có; nối header, Đăng xuất POST `/logout` với CSRF chung, cùng script xử lý lỗi/feedback với trang công việc.
- [x] Thống nhất chọn giờ: `/booking/step3`; hai URL `/customer/booking-step3-time[.html]` chuyển hướng vào luồng này. Đổi dịch vụ/thợ/ngày xóa giờ cũ; POST bước chọn giờ kiểm tra lại khả dụng. Trạng thái thợ nghỉ/hết chỗ dùng fragment với dữ liệu thật, không còn tên/ngày/giá mẫu.
- [ ] Ngoài phạm vi theo yêu cầu mới nhất — F19/payment đầu-cuối: TV3 có hold 15 phút, tự xác nhận khi thu đủ, nhả khi hết hạn; TV5 gọi paymentRecorded khi ghi nhận thu tiền. TV4 hiện tạo CONFIRMED ngay và chưa tạo hold, nên booking mới vẫn chưa bắt buộc cọc. Theo chỉ đạo mới nhất, tạm thời không nối payment. Giữ hành vi xác nhận hiện có của TV4; không tự áp mức cọc hoặc hiển thị thanh toán thành công giả.

## API và giao diện đã nối

- `/admin/schedules`: menu desktop/mobile dùng `admin/fragments`; nội dung lịch dùng fragment từ `schedule/workspace`.
- `/api/schedule/admin/branches`: danh sách toàn bộ chi nhánh cho quản trị; PUT `/{id}/status` nhận `{status: "ACTIVE" | "INACTIVE"}`.
- `/barber/dashboard`, `/barber/schedule` (alias `/barber/calendar`), `/barber/profile`, `/barber/appointments/{detailId}` dùng auth TV1 và header thợ chung.
- POST `/api/barber/appointments/{id}/start`: không nhận barberId từ client.
- POST `/api/barber/appointments/{id}/complete`: body `{note: "..."}`, tối đa 4000 ký tự. Trạng thái cha chỉ COMPLETED khi các phần còn hiệu lực đều hoàn thành; đang làm hoặc mới hoàn thành một phần thì IN_PROGRESS. Phần đã CANCELLED/REJECTED không được hồi sinh.
- F22 không thu phần tiền còn lại và không xác nhận thanh toán thay TV5. Booking CONFIRMED không có hold vẫn được phục vụ theo hợp đồng hiện có; có hold thì phải PAID.

## Xác minh

Không tạo hoặc sửa file trong src/test. Đã kiểm tra cú pháp schedule.js, barber-portal.js và JavaScript inline của booking.html; 10 HTML thay đổi không có lỗi đóng/mở thẻ; diff whitespace hợp lệ. Java được biên dịch trực tiếp bằng JDK 21 với classpath cache có sẵn (244 file nguồn). Maven compile chưa thành công vì starter-security 4.2.0 chưa có trong cache và môi trường không cho ghi C:/Users/ADMIN/.m2. Không hạ phiên bản Spring Boot/security hoặc sửa POM để né lỗi. Cần chạy Maven bình thường khi dependency đã được tải đủ. Chưa chạy luồng trên PostgreSQL/Cloudinary thật hoặc browser vì chưa có ứng dụng đang phục vụ ở cổng 8080/18080.


Các stage nối tiếp trong cùng appointment có thể bắt đầu ở phút không chia hết cho 30 (ví dụ stage đầu dài 45 phút). reserveBooking chỉ cho ngoại lệ này khi ngay trước đó đã có BOOKING ACTIVE của cùng appointment và cùng Barber, kết thúc đúng lúc stage kế tiếp bắt đầu. Giờ do khách chọn và giờ đổi lịch vẫn kiểm tra lưới 30 phút; không làm tròn duration.


## Giờ mở cửa định kỳ — cập nhật tiếp ngày 10/12/2026

- Chạy `src/main/resources/db/manual/003_branch_opening_hour.sql` trên PostgreSQL trước khi sử dụng. Chưa chạy script trên Supabase trong phiên này; không thay bảng/type/status của branch_schedule hiện có.
- Mẫu `BranchOpeningHour` và DTO nằm trong entity/dto; toàn bộ nghiệp vụ vẫn ở ScheduleService. Không thêm service/package feature.
- Admin tick một hoặc nhiều thứ, giờ mở–đóng và ngày bắt đầu. Mỗi thứ được tick được thay bằng khung giờ mới từ ngày đó, lặp hằng tuần không có ngày kết thúc bắt buộc. Thứ không tick giữ nguyên. Nút Cả tuần/Thứ hai–Thứ sáu/Bỏ chọn hỗ trợ chọn nhanh.
- Cấu hình trước ngày hiệu lực được giữ; phiên bản tương lai của các thứ được chọn được đánh dấu CANCELLED khi bị thay thế. Cả nhóm thứ cùng commit hoặc cùng rollback.
- Không sinh hàng loạt branch_schedule. Khi tính giờ trống, kiểm tra ca hoặc thay giờ mở cửa, service mở rộng mẫu đúng khoảng cần truy vấn. Mẫu định kỳ ưu tiên hơn OPEN theo ngày cũ trên ngày có mẫu; CLOSED ngoại lệ vẫn khóa giờ.
- Trước khi lưu, kiểm tra booking và ca theo các mốc thay đổi của mẫu, lịch cụ thể và mẫu ca. Không tự hủy/đổi thợ; trả xung đột để điều phối trước.
- Đã biên dịch 246 file Java bằng JDK 21 với thư viện cache; kiểm tra cú pháp JavaScript và diff whitespace. Không tạo/sửa test case. Chưa chạy thực tế với PostgreSQL/browser.
