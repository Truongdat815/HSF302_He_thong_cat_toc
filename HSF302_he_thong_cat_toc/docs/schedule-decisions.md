# Quyết định nghiệp vụ lịch làm việc — TV3

Ngày ghi nhận: 09/12/2026 (Asia/Ho_Chi_Minh).

Nguồn quyết định: 13 câu trả lời của chủ dự án trong cuộc trao đổi về Schedule. Số Q dưới đây chỉ bộ câu hỏi của cuộc trao đổi này, không phải Q01–Q10 trong mục 8.2 của `System_Flows_and_Entities(1).docx`.

Tài liệu này cập nhật các quyết định nghiệp vụ để triển khai, bao gồm câu trả lời bổ sung chốt Q4, Q11 và Q12. Việc ghi nhận tài liệu không có nghĩa là đã triển khai backend hoặc thay đổi database.

## 1. Quyết định theo từng câu trả lời

| Câu | Quyết định |
| --- | --- |
| Q1 | Admin thiết lập ca và lịch làm của Barber. Khách chọn thợ, xem giờ khả dụng rồi đặt trong lịch làm đã được phân. Toàn bộ khoảng phục vụ phải nằm trong giờ khả dụng và không giao với booking đang chiếm chỗ. Khi đặt thành công, lịch thợ thể hiện khoảng phục vụ khách từ giờ bắt đầu đến giờ kết thúc. |
| Q2 | Tên chính thức là `BarberLeave`; entity hiện có ánh xạ bảng `barbershop.barber_leave`. |
| Q3 | Admin quản lý toàn hệ thống; từng branch có cấu hình riêng, bao gồm giờ mở cửa. Không bổ sung role quản lý chi nhánh. |
| Q4 | Chấp nhận các quy tắc đã nêu cùng bộ type/status tại §5.1 của tài liệu câu hỏi; ngoại lệ `PENDING` xử lý riêng theo Q11. Giữ tham chiếu §5.1, không tự bổ sung hoặc suy đoán danh sách enum khi chưa có nguyên văn mục đó trong tài liệu này. |
| Q5 | Cho nhiều khoảng không chồng nhau cùng loại; `BREAK` phải nằm trong `WORKING`; ca phải nằm trong giờ mở cửa được cấu hình. |
| Q6 | Mẫu lịch có ngày hiệu lực, giữ lịch sử, sinh lịch theo khoảng cần truy vấn như A10. Chỉ thay lịch tương lai sau khi giải quyết booking bị ảnh hưởng. |
| Q7 | Barber không tự cấu hình hoặc sửa lịch làm. Muốn thay đổi phải liên hệ quản lý ngoài hệ thống để Admin chỉnh. |
| Q8 | Đơn BarberLeave nhập rõ thời điểm bắt đầu/kết thúc, có thể qua nhiều ngày. Không nhận khoảng đã kết thúc hoặc đơn giao với đơn `PENDING`/`APPROVED` của cùng thợ. Không đặt thêm số giờ báo trước. |
| Q9 | Admin xử lý duyệt và thu hồi nghỉ. Barber muốn thu hồi phải liên hệ quản lý ngoài hệ thống để Admin chỉnh. |
| Q10 | Nếu thay đổi lịch/nghỉ ảnh hưởng booking, chặn áp dụng và chuyển sang chức năng điều phối của TV4. Kiểm tra lại trước khi lưu; không tự hủy hoặc tự đổi thợ. |
| Q11 | Giữ chỗ chờ thanh toán/cọc trong **15 phút** kể từ khi tạo giữ chỗ thành công, theo quyền lựa chọn thời lượng chủ dự án đã giao. Hết hạn mà chưa hoàn tất khoản thanh toán cần thiết thì nhả chỗ. Ngoại lệ này chỉ áp dụng cho `PENDING` chờ thanh toán; các trường hợp còn lại theo vòng đời booking hiện có. |
| Q12 | Đặt trước tối đa **2 tuần (14 ngày)**. Bước chọn giờ bắt đầu là 30 phút; loại giờ đã qua. Không thêm buffer hoặc thời hạn báo trước. |
| Q13 | Giữ hợp đồng tính thời gian hiện có. TV2/TV4 cung cấp thợ đủ điều kiện và duration; TV3 tính khả dụng cho các ứng viên/ngày được yêu cầu. Giới hạn tìm kiếm phụ thuộc Q12. |

## 2. Cách hiểu thống nhất để triển khai

### Ca làm, thời gian bận và giờ khách được đặt

