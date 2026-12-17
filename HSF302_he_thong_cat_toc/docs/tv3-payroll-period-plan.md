# TV3 · Kế hoạch chốt lương và chuyển dữ liệu PostgreSQL

Ngày 17/12/2026 · Mốc đối chiếu `86970e9` trên `fix/ui-ux`. Hai tệp SQL trong docs chỉ đọc dữ liệu. Các migration 016, 017, 017b trong db/manual ghi dữ liệu. Đã thử riêng trên PostgreSQL 17 với dữ liệu mô phỏng. Chưa chạy trên cơ sở dữ liệu thật.

## 1. Phạm vi và quyết định

- A–E, G2–G12 và H đã được duyệt. G1 theo yêu cầu của leader, dùng trang riêng. Nhóm F chưa có dấu duyệt, giữ dưới dạng đề xuất tích hợp. Không triển khai cách chấm đánh giá, trang Badge, Review hoặc Payment của Quân.
- Lương chỉ gồm hoa hồng. Mỗi chi nhánh có ngày chốt mặc định 25, từ 1 đến 31, tự lấy ngày cuối tháng ngắn. Dùng múi giờ của chi nhánh. Ví dụ kỳ 12/2026 là [26/11 00:00, 26/12 00:00). Ngày 26/12 mặc định mở kỳ 01/2027.
- Lưu ranh giới kỳ khi mở. Nếu đang chốt ngày 25 và đổi thành 20 trong tháng 12, kỳ tháng 12 vẫn kết thúc hết 25/12. Kỳ tháng 1 từ 26/12 đến hết 20/01. Luôn lấy đầu kỳ mới bằng cuối kỳ trước, kể cả lúc chốt bù.
- Không chốt sớm. Scheduler chạy khi khởi động và định kỳ, xử lý theo thứ tự từng chi nhánh, từng kỳ. Khóa bản ghi chi nhánh trong giao dịch, kiểm tra trạng thái và khóa duy nhất để chạy lại an toàn. Lỗi một kỳ thì rollback và ngừng chuỗi của chi nhánh đó. Không điền số 0 thay dữ liệu lỗi.
- Kỳ đã chốt bất biến. Hoàn tiền, thu bổ sung, chi trả muộn và sửa sai phát sinh sau khi khóa đi vào kỳ tương ứng với thời điểm thực tế. Sự kiện đến muộn có ngày thuộc kỳ đã khóa phải có bút toán bù trong kỳ mở và tham chiếu sự kiện gốc.

## 2. Thiết kế dữ liệu dự kiến

Dùng schema `barbershop`. Khóa chính BIGINT, thời điểm TIMESTAMPTZ, tháng là DATE ngày đầu tháng, tỷ lệ NUMERIC(5,2), tổng tiền lương NUMERIC(18,0) theo VNĐ. Giữ giá và tiền thanh toán gốc ở độ chính xác hiện có. Không xóa dây chuyền lịch sử tài chính.

| Đối tượng | Dữ liệu chính | Ràng buộc |
|---|---|---|
| branch | payroll_closing_day mặc định 25, ngày chốt chờ áp dụng và tháng hiệu lực | 1–31, thay đổi không sửa kỳ đang mở |
| payroll_period | branch_id, payroll_month, starts_at, ends_at, timezone, closing_day, status, closed_at | UNIQUE (branch_id, payroll_month), đầu nhỏ hơn cuối, tối đa một OPEN mỗi chi nhánh |
| barber_payroll | period_id, barber_id, opening_balance, gross_earned, eligible_increase, refund_reduction, adjustments, paid, closing_balance, completed_stages | UNIQUE (period_id, barber_id), kiểm tra phương trình số dư, giữ cả số dư âm |
| payroll_adjustment | period_id, barber_id, loại, số tiền có dấu, nguồn, khóa chống trùng, lý do, người ghi, thời điểm | Chỉ ghi thêm, liên kết hoa hồng, khoản chi hoặc thanh toán gốc tùy loại. Không trừ cùng khoản hoàn hai lần |
| appointment_detail | completed_at khi công đoạn thực sự hoàn tất | Ghi một lần, không lấy giờ hẹn hoặc updated_at làm giờ hoàn tất lịch sử |
| barber_commission | Giữ các tỷ lệ gốc, thêm thông tin phân bổ, kỳ, tỷ lệ đánh giá khi tích hợp | Phân biệt chưa có dữ liệu với 0%. Giữ nguyên is_combo_snapshot NULL của dữ liệu cũ |
| barber_commission_payout | Giữ phân bổ từng khoản, bổ sung phương thức và liên kết giao dịch chi | CASH, TRANSFER, để NULL cho lịch sử chưa biết. Không tự gán tiền mặt |

