# Triển khai lịch làm việc và BarberLeave

## Phạm vi đã triển khai

- Admin tạo/sửa thông tin chi nhánh, cấu hình các khoảng `OPEN`/`CLOSED`, thay mẫu ca tuần theo ngày hiệu lực, xem lịch sử mẫu và quản lý `PERSONAL`.
- Nhiều khoảng cùng loại không chồng nhau. `BREAK` nằm trong `WORKING`; ca nằm trong giờ mở cửa. Khi thay mẫu, mẫu cũ được đóng ngày hiệu lực hoặc chuyển `INACTIVE`; các dòng đã sinh trong tương lai chuyển `CANCELLED`, không xóa lịch sử.
- Barber chỉ xem lịch của mình và gửi `BarberLeave`. Admin duyệt/từ chối/thu hồi. Đơn có thể qua nhiều ngày; chặn đơn đã kết thúc và đơn chồng `PENDING`/`APPROVED`.
- Tính giờ trống theo timezone chi nhánh, bước bắt đầu 30 phút, đủ duration thực tế, tối đa 14 ngày, không thêm buffer hoặc hạn báo trước.
- Các thay đổi ảnh hưởng booking trả HTTP 409 kèm `affectedDetailIds`. UI hiển thị lịch hẹn cần điều phối; không tự đổi thợ/hủy lịch.
- Service để TV4 khóa/nhả khoảng `BOOKING`, và TV5 xử lý giữ chỗ chờ thanh toán trong 15 phút. Có tác vụ dọn giữ chỗ hết hạn mỗi phút; truy vấn khả dụng cũng xử lý hết hạn ngay.

## Cấu trúc MVC truyền thống

| Package | Trách nhiệm |
| --- | --- |
| `controller` | `ScheduleController`, `SchedulePageController`; gọi interface service |
| `service` | Interface `ScheduleService`, `CloudinaryImageService` |
| `service.impl` | Các implementation tương ứng; toàn bộ nghiệp vụ lịch nằm trong `ScheduleServiceImpl` |
| `repository` | `ScheduleRepository` làm việc với JPA và chuyển đổi DTO được service cung cấp |
| `dto` | Request/response, `ScheduleAvailabilityDto` và các DTO entity |
| `entity` | Các entity JPA |
| `config` | Cấu hình Clock, MVC và tác vụ dọn giữ chỗ |
| `exception` | `ScheduleException`, `ScheduleExceptionHandler` |
| `utils` | `TimeRange` và các phép tính khoảng thời gian |

Không có package Java `schedule`. `ScheduleServiceImpl` gom giờ mở cửa, phân ca, lịch cá nhân, nghỉ phép, truy vấn, khả dụng, khóa booking và giữ chỗ. Phần xác thực do thành viên phụ trách authentication triển khai; không có service Identity/Query hoặc bộ API đăng nhập riêng của lịch.

Các phương thức ghi và đọc có sinh lịch/dọn giữ chỗ có `@Transactional` cho phép ghi; truy vấn thuần dùng transaction chỉ đọc. Hàm nội bộ dùng transaction của phương thức gọi. Tác vụ định kỳ gọi `ScheduleService.expireBookingHolds` qua Spring proxy theo từng chi nhánh, giữ nguyên phạm vi rollback và thứ tự khóa branch trước barber.

Các URL nghiệp vụ lịch, JSON và template được giữ lại; thư mục template `schedule` là nhóm view Thymeleaf, không phải package Java.

## DTO và tầng xử lý

```text
Controller → Request DTO → Service → convertToEntity → ScheduleRepository → database
database → ScheduleRepository → convertToDto → Service → Response DTO → Controller
```

Các request nằm trong `dto/request/ScheduleRequests.java`, các DTO trả về cho trang nằm trong `dto/response/ScheduleViews.java`. Dùng lại `BranchDto`, `BranchScheduleDto`, `BarberScheduleDto`, `ScheduleTemplateDto`, `BarberLeaveDto` và các DTO lịch hẹn/thanh toán hiện có. Bổ sung `BookingHoldDto` cho bảng giữ chỗ.

Tên phương thức giữ theo convention hiện có: `convertToDto()` và `convertToEntity()`. Service cung cấp rõ hàm chuyển đổi cho `ScheduleRepository.getDto/queryDto/saveDto`; DTO được thay đổi rồi chuyển lại Entity khi lưu. `saveDto` dùng persist cho bản ghi mới và merge cho bản ghi có ID, trả lại DTO có ID đã sinh. Controller không truy vấn repository hoặc xử lý Entity.

