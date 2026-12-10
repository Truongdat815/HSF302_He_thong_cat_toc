# Plan TV3: F19, F32 và Barber Portal

> Mốc triển khai trước đây. Trạng thái hiện hành ngày 10/12/2026 nằm ở [tv3-completion-plan.md](tv3-completion-plan.md): đã nối auth nhóm và bổ sung F22; F19 đầu-cuối còn chờ mức cọc/phương thức thu.

## Quy tắc đã chốt

- F19 thay bước Barber xác nhận tay bằng xác nhận tự động khi thu đủ khoản cọc yêu cầu, đúng hạn. Không có API/nút Barber nhận hoặc từ chối booking trong phạm vi này.
- Không tự chọn tỷ lệ/số tiền cọc. TV4/TV5 cung cấp `requiredAmount`; giữ chỗ 15 phút theo quyết định trước.
- Không triển khai authentication hoặc cổng thanh toán của thành viên khác. Giữ chặn các trang/API riêng tư đến khi tích hợp TV1.
- MVC truyền thống; `ScheduleService` xử lý lịch/cọc, `BarberPortalService` gom hồ sơ, portfolio và truy vấn portal. Mỗi service có interface và implementation; dữ liệu qua DTO với `convertToDto`/`convertToEntity`.

## Các bước và tiêu chí hoàn thành

- [x] F19: `paymentRecorded` và tác vụ dọn hold cùng dùng cơ chế xác nhận. Chỉ tính COLLECTION/SUCCEEDED đúng thời gian; chưa đủ tiền giữ PENDING; quá hạn thả lịch. Thu đủ chuyển các trạng thái PENDING hợp lệ sang CONFIRMED, giữ BOOKING ACTIVE. Callback lặp không ghi lại hoặc lùi trạng thái; không hồi sinh lịch đã hủy/hết hạn. Kiểm tra khóa lịch của toàn bộ phân công trước khi xác nhận.
- [x] F32 backend: xem/sửa bio, Instagram; upload avatar và ảnh portfolio bằng Cloudinary; sửa tiêu đề/chú thích, sắp xếp và gỡ ảnh của chính mình. Không cho đổi account, branch, level hoặc status qua API hồ sơ. Ảnh mới giữ DRAFT theo entity hiện có; publish thuộc hợp đồng hiển thị với TV5.
- [x] Portal: dashboard theo ngày với số công việc và danh sách thực; trang chi tiết chỉ xem phân công thuộc Barber hiện tại; trang hồ sơ/portfolio có upload, sửa, sắp xếp, thông báo lỗi và trạng thái rỗng. Điều hướng qua lịch làm việc có sẵn, không còn dữ liệu mẫu trên ba trang được nối.
- [x] Chuẩn bị hợp đồng tích hợp TV1 (auth thực tế còn chờ): mở rộng chặn tạm cho route portal; mọi ID Barber lấy từ request attribute do backend xác thực cung cấp. Không tin ID người thao tác từ client. Không có login mới.
- [x] Bộ test đã đạt ở lần chạy 35 test: xác nhận cọc đủ/thiếu/trễ/lặp, không hồi sinh lịch, khóa thiếu, bảo toàn trạng thái đã tiến triển; quyền sở hữu hồ sơ/portfolio/chi tiết, thứ tự ảnh, lỗi upload, dữ liệu dashboard và render template. Dùng H2 và mock Cloudinary, không ghi dữ liệu Supabase hoặc upload thật.
- [x] Cập nhật tài liệu phân công và hướng dẫn tích hợp, báo rõ giới hạn chưa xác minh qua PostgreSQL/Cloudinary thật/browser.

## Giới hạn của đợt này

F22 (bắt đầu/hoàn thành phục vụ và roll-up trạng thái) vẫn là công việc tiếp theo. Không có thanh toán giả từ frontend. TV5 phải ghi nhận payment đã xác minh và gọi `ScheduleService.paymentRecorded` trong transaction chung với khóa branch; TV4 phải tạo và khóa toàn bộ phân công trước khi tạo hold. Việc công bố portfolio trên trang công khai thuộc TV5; gỡ ảnh khỏi portfolio không tự xóa asset Cloudinary vì entity hiện chưa lưu public_id.

## Kết quả xác minh ngày 09/12/2026

- Lần chạy trước đạt 35 test (H2, Cloudinary mock, MockMvc render ba trang).
- [ ] Chạy hoàn tất bộ 37 test: bổ sung kiểm thử callback/dọn hold đồng thời, số tiền cọc theo NUMERIC(14,2), retry giữ nguyên hold và render avatar/API theo context path. Lần chạy mới đã biên dịch thành công 96 file nguồn và 5 file test nhưng chưa hoàn tất. Bộ duyệt tự động tiếp tục chặn thu kết quả do HTTPS tới dc.services.visualstudio.com với payload chưa xác minh; cần người dùng cho phép rõ kết nối telemetry này trước khi chạy lại. Chưa xác nhận bộ 37 test đạt.
- `git diff --check` và `node --check` cho cả hai script schedule/barber-portal đều đạt.
- Chưa kiểm thử PostgreSQL, Cloudinary thật hoặc thao tác browser. Auth TV1, callback thanh toán TV5 và công bố portfolio vẫn là các điểm tích hợp cần hoàn tất với nhóm.
- Đã bổ sung đọc lại appointment dưới khóa branch trước khi tạo hold; kiểm tra tiền cọc không bị làm tròn hoặc vượt NUMERIC(14,2).