Đề xuất thêm đầu giao dịch `payroll_disbursement` cho một lần chi có nhiều dòng FIFO. Lưu chi nhánh, thợ, mã đối soát, tổng, phương thức, admin và ngày chi. UNIQUE (branch_id, barber_id, reference) ở đầu giao dịch. Không đặt UNIQUE riêng trên reference của bảng phân bổ. Cùng mã và nội dung được trả kết quả cũ, khác nội dung phải báo lỗi. Trước khi thêm bảng, rà lại khả năng tái sử dụng dữ liệu chi hiện có.

Chỉ mục cần đánh giá bằng kế hoạch truy vấn trên bản sao gồm kỳ theo chi nhánh và ngày, bảng lương theo thợ và kỳ, khoản chi theo ngày, phân bổ thanh toán theo dòng dịch vụ và giao dịch, hoa hồng theo thợ và earned_at. Tận dụng chỉ mục sẵn có.

## 3. Thứ tự triển khai ứng dụng

1. **Kỳ lương.** Tạo entity, DTO, repository interface, service và implementation theo cấu trúc hiện tại. Tách logic xác định kỳ khỏi PayrollController và PayrollServiceImpl. Admin chỉ cấu hình ngày chốt, không có nút khóa sớm.
2. **Ca và công thức.** BarberPortalServiceImpl.rollUp hiện chỉ gọi creditCompletedParts khi cả dòng dịch vụ hoàn tất. Ghi nhận từng công đoạn lúc hoàn thành, kể cả khi dòng dịch vụ chưa xong. Kiểm tra cả nhánh hủy một phần trong BookingServiceImpl. Thay điều kiện earned_month và toàn dòng hoàn tất trong completedStages bằng khoảng kỳ và thời điểm công đoạn. Đếm một lần, xếp theo thời điểm và ID, thưởng từ ca chạm ngưỡng, không hồi tố. Hoàn tiền không trừ ca.
3. **Phân bổ.** Combo một thợ tính một lần trên giá combo, nhiều thợ theo phần giá trị từng công đoạn, không trả nguyên giá cho mỗi thợ. Nếu thiếu giá trị phân bổ hoặc tỷ lệ thì chờ cấu hình. Chụp tỷ lệ tại thời điểm áp dụng, không đọc lại danh hiệu hiện tại để tính đơn cũ. Trường hợp combo một thợ qua nhiều kỳ hoặc vượt ngưỡng giữa các ca cần chốt cách chọn tỷ lệ trước khi quyết toán.
4. **Đối soát.** Phân biệt hoa hồng theo giá dịch vụ với phần đủ điều kiện từ thực thu. Tái dựng COLLECTION và REFUND thành công theo payment.paid_at và ID, theo từng payment_allocation. Tính chênh lệch giữa hoa hồng lũy kế sau và trước mỗi giao dịch với cùng tỷ lệ gốc, làm tròn xuống đến đồng. Tiền cọc có trước khi hoàn tất chỉ đủ điều kiện khi phát sinh quyền hưởng. Không lấy số thu hiện tại áp ngược vào kỳ trước.
5. **Chi trả.** Cho phép trả một phần, nhiều lần, trước ngày chốt, từ trang tổng hoặc chi tiết. Cần số tiền dương, mã đối soát và phương thức. Khóa và tính lại số dư trước khi chi, phân bổ FIFO theo ngày đủ điều kiện và ID. Khi xem kỳ cũ chỉ chi phần còn thiếu thực tế, ghi ngày chi hiện tại. Giữ nút tra cứu khoảng ngày tách khỏi giới hạn chi. Không sửa, xóa giao dịch hoặc chi hàng loạt.
6. **Chi nhánh.** BarberCommissionRepository, BarberCommissionPayoutRepository và recordPayout hiện kiểm tra cả chi nhánh hiện tại của thợ. Đổi sang chi nhánh nguồn của đơn cho quyền xem và trả nợ cũ. Hợp danh sách thợ hiện tại với thợ có số dư hoặc giao dịch của chi nhánh, kể cả đã nghỉ. Không bù chéo chi nhánh.
7. **Đánh giá.** Chuẩn bị interface nhận thợ, chi nhánh, đầu và cuối kỳ, trả tỷ lệ thực tế và trần. Dự kiến F1–F8 áp dụng toàn kỳ khi chốt. Khi tắt dùng 0%, khi bật mà thiếu dữ liệu thì hoãn chốt. Khoản đã ứng chỉ quyết toán chênh lệch. Kiểm tra từng tỷ lệ và tổng tối đa 100% tại backend và UI. Không tính lại kỳ đã khóa. Quân quyết định quy tắc đếm đơn từ 4,5 sao.
8. **Giao diện.** Admin tổng hợp theo kỳ và chi nhánh. Trang /admin/payroll/barbers/{id} và /barber/commissions dùng chung fragment, phân trang 20 dòng, lọc mã đơn và trạng thái, hiển thị phân rã %, giá, phân bổ, thu, hoàn, lịch sử chi và điều chỉnh. Barber chỉ lấy tài khoản đăng nhập. Link Barber dùng appointmentDetailId. Link Admin dùng appointmentId sau khi thành viên Appointment xác nhận endpoint. Không tự tạo trùng trang đơn. Chưa xuất Excel/PDF.

