# Chạy demo với PostgreSQL local

Cần Java 21 và PostgreSQL đang chạy trên máy. Dùng một database riêng vì profile `local-postgres` để Hibernate cập nhật cấu trúc bảng khi khởi động. Các lệnh dưới đây chạy từ thư mục `HSF302_he_thong_cat_toc` chứa `pom.xml`.

## Khởi tạo một lần

1. Mở `psql` hoặc Query Tool trong pgAdmin với quyền quản trị PostgreSQL. Tạo database và tài khoản riêng, rồi kết nối sang `barbershop_demo` để tạo schema với quyền sở hữu của tài khoản ứng dụng.

   ```sql
   CREATE ROLE barbershop_demo LOGIN;
   CREATE DATABASE barbershop_demo OWNER barbershop_demo;
   ```

   Trong `psql`, dùng `\password barbershop_demo` để đặt mật khẩu mà không ghi mật khẩu vào lệnh SQL. Trên pgAdmin, đặt mật khẩu trong phần thuộc tính của role. Sau khi chuyển kết nối sang `barbershop_demo`, chạy:

   ```sql
   CREATE SCHEMA IF NOT EXISTS barbershop AUTHORIZATION barbershop_demo;
   ```

2. Đặt `LOCAL_DB_PASSWORD` trong cấu hình chạy ứng dụng hoặc trong `.env` cục bộ. Có thể đặt `LOCAL_DB_PORT`, `LOCAL_DB_NAME` và `LOCAL_DB_USER` nếu cấu hình PostgreSQL khác mặc định. Profile luôn kết nối tới `127.0.0.1`.

3. Khởi động ứng dụng để tạo bảng.

   ```powershell
   .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local-postgres'
   ```

4. Nạp dữ liệu mẫu vào đúng database local sau khi ứng dụng khởi động thành công.

   ```powershell
   $seedDir = 'src/main/resources/db/manual'
   psql -h 127.0.0.1 -p 5432 -U barbershop_demo -d barbershop_demo -v ON_ERROR_STOP=1 `
     -f "$seedDir/004_seed_base_system.sql" -f "$seedDir/002_seed_test_accounts.sql" `
     -f "$seedDir/007_seed_full_demo_data.sql"
   ```

   Nếu cổng hoặc tên database/tài khoản đã được đổi ở bước 2, dùng cùng giá trị cho `psql`. Mở [trang đăng nhập](http://localhost:8080/login). Tài khoản mẫu quản trị `0900000001`, thợ `0900000004`, khách `0900000002` dùng mật khẩu demo `Test@123`.

Những lần sau chỉ cần chạy bước 3. Kiểm tra dữ liệu vẫn còn sau khi khởi động lại bằng cách đăng nhập và mở danh sách lịch hẹn.

Ở trang lịch của quản trị, chọn chi nhánh **4M1W Thủ Đức** (5 thợ mẫu) và khoảng ngày tương lai, rồi bấm **Xếp 2 thợ mỗi ngày**. Có thể chạy riêng `007_seed_full_demo_data.sql` để bổ sung hai thợ mới nếu đã nạp bộ dữ liệu demo cũ. Profile local tự tạo bảng phân trực, còn database chạy profile mặc định cần áp dụng `008_branch_daily_roster.sql` trước khi chạy bản có tính năng này.

Để thử đổi thợ, tạo lịch mới với lựa chọn không chỉ định thợ. Trong **Quản lý lịch hẹn**, gửi đề xuất cho một công đoạn, rồi đăng nhập bằng tài khoản khách đã đặt để phản hồi trong **Lịch hẹn của tôi**. Các lịch cũ chưa ghi nhận lựa chọn của khách được xử lý theo luồng giữ thợ hiện tại. Database chạy profile mặc định cần áp dụng thêm `009_appointment_change_proposal.sql`.

Nếu một thợ trực bận, admin có thể chọn thợ dự phòng đủ chuyên môn và đánh dấu **Dùng thợ dự phòng ngoài danh sách trực** trong đề xuất cùng ngày. Khách đồng ý thì lịch riêng đó chuyển ngay. Sau khi xử lý hết lịch còn hiệu lực của thợ rời ca, mở **Phân ca thợ & Lịch ngày** và chọn **Thay thợ trực trong ngày**. Database chạy profile mặc định cần áp dụng `012_proposal_duty_substitution.sql` sau script 009.

Khi sửa giá, hệ thống tính lại dịch vụ tương ứng trong các hóa đơn chưa từng có khoản thu thành công. Nếu số tiền phải trả giảm xuống dưới mức cọc đang chờ, mức cọc tối đa giảm theo tổng mới. Hóa đơn về 0 được xác nhận mà không ghi giao dịch thu tiền. Database đã có ràng buộc trạng thái giữ cọc cũ cần áp dụng `011_booking_hold_waived.sql`.

## Thử hoa hồng và phát tiền

1. Trong **Dịch vụ → Công đoạn**, đặt giá phần việc của combo và đánh dấu các thợ đủ chuyên môn của mỗi công đoạn. Ví dụ combo `500.000 đ` có ba phần `100.000 đ`, `200.000 đ` và `200.000 đ`.
2. Trong **Hoa hồng thợ**, cấu hình tỷ lệ theo thợ, công đoạn và ngày áp dụng. Ví dụ `30%`, `50%` và `60%` trên ba phần ở trên cho lần lượt `30.000 đ`, `100.000 đ` và `120.000 đ` khi cả combo hoàn thành. Dịch vụ một công đoạn dùng giá trên hóa đơn làm cơ sở. Nếu tổng giá phần việc vượt giá hóa đơn, hệ thống giảm cơ sở tính theo tỷ lệ để hoa hồng nằm trong số tiền của hóa đơn.
3. Sau khi khách đã thanh toán, admin đối chiếu số có thể phát, chi theo quy trình của tiệm rồi bấm **Ghi nhận đã phát** với mã đối soát. Khoản đã phát dư do hoàn tiền được bù vào số tiền có thể phát tiếp theo. Thợ xem được công đoạn, số đã cộng và số đã phát cho mình. Dữ liệu dịch vụ hoàn thành trước khi có tính năng không được cộng tự động.

Khi chạy profile mặc định, áp dụng `010_barber_pay_rate.sql` và `012_service_stage_barbers.sql`. Với PostgreSQL local do Hibernate quản lý, các bảng mới được tạo khi khởi động.