Các ID, ngày và duration vẫn được truyền riêng ở hợp đồng `ScheduleService.getAvailableSlots(branchId, barberId, date, durationMinutes)` đã thống nhất. Kết quả là DTO `ScheduleAvailabilityDto`, không phải Entity. Các thao tác đọc/tính toán không tạo Entity không cần gọi `convertToEntity()` một cách hình thức.

## Chuẩn bị database và chạy

1. Chạy `src/main/resources/db/manual/001_schedule_booking_hold.sql` trên database PostgreSQL hiện có. Script bổ sung bảng `barbershop.booking_hold` và index, không thay các bộ type/status của bảng hiện hữu. Phiên triển khai này chưa chạy migration trên Supabase.
2. Giữ cấu hình `.env` hiện có. `ddl-auto=none` và Flyway đang tắt, nên ứng dụng không tự chạy script trên.
3. Dùng Java 21, reload Maven rồi chạy ứng dụng như bình thường.

| Trang | URL |
| --- | --- |
| Admin quản lý lịch | `/admin/schedules` |
| Barber xem lịch và gửi đơn | `/barber/schedule` hoặc `/barber/calendar` |
| Khách chọn dịch vụ/thợ/ngày và giờ khả dụng | `/customer/booking-step3-time` |

Các URL `.html` tương ứng cũng được ánh xạ. Controller render `templates/schedule/workspace.html` theo role, dùng `static/js/schedule.js` và `static/css/schedule.css`, không nạp `demo-mock.js` hoặc `mock-db.js`. Các template prototype cũ vẫn còn để tham khảo các phân hệ khác.

Để khách có lựa chọn, database cần có branch/barber/account ACTIVE, service/stage ACTIVE qua service, bản ghi `barber_service`, giờ mở cửa và mẫu `WORKING`. Không có ca làm thì trả ngày nghỉ, không tự sinh giờ giả.

## Chờ tích hợp authentication của nhóm

Đã xóa `AuthController`, `AuthPageController`, `AuthAccess`, `AuthService`/implementation, dependency crypto phục vụ đăng nhập, API `/api/schedule/auth`, form login/logout và chương trình `SchedulePreview` tạo tài khoản demo. Không có tài khoản demo hoặc endpoint đăng nhập riêng của TV3.

- `/api/schedule/catalog`, `/api/schedule/availability` và trang khách vẫn công khai.
- `ScheduleWebConfig` tạm trả HTTP 503 cho toàn bộ trang/API Admin–Barber cho đến khi ghép authentication. Đây là chặn tạm để tránh mở dữ liệu và thao tác quản trị cho người chưa xác thực; không phải cơ chế đăng nhập mới.
- Khi ghép auth, thay chặn tạm bằng phân quyền ADMIN/BARBER và CSRF chung. Controller đang chờ request attribute `authenticatedAccountId` kiểu `Long`, do backend xác thực cung cấp. Có thể đổi adapter này theo hợp đồng cuối cùng của nhóm; tuyệt đối không lấy ID người thao tác từ request body/query do client truyền.
- Trang barber lấy ID hiện tại từ model backend. FE không gọi `/api/schedule/auth` nữa; token/header CSRF được lấy từ `_csrf` do phần security chung cung cấp khi tích hợp.
- Trong thời gian chờ, test nghiệp vụ qua `ScheduleService` và bộ integration test H2. Mở trang khách bằng ứng dụng chính; link demo cổng 18080 và các tài khoản demo cũ không còn được cung cấp. Nếu ứng dụng cũ đang chạy, cần dừng và chạy lại để Swagger không còn endpoint auth cũ.

## Tích hợp TV4 và TV5

### Tạo/đổi/hủy lịch — TV4

- TV4 chịu trách nhiệm tạo đầy đủ appointment, dòng dịch vụ, các buổi và phân công; xác thực khách hàng, năng lực thợ, thứ tự stage, gap và giá. TV3 tính khả dụng dựa trên thợ/duration đã được xác định. Endpoint công khai dùng adapter catalog để tra duration và `barber_service` từ database, không nhận duration tùy ý từ trình duyệt.
- Trong **cùng transaction**, khóa branch trước, sau đó các barber theo ID tăng dần; lưu phân công qua DTO rồi gọi `scheduleService.reserveBooking(detailDto.getId())`. Kết quả là `BarberScheduleDto`. Hàm kiểm tra lại khả dụng và tạo/cập nhật `BOOKING`; booking và dòng khóa phải cùng commit hoặc cùng rollback.
- Khi đổi thợ, khóa cả thợ cũ và mới theo thứ tự trên. Gọi reserve sau khi đã lưu DTO phân công mới; hàm bỏ qua chính detail đang sửa khi kiểm tra trùng. Không sửa lịch đã hoàn tất.
- Khi hủy/từ chối, lưu trạng thái phân công trước rồi gọi `scheduleService.releaseBooking(detailId)` trong cùng transaction.
- Khi đặt nhiều buổi, gọi kiểm tra/khóa cho từng detail trong một transaction. Giới hạn 14 ngày áp dụng cho giờ bắt đầu từng buổi.