### Quy tắc đối soát

```text
Cuối kỳ = Đầu kỳ + Tăng đủ điều kiện − Giảm do hoàn + Điều chỉnh khác − Đã chi
Nợ = max(Cuối kỳ, 0)
Chi dư = max(−Cuối kỳ, 0)
Đầu kỳ sau = Cuối kỳ trước
```

Kỳ mở ghi “Tạm tính”. Khoản giảm hiển thị dạng (150.000 VNĐ). Không cộng gross_earned lần thứ hai. Nếu đã trả 300.000 trên đơn 1 triệu với tỷ lệ 30%, rồi hoàn 500.000 ở kỳ sau, kỳ đã chốt giữ nguyên và kỳ sau giảm 150.000. Nếu chỉ phát sinh thêm 100.000, chuyển chi dư 50.000 sang kỳ tiếp theo.

## 4. Kế hoạch triển khai SQL cho cả hai môi trường

Thư mục migration là `src/main/resources/db/manual`. Kiểm tra lại sau khi đồng bộ dev để không trùng migration của thành viên khác. Mở từng tệp trong Query Tool hoặc dán nguyên tệp vào SQL Editor. Mỗi lần chạy một tệp. Chạy 016 đúng một lần. Chỉ chạy 017 và 017b khi đã dừng ghi và sẵn sàng chuyển ứng dụng. Không để code cũ tiếp tục sinh giao dịch sau khi lấy số dư chuyển đổi.

| Thứ tự | Tệp dự kiến | Điều kiện chuyển bước |
|---|---|---|
| 0 | docs/payroll-preflight.sql và docs/payroll-baseline.sql | Đã kiểm tra quyền, đối chiếu kiểu cột và lưu số liệu gốc |
| 1 | 016_payroll_period.sql | Tạo bảng, cột mới theo hướng tương thích bản cũ. Kiểm tra khóa, chỉ mục, quyền và schema |
| 2a | 017_payroll_history.sql | Tạo kỳ theo ngày 25 từ lần ghi nhận hoặc chi đầu tiên đến kỳ hiện tại. Gắn hoa hồng theo earned_at và gom dòng chi cùng chi nhánh, thợ, mã, người chi và thời điểm |
| 2b | 017b_payroll_balances.sql | Chỉ dựng số dư cho kỳ IMPORTED, giữ OPEN để tính trực tiếp. Không gán số ca cũ, phương thức chi hoặc thưởng đánh giá khi không biết. Khoản thiếu tỷ lệ chưa được tính vào lương |
| 3 | 018_payroll_verify.sql | Kiểm tra kỳ trùng, hở, số dư nối kỳ, nguồn trùng, khoản chi và số liệu gốc. Không bật chốt nếu còn lệch |
| 4 | Bản ứng dụng mới | Thử đọc, ghi trên local, sau đó cho phép chốt bù, kiểm tra lần chạy thứ hai |

Mỗi migration ghi dữ liệu dùng giao dịch, dừng khi gặp lỗi, ghi nhận phiên bản đã áp dụng. Không chỉ dựa vào IF NOT EXISTS khi cột có thể sai kiểu. Chạy cùng phiên bản SQL cho hai môi trường, dùng dữ liệu riêng của từng nơi. Không nạp seed hoặc chạy lại toàn bộ 001–015. Đối chiếu riêng 010, 013, 014 và 015 nếu thiếu cấu trúc.

### Kiểm tra ngay trước khi thay đổi