`WORKING` là khoảng làm việc do Admin phân. Booking thành công tạo khoảng `BOOKING` liên kết với `appointment_detail`; không đổi toàn bộ ca `WORKING` thành `BOOKING`. Màn hình lịch có thể hiển thị phần đang phục vụ khách và phần còn trống trong cùng một ca.

Công thức theo hợp đồng hiện có:

```text
available = (OPEN ∩ WORKING) − (CLOSED ∪ BREAK ∪ LEAVE ∪ PERSONAL ∪ BOOKING đang chiếm chỗ)
```

Các khoảng loại trừ chỉ có tác dụng khi còn hiệu lực theo trạng thái tương ứng. `PERSONAL`, nếu sử dụng, do Admin quản lý theo Q7. Không có `WORKING` thì không có giờ khả dụng. Đơn nghỉ `PENDING` chưa khóa lịch; nghỉ `APPROVED` tạo `LEAVE` theo A10.

Khách phải xem được giờ khả dụng; ngoài ngày làm hoặc giờ đã có booking thì không được chọn. Bước 30 phút là bước chọn giờ bắt đầu, không bắt buộc duration dịch vụ phải là bội số của 30 phút. Phải kiểm tra toàn bộ thời lượng do TV2/TV4 cung cấp, không chỉ kiểm tra giờ bắt đầu.

Ví dụ: ca 09:00–17:00, nghỉ 12:00–13:00, booking 10:00–11:00 thì khoảng rảnh là 09:00–10:00, 11:00–12:00 và 13:00–17:00. Dịch vụ dài 60 phút không được bắt đầu lúc 09:30 vì giao booking lúc 10:00.

Q5 không có nghĩa là cấm mọi dòng `barber_schedule` giao nhau: `BREAK` và `BOOKING` nằm trong ca `WORKING` theo bản chất mô hình. Quy tắc không chồng cùng loại phải được kiểm tra theo thợ và thời gian có hiệu lực, không áp một ràng buộc cấm giao nhau cho toàn bảng.

### Lịch có ngày hiệu lực

Admin chọn ngày áp dụng mẫu mới; giữ mẫu và lịch sử cũ. Sinh các khoảng `WORKING`/`BREAK` theo ngày trong khoảng truy vấn, chống sinh lặp theo `(schedule_template_id, starts_at)` như A10. Truy vấn giờ để đặt lịch giới hạn trong 14 ngày tới theo Q12; không sinh lịch vô hạn. Giới hạn này dành cho đặt lịch, không hạn chế Admin cấu hình mẫu có hiệu lực xa hơn hoặc xem lịch sử.

Khi đổi giờ mở cửa, ca làm hoặc duyệt nghỉ, phải tìm các booking bị ảnh hưởng. Nếu còn xung đột, không áp dụng thay đổi. Admin xử lý qua chức năng điều phối của TV4 rồi quay lại; kiểm tra lại tại thời điểm lưu để bắt booking mới phát sinh.

### BarberLeave và quyền thực hiện

Barber gửi đơn với khoảng thời gian rõ ràng và lý do. Thời điểm bắt đầu phải nhỏ hơn thời điểm kết thúc. Điều kiện “không nhận khoảng đã kết thúc” không tự mở rộng thành bắt buộc mọi đơn phải bắt đầu trong tương lai hoặc có số giờ báo trước.

Đơn giao với `PENDING`/`APPROVED` của chính thợ bị chặn. Admin duyệt sau khi xử lý booking bị ảnh hưởng; cập nhật đơn và khoảng `LEAVE` nhất quán. Admin thu hồi cũng phải cập nhật khoảng khóa lịch tương ứng và giữ lịch sử. Việc cho đơn nghỉ qua nhiều ngày không tự mở rộng A10 thành hỗ trợ ca làm qua đêm.

### Hợp đồng TV2 / TV3 / TV4 / TV5

- TV2/TV4 xác định danh sách thợ đủ điều kiện và thời lượng cần phục vụ; TV3 không tự tính lại điều kiện chuyên môn hoặc duration.
- Giữ `ScheduleService.getAvailableSlots(branchId, barberId, date, durationMinutes)` trong tài liệu phân công. Yêu cầu nhiều ứng viên/ngày dùng cùng quy tắc và giới hạn đặt trước 14 ngày theo Q12.
- TV4 đặt/đổi lịch và gọi phần quản lý khóa lịch của TV3. Kết quả xem giờ trống không đảm bảo chỗ còn trống khi lưu: phải kiểm tra lại và ghi booking cùng khoảng khóa trong một transaction theo cơ chế chống đặt trùng hiện có.
- TV4/TV5 phối hợp trạng thái giữ chỗ chờ thanh toán. Hết 15 phút chưa hoàn tất khoản thanh toán cần thiết phải nhả chỗ; phải kiểm tra lại trạng thái khi nhả để không nhả booking vừa thanh toán thành công. Không áp thời hạn này cho mọi booking `PENDING` một cách mặc định.