Trang chọn giờ lưu `{branchId, barberId, stageId, start, end}` vào `sessionStorage.scheduleSelection` và phát event `schedule:selected`. Đây chỉ là lựa chọn để TV4 nhận; chưa tạo appointment, chưa giữ chỗ và không có thông báo đặt lịch thành công giả. Khi người dùng tìm lại giờ, lựa chọn cũ được xóa.

### Giữ chỗ chờ thanh toán — TV4/TV5

- Chỉ với booking cần thu tiền trước, TV4 gọi `scheduleService.createBookingHold(appointmentId, requiredAmount)` cùng transaction tạo booking và khóa lịch. Trả về `BookingHoldDto`; thời hạn 15 phút tính từ lúc tạo giữ chỗ thành công. Gọi lại không gia hạn.
- `requiredAmount` là số tiền cần thanh toán để giữ lịch (ví dụ số cọc do nghiệp vụ TV4/TV5 quyết định), không tự mặc định mọi booking đều phải cọc.
- TV5 khóa cùng branch **trước khi ghi payment**, lưu payment `COLLECTION/SUCCEEDED` với `paidAt` hợp lệ và gọi `scheduleService.paymentRecorded(appointmentId)` cùng transaction. Tổng khoản thu thành công trước hạn phải đạt `requiredAmount` mới chuyển giữ chỗ sang `PAID`.
- Hết hạn chưa đủ tiền thì chuyển hold `EXPIRED`, hủy các phần PENDING/CONFIRMED và nhả `BOOKING`. Booking đã thu đủ trước hạn vẫn được giữ dù tác vụ dọn chạy sau đó. Không tự khôi phục booking hết hạn khi có thanh toán đến muộn; TV5 phải đối soát/hoàn tiền theo nghiệp vụ thanh toán.
- Không áp 15 phút cho đơn nghỉ `PENDING` hoặc booking không có hold thanh toán. TV4 không được cho bắt đầu phục vụ khi nghĩa vụ thanh toán của hold chưa được giải quyết.

Luồng tạo appointment hoàn chỉnh, điều phối đổi lịch/thợ và cổng thanh toán vẫn thuộc TV4/TV5 và chưa có trong repository lúc bắt đầu. Phần triển khai này cung cấp service tích hợp và hiển thị xung đột, không thay thế các luồng đó.

## Kiểm thử và giới hạn xác minh

Sau khi gỡ authentication riêng: 22 test chạy đạt trên H2, gồm kiểm tra các endpoint auth cũ không còn tồn tại, trang khách render được, route quản lý chờ tích hợp và các quy tắc nghiệp vụ lịch.



- Test dùng H2 riêng trong profile `test`, không dùng Supabase. Có kiểm thử khoảng thời gian, đủ duration, giới hạn 14 ngày, nghỉ phép, bảo vệ booking, giữ lịch sử khi thay mẫu, hết hạn giữ chỗ, thanh toán đúng hạn, chặn route quản lý khi chưa tích hợp auth và hai yêu cầu đặt trùng chạy đồng thời.
- Có kiểm thử hợp đồng đảm bảo public service không nhận/trả Entity; kiểm tra trang công khai qua MockMvc và cú pháp JavaScript bằng `node --check`.
- Maven Surefire nạp Mockito bằng `-javaagent` ngay khi khởi động để tránh cơ chế attach bị chặn trên Windows.
- Trong môi trường thực thi hiện tại, cache chưa có H2 2.5.252 do Boot 4.2 quản lý, đồng thời không được ghi cache Maven ngoài workspace. Lệnh xác minh dùng các bản đã có sẵn, không thay version quản lý trong POM:

```powershell
mvn -o -Dh2.version=2.4.240 clean test
node --check src/main/resources/static/js/schedule.js
```

Chạy `mvn test` bình thường khi máy có thể tải đủ dependency. Cần chạy lại trên PostgreSQL thực để xác minh constraint hiện có và hành vi khóa của PostgreSQL; test H2 không thay thế bước này.