1. Chạy [payroll-preflight.sql](payroll-preflight.sql) trên từng môi trường. Kiểm tra đích kết nối và 56 cột thuộc 16 bảng. FOUND chỉ xác nhận cột có thể đọc, phải so kiểu, mặc định, khóa và quyền thực tế. Nếu thiếu bảng, thiếu cột, thiếu quyền hoặc RLS lọc dữ liệu, xử lý trước khi lấy số gốc.
2. Chạy [payroll-baseline.sql](payroll-baseline.sql) với quyền đọc đầy đủ. Lưu kết quả riêng ngoài Git. Dòng BARBER tổng hợp theo chi nhánh đơn và thợ. Dòng BRANCH tính thu, hoàn thành công theo phân bổ. moved là số dòng hoa hồng khác chi nhánh hiện tại của thợ. undated_allocations khác 0 cần điều tra trước khi dựng lịch sử. Đây là số kiểm soát, chưa phải số nợ.
3. Lập danh sách thời điểm không xác định, combo cũ, giao dịch thiếu phân bổ, mã chi dùng nhiều lần. Chưa đủ chứng cứ thì giữ số dư đầu kỳ đã đối soát và báo ngoại lệ. Không tạo hoa hồng cho đơn cũ chưa từng có khoản ghi nhận, không đoán ngày hoàn tất hoặc gán thưởng mới vào lịch sử.
4. Chọn mốc chuyển đổi theo từng chi nhánh. Dựng các kỳ lịch sử có đủ dữ liệu, dùng ngày 25 làm giả định kỹ thuật nếu chưa có lịch chốt và đã thống nhất mốc. Đối với dữ liệu cũ chỉ biết earned_at, bảo toàn thời điểm ghi nhận gốc và đánh dấu giới hạn lịch sử. Không vừa nhập số dư ban đầu vừa phát lại giao dịch đã nằm trong số dư đó.

### Local qua pgAdmin

1. Kiểm tra đúng server local, database mặc định theo tài liệu dự án là barbershop_demo, schema barbershop. Sao lưu dạng Custom và phục hồi thử sang database riêng, ví dụ barbershop_payroll_test. Không ghi đè database đang dùng. Nếu bản sao có ràng buộc GiST cần btree_gist, kiểm tra extension trên database thử trước khi phục hồi.
2. Profile local-postgres đang để ddl-auto=update. Tắt ứng dụng khi chạy SQL. Khi thử bản mới đặt biến môi trường SPRING_JPA_HIBERNATE_DDL_AUTO=validate trong cấu hình chạy riêng, trỏ LOCAL_DB_NAME vào bản thử. Profile mặc định dùng none và Flyway tắt. Tránh để Hibernate tự tạo bảng trước migration.
3. Mở Query Tool trên đúng bản thử. Chạy bước 0–4 và kiểm tra lại số liệu. Thử đổi ngày chốt, tháng 2, qua năm, server ngừng hai kỳ, hoàn một phần/toàn bộ, thanh toán trễ, hai lần chi đồng thời, thợ chuyển chi nhánh, combo qua kỳ, ca 9→10 và 19→20. Chạy lại trên local chính khi bản thử đạt.

### Supabase

1. Xác nhận đúng project, bản sao lưu có thể phục hồi, vai trò triển khai, quyền backend và các môi trường dùng chung. So sánh cấu trúc với local, không yêu cầu số lượng bản ghi giống local.
2. Thống nhất thời gian dừng ghi với nhóm. Tạm dừng cả tác vụ nền và các luồng tạo giao dịch liên quan. Lấy lại số gốc sau khi ngừng ghi. Chạy cùng bộ SQL đã kiểm thử qua SQL Editor, kiểm tra kết quả từng bước. Không đưa dữ liệu demo local lên Supabase.
3. Kiểm tra quyền trên bảng và sequence mới. Không cấp quyền đọc lương cho anon hoặc authenticated đại trà. Nếu schema được công khai qua API, rà soát RLS và kiểm tra bằng đúng vai trò ứng dụng trước khi mở lại.
4. Triển khai backend tương thích, đối soát số dư, sau đó bật scheduler và luồng ghi. Kiểm tra log lần chốt bù đầu tiên và xác nhận chạy lại không tạo trùng. Các máy thành viên cập nhật local bằng bộ migration cùng commit.

## 5. Tiêu chí nghiệm thu và khôi phục

- Khi dừng ghi, chạy lại baseline phải giữ nguyên tổng thu, hoàn, chi và số dòng cũ trên chính môi trường đó. Kiểm tra riêng số dư từng thợ theo chi nhánh nguồn, cả thợ đã chuyển. Không dùng tổng toàn hệ thống để che chênh lệch giữa hai chi nhánh.
- Không có kỳ chồng lấn hoặc bỏ ngày, không có hai bản chốt cùng kỳ, không mất số dư âm, không tạo hai bút toán cho một lần hoàn. Tổng phân bổ FIFO bằng số tiền của giao dịch. Thử lại sau lỗi và khi hai admin thao tác đồng thời.
- Nếu lỗi trước COMMIT, rollback giao dịch đang chạy. Nếu đã commit và chưa mở ghi, giữ scheduler tắt, quay lại ứng dụng tương thích và đối chiếu hoặc phục hồi bản sao sang database riêng. Khi đã có giao dịch mới, giữ nguyên lịch sử, ghi nhận mốc và sửa tiến bằng migration hoặc bút toán điều chỉnh đã kiểm tra. Không tự xóa bảng hoặc phục hồi đè làm mất giao dịch mới.
