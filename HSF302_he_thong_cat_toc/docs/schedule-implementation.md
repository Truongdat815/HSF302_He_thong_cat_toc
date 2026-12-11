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
| `service` | Interface `ScheduleService`, `BarberPortalService`, `CloudinaryImageService` |
| `service.impl` | Các implementation tương ứng; nghiệp vụ lịch/cọc nằm trong `ScheduleServiceImpl`; hồ sơ, portfolio và portal trong `BarberPortalServiceImpl` |
| `repository` | Interface Spring Data JPA theo từng entity; truy vấn bằng derived methods hoặc `@Query`, khóa bằng `@Lock` |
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
Controller → Request DTO → Service → convertToEntity → Entity repository → database
database → Entity repository → Service / convertToDto → Response DTO → Controller
```

Các request nằm trong `dto/request/ScheduleRequests.java`, các DTO trả về cho trang nằm trong `dto/response/ScheduleViews.java`. Dùng lại `BranchDto`, `BranchScheduleDto`, `BarberScheduleDto`, `ScheduleTemplateDto`, `BarberLeaveDto` và các DTO lịch hẹn/thanh toán hiện có. Bổ sung `BookingHoldDto` cho bảng giữ chỗ.

Service gọi trực tiếp các repository interface theo entity, nhận Entity rồi gọi `convertToDto()` để xử lý nghiệp vụ; khi ghi gọi `convertToEntity()` và `JpaRepository.save()`, sau đó chuyển kết quả về DTO. JPQL nằm trong `@Query` của repository, không đặt trong service. `EntityManager` chỉ phục vụ chuyển đổi tham chiếu DTO, flush và refresh dữ liệu sau khi giữ khóa. Không có repository tổng hợp hoặc package `repository.impl`. Controller không truy vấn repository hoặc xử lý Entity.

Các ID, ngày và duration vẫn được truyền riêng ở hợp đồng `ScheduleService.getAvailableSlots(branchId, barberId, date, durationMinutes)` đã thống nhất. Kết quả là DTO `ScheduleAvailabilityDto`, không phải Entity. Các thao tác đọc/tính toán không tạo Entity không cần gọi `convertToEntity()` một cách hình thức.

## Chuẩn bị database và chạy

1. Chạy `src/main/resources/db/manual/001_schedule_booking_hold.sql` trên database PostgreSQL hiện có. Script bổ sung bảng `barbershop.booking_hold` và index, không thay các bộ type/status của bảng hiện hữu. Phiên triển khai này chưa chạy migration trên Supabase.
2. Giữ cấu hình `.env` hiện có. `ddl-auto=none` và Flyway đang tắt, nên ứng dụng không tự chạy script trên.
3. Dùng Java 21, reload Maven rồi chạy ứng dụng như bình thường.

| Trang | URL |
| --- | --- |
| Admin quản lý lịch | `/admin/schedules` |
| Barber xem lịch và gửi đơn | `/barber/schedule` hoặc `/barber/calendar` |
| Khách chọn dịch vụ/thợ/ngày và giờ khả dụng | `/booking/step3` (sau bước chọn dịch vụ/thợ) |

Trang Admin dùng `templates/admin/schedules.html`, menu chung và nội dung fragment từ `schedule/workspace.html`. Trang lịch thợ dùng workspace và header chung Barber Portal. Cả hai dùng `static/js/schedule.js` và `static/css/schedule.css`, không nạp mock. Khách chọn giờ trong template booking bước 3 của TV4; các URL cũ chuyển hướng về `/booking/step3`.

Để khách có lựa chọn, database cần có branch/barber/account ACTIVE, service/stage ACTIVE qua service, bản ghi `barber_service`, giờ mở cửa và mẫu `WORKING`. Không có ca làm thì trả ngày nghỉ, không tự sinh giờ giả.

## Authentication chung của TV1

Code nhóm hiện đã có `SecurityConfig`, `AuthenticatedAccountFilter` và `CurrentUserAdvice`. Route Admin/Barber dùng phân quyền ADMIN/BARBER và request attribute `authenticatedAccountId` do backend xác thực cung cấp. Không nhận ID người thao tác từ body/query. Các form Đăng xuất POST `/logout`, các API ghi dữ liệu dùng CSRF của Spring Security. TV3 không triển khai thêm authentication riêng; chặn tạm 503 trước đây đã được thay bằng auth chung của nhóm.

Trang khách chọn giờ dùng `/booking/step3`; hai URL `/customer/booking-step3-time` và `.html` chỉ là alias chuyển hướng. Các chức năng phân ca/nghỉ vẫn dùng ScheduleService. Chi tiết cập nhật mới nhất: [tv3-completion-plan.md](tv3-completion-plan.md).

## Tích hợp TV4 và TV5

### Tạo/đổi/hủy lịch — TV4

- TV4 chịu trách nhiệm tạo đầy đủ appointment, dòng dịch vụ, các buổi và phân công; xác thực khách hàng, năng lực thợ, thứ tự stage, gap và giá. TV3 tính khả dụng dựa trên thợ/duration đã được xác định. Endpoint công khai dùng adapter catalog để tra duration và `barber_service` từ database, không nhận duration tùy ý từ trình duyệt.
- Trong **cùng transaction**, khóa branch trước, sau đó các barber theo ID tăng dần; lưu phân công qua DTO rồi gọi `scheduleService.reserveBooking(detailDto.getId())`. Kết quả là `BarberScheduleDto`. Hàm kiểm tra lại khả dụng và tạo/cập nhật `BOOKING`; booking và dòng khóa phải cùng commit hoặc cùng rollback.
- Khi đổi thợ, khóa cả thợ cũ và mới theo thứ tự trên. Gọi reserve sau khi đã lưu DTO phân công mới; hàm bỏ qua chính detail đang sửa khi kiểm tra trùng. Không sửa lịch đã hoàn tất.
- Khi hủy/từ chối, lưu trạng thái phân công trước rồi gọi `scheduleService.releaseBooking(detailId)` trong cùng transaction.
- Khi đặt nhiều buổi, gọi kiểm tra/khóa cho từng detail trong một transaction. Giới hạn 14 ngày áp dụng cho giờ bắt đầu từng buổi.

Trang chọn giờ hiện nằm trong luồng TV4: GET `/booking/step3`, POST `/booking/step3` lưu ngày/giờ vào draft trong session sau khi kiểm tra lại khả dụng. Draft chưa khóa giờ; khóa BOOKING chỉ được lưu cùng transaction tạo lịch hẹn. Không còn luồng sessionStorage.scheduleSelection tách riêng.

### Giữ chỗ chờ thanh toán — TV4/TV5

- Chỉ với booking cần thu tiền trước, TV4 gọi `scheduleService.createBookingHold(appointmentId, requiredAmount)` cùng transaction tạo booking và khóa lịch. Trả về `BookingHoldDto`; thời hạn 15 phút tính từ lúc tạo giữ chỗ thành công. Gọi lại không gia hạn.
- `requiredAmount` là số tiền cần thanh toán để giữ lịch (ví dụ số cọc do nghiệp vụ TV4/TV5 quyết định), không tự mặc định mọi booking đều phải cọc.
- Số tiền cọc phải dương và biểu diễn chính xác bằng `NUMERIC(14,2)` (tối đa 12 chữ số phần nguyên, 2 chữ số thập phân có nghĩa). Service từ chối số tiền phải làm tròn hoặc vượt giới hạn; gọi lại giữ nguyên số tiền và hạn của hold cũ. Trạng thái appointment được đọc lại dưới khóa branch trước khi tạo hold mới.
- TV5 khóa cùng branch **trước khi ghi payment**, lưu payment `COLLECTION/SUCCEEDED` với `paidAt` hợp lệ và gọi `scheduleService.paymentRecorded(appointmentId)` cùng transaction. Tổng khoản thu thành công phải đạt `requiredAmount` mới chuyển giữ chỗ sang `PAID` và tự chuyển các phần `PENDING` hợp lệ sang `CONFIRMED` (F19). Chỉ tính COLLECTION/SUCCEEDED có amount dương và `createdAt(hold) <= paidAt < expiresAt(hold)`, đồng thời `paidAt <= now`. Không có bước Barber xác nhận tay.
- Hết hạn chưa đủ tiền thì chuyển hold `EXPIRED`, hủy các phần PENDING/CONFIRMED và nhả `BOOKING`. Booking đã thu đủ trước hạn vẫn được giữ dù tác vụ dọn chạy sau đó. Không tự khôi phục booking hết hạn khi có thanh toán đến muộn; TV5 phải đối soát/hoàn tiền theo nghiệp vụ thanh toán.
- Không áp 15 phút cho đơn nghỉ `PENDING` hoặc booking không có hold thanh toán. TV4 không được cho bắt đầu phục vụ khi nghĩa vụ thanh toán của hold chưa được giải quyết.

TV4 hiện đã có tạo/đổi/hủy appointment và đã nối kiểm tra giờ trống cùng reserveBooking/releaseBooking của TV3. Admin xem xung đột và chuyển sang trang điều phối của TV4. Phần tích hợp payment mới được tạm hoãn theo yêu cầu; không thay đổi hành vi xác nhận hiện có của TV4.

## Kiểm thử mốc trước và giới hạn xác minh

Các con số test dưới đây thuộc mốc 09/12/2026. Đợt 10/12/2026 không tạo/sửa test case; biên dịch Java và kiểm tra tĩnh JavaScript/HTML như ghi trong plan hoàn thiện.

Sau khi bổ sung F19/F32/Barber Portal, lần chạy hoàn tất gần nhất đạt 35 test trên H2: nghiệp vụ lịch/cọc, phân quyền sở hữu, upload với Cloudinary mock và render template qua MockMvc. Bộ hiện có 37 test, gồm kiểm thử callback/dọn hold đồng thời, độ chính xác số tiền cọc và đường dẫn context path. Lần chạy mới biên dịch thành công 96 file nguồn và 5 file test nhưng chưa hoàn tất, nên chưa xác nhận 37 test đạt. Bộ duyệt tự động tiếp tục chặn thu kết quả do HTTPS tới dc.services.visualstudio.com với payload chưa xác minh. Không chạy lại cho đến khi có ủy quyền cụ thể cho kết nối này hoặc xác minh được phương án an toàn hơn.



- Test dùng H2 riêng trong profile `test`, không dùng Supabase. Có kiểm thử khoảng thời gian, đủ duration, giới hạn 14 ngày, nghỉ phép, bảo vệ booking, giữ lịch sử khi thay mẫu, hết hạn giữ chỗ, thanh toán đúng hạn, chặn route quản lý khi chưa tích hợp auth và hai yêu cầu đặt trùng chạy đồng thời.
- Có kiểm thử hợp đồng đảm bảo public service không nhận/trả Entity; kiểm tra trang công khai qua MockMvc và cú pháp JavaScript bằng `node --check`.
- Maven Surefire nạp Mockito bằng `-javaagent` ngay khi khởi động để tránh cơ chế attach bị chặn trên Windows.
- Trong môi trường thực thi hiện tại, cache chưa có H2 2.5.252 do Boot 4.2 quản lý, đồng thời không được ghi cache Maven ngoài workspace. Lệnh xác minh dùng các bản đã có sẵn, không thay version quản lý trong POM:

```powershell
mvn -o -Dh2.version=2.4.240 clean test
node --check src/main/resources/static/js/schedule.js
node --check src/main/resources/static/js/barber-portal.js
```

Chạy `mvn test` bình thường khi máy có thể tải đủ dependency. Cần chạy lại trên PostgreSQL thực để xác minh constraint hiện có và hành vi khóa của PostgreSQL; test H2 không thay thế bước này.


## F19: xác nhận tự động sau cọc

- `paymentRecorded(appointmentId)` và `expireBookingHolds(branchId)` dùng cùng cơ chế xử lý. Trước khi xác nhận, kiểm tra cây dịch vụ/buổi/phân công không rỗng và mỗi phân công chờ/đã xác nhận có BOOKING ACTIVE khớp thợ và khoảng thời gian.
- Dưới khóa branch, mọi thay đổi trạng thái được lưu qua DTO trong cùng transaction. Chỉ cập nhật PENDING; không hạ IN_PROGRESS/COMPLETED. Hold PAID/EXPIRED không bị xử lý lại.
- Nếu appointment đã hủy/kết thúc, ghi nhận tiền đủ vào hold PAID nhưng không hồi sinh lịch. TV5 phải đối soát/hoàn tiền theo nghiệp vụ; PAID là trạng thái khoản cọc, không bảo đảm một appointment đã hủy sẽ trở thành CONFIRMED.
- Nếu thiếu khóa lịch hoặc cây phân công không hợp lệ, service báo lỗi và rollback. Caller TV4/TV5 phải xử lý lỗi đối soát; không báo booking thành công chỉ vì nhận được callback phía trình duyệt.
- Quy tắc này áp dụng booking có hold cọc được tạo bởi TV4. Không tự ấn định giá trị cọc hoặc thay đổi quy tắc booking không yêu cầu cọc.

## F32 và Barber Portal

Plan/checklist: [tv3-f19-f32-portal-plan.md](tv3-f19-f32-portal-plan.md).

| Trang | Nội dung |
| --- | --- |
| `/barber/dashboard?date=YYYY-MM-DD` | Phân công của chính Barber theo ngày của timezone chi nhánh; số lượng theo trạng thái, link chi tiết |
| `/barber/appointments/{detailId}` | Dịch vụ/buổi, khách liên hệ, giờ làm, ghi chú, trạng thái booking và cọc; chỉ công việc thuộc Barber |
| `/barber/profile` | Xem/sửa bio và Instagram, upload avatar, thêm/sửa/sắp xếp/gỡ ảnh portfolio |

API tương ứng nằm dưới `/api/barber`: GET/PUT `/profile`, POST multipart `/avatar`, GET/POST multipart `/portfolio`, PUT/DELETE `/portfolio/{id}`, PUT `/portfolio/order`, GET `/dashboard`, GET `/appointments/{id}`. Multipart portfolio gồm `metadata` (JSON title/caption) và `image`; avatar chỉ có `image`. Sắp xếp nhận `{ids: [...]}` chứa chính xác toàn bộ ID ảnh đang có của Barber, mỗi ID một lần.

- Các trang/API hiện dùng authentication chung của TV1. Tất cả controller lấy Barber từ `authenticatedAccountId` do backend cung cấp, không từ client. Nút Đăng xuất sử dụng POST `/logout` có CSRF.
- Chỉ cập nhật avatar/bio/Instagram; account, chi nhánh, level và trạng thái do quản lý. Instagram phải là URL HTTPS thuộc instagram.com/www.instagram.com, không nhận javascript/data URL.
- Upload giới hạn 5 MB, kiểm tra MIME và chữ ký JPG/PNG/WebP trước khi gọi Cloudinary. Không nhận image URL tùy ý từ client. Upload thất bại giữ dữ liệu cũ.
- Ảnh portfolio mới có status DRAFT; API sửa/sắp xếp không đổi status. Công bố và hiển thị công khai phối hợp TV5 sau khi chốt luồng publish. Gỡ ảnh xóa liên kết portfolio trong database; chưa xóa asset Cloudinary do entity không lưu public_id. Nếu upload thành công nhưng transaction database thất bại, asset có thể cần dọn riêng.
- Ba template dashboard/profile/appointment-detail đã thay dữ liệu mẫu bằng dữ liệu thật, dùng fragments và CSS/JS cục bộ. F22 đã bổ sung ngày 10/12/2026: trang chi tiết có bắt đầu/hoàn thành và ghi chú; service cập nhật trạng thái các cấp cha trong cùng transaction (xem plan hoàn thiện).


## Mốc tích hợp 10/12/2026

F05 bổ sung ngừng/kích hoạt chi nhánh, F22 bổ sung cập nhật phục vụ, trang quản lý lịch dùng menu Admin chung và cổng thợ có Đăng xuất. TV4 đã gọi thuật toán giờ trống TV3 và kiểm tra lại khi lưu. Các khoảng nội bộ giữa stage vẫn giữ duration của TV4; không làm tròn thời lượng để ép mọi ranh giới stage về bước 30 phút.

**F19 chưa hoàn tất đầu-cuối:** code TV4 hiện vẫn tạo CONFIRMED ngay, không gọi createBookingHold. Cơ chế cọc TV3/TV5 chỉ áp dụng cho booking có hold. Theo yêu cầu mới nhất, tạm thời chưa nối payment. Không được hiểu rằng luồng khách đã yêu cầu/thanh toán cọc online. Xem checklist hiện hành trong [tv3-completion-plan.md](tv3-completion-plan.md).


## Giờ mở cửa lặp theo tuần

Cần chạy thêm migration `003_branch_opening_hour.sql`. Trang Admin có form chọn nhiều thứ, giờ mở–đóng và ngày hiệu lực; chỉ cấu hình một lần cho các tuần về sau. Các thứ không chọn không bị sửa. Lịch sử và ngoại lệ CLOSED được giữ. Nghiệp vụ mở rộng mẫu theo khoảng truy vấn dùng chung cho tìm slot, phân ca và kiểm tra booking. Chi tiết ở plan hoàn thiện.