## 3. Chi tiết Q4, Q11 và Q12 đã chốt

| Mục | Quyết định | Cách áp dụng |
| --- | --- | --- |
| Q4 | Chấp nhận quy tắc cùng bộ type/status tại §5.1 | Ngoại lệ `PENDING` chờ thanh toán theo Q11; không đổi các trạng thái khác. |
| Q11 | 15 phút | Tính từ lúc tạo giữ chỗ thành công, không tính từ lúc mở trang chọn giờ. |
| Q12 | 2 tuần = 14 ngày | Áp dụng nhất quán khi tìm slot và khi lưu đặt/đổi lịch. |

Quy ước triển khai Q11: `expiresAt = heldAt + 15 phút`. Trong thời gian còn hạn, chỗ giữ vẫn chặn đặt trùng. Tại `now >= expiresAt`, nếu chưa thanh toán đủ theo yêu cầu thì chỗ giữ hết hiệu lực; tải lại trang không gia hạn. Truy vấn khả dụng phải nhận biết giữ chỗ đã hết hạn ngay cả khi tác vụ cập nhật trạng thái chưa chạy. Nếu đã nhả chỗ, không tự khôi phục booking chỉ vì nhận kết quả thanh toán muộn; TV4/TV5 xử lý theo trạng thái thực tế để tránh đặt trùng.

Quy ước triển khai Q12: thời điểm bắt đầu được chọn phải từ hiện tại đến tối đa `now + 14 ngày` (bao gồm đúng mốc cuối). Chuyển đổi ngày/giờ theo timezone của branch và kiểm tra lại tại thời điểm lưu. Với lịch nhiều buổi, mỗi buổi được đặt phải thỏa giới hạn này; toàn bộ duration vẫn phải nằm trong giờ khả dụng. Đây là giới hạn thời điểm bắt đầu, không phải yêu cầu duration theo bước 30 phút.

Việc có giữ chỗ chờ thanh toán không tự xác định mọi booking đều phải đặt cọc. Phương thức thu tiền và điều kiện áp dụng cọc vẫn cần thống nhất với TV4/TV5.

## 4. Kịch bản nghiệm thu khi triển khai

- Khách thấy và đặt được khoảng đủ duration trong ca; không chọn ngoài ca, giờ đã qua, giờ nghỉ hoặc giờ đã có booking đang chiếm chỗ.
- Nhiều khoảng cùng loại không chồng được chấp nhận; `BREAK` ngoài `WORKING` hoặc ca ngoài giờ mở cửa bị chặn.
- Hai khách cùng đặt một khoảng cho một thợ: chỉ một yêu cầu được giữ chỗ thành công.
- Barber không thể sửa mẫu/ca qua giao diện hoặc gọi trực tiếp endpoint; Admin có thể cấu hình riêng theo branch.
- Đơn nghỉ qua nhiều ngày được nhận nếu thỏa điều kiện; đơn đã kết thúc hoặc giao đơn `PENDING`/`APPROVED` bị chặn; đơn `PENDING` chưa làm mất slot.
- Đổi ca/giờ mở cửa hoặc duyệt nghỉ có booking bị ảnh hưởng bị chặn; booking mới chen vào sau bước kiểm tra ban đầu vẫn phải được phát hiện lúc lưu.
- Thay mẫu theo ngày hiệu lực giữ lịch sử; truy vấn lặp không sinh lịch trùng.
- Chỗ chờ thanh toán giữ đúng 15 phút; tại mốc hết hạn chưa thanh toán thì không còn khóa slot. Tải lại trang không gia hạn; booking đã thanh toán thành công không bị nhả nhầm; `PENDING` không liên quan thanh toán không bị áp thời hạn này.
- Truy vấn và đặt/đổi lịch ngoài 14 ngày bị chặn nhất quán; đúng mốc `now + 14 ngày` được chấp nhận nếu còn khả dụng, sau mốc đó bị chặn. Kiểm tra từng buổi trong lịch nhiều buổi.
