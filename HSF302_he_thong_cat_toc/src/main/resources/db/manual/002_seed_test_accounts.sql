-- TV1: tài khoản test và 3 hạng khách mặc định cho cả nhóm. Chạy tay một lần trên PostgreSQL (Supabase).
-- Chạy lại nhiều lần không tạo trùng: bỏ qua nếu số điện thoại đã có.
-- Mật khẩu chung của mọi tài khoản test: Test@123 (đã băm BCrypt, đúng định dạng code đăng nhập kiểm tra).
-- CHỈ DÙNG ĐỂ TEST. Xóa trước khi demo/nộp chính thức (xem phần cuối file).
--
-- | SĐT        | Vai trò sau khi chạy       | Ghi chú                                                   |
-- | 0900000001 | ADMIN                      |                                                           |
-- | 0900000002 | CUSTOMER                   |                                                           |
-- | 0900000003 | CUSTOMER                   |                                                           |
-- | 0900000004 | chưa có (để gán làm thợ)   | Admin vào Quản lý thợ (F06, TV2) để gán chi nhánh, cấp bậc |
-- | 0900000005 | chưa có (để gán làm thợ)   | Chưa gán thì chưa đăng nhập được                          |
BEGIN;

WITH seed(phone, full_name, email) AS (
    VALUES ('0900000001', 'Quản trị Test', 'admin.test@4m1w.local'),
           ('0900000002', 'Khách Test Một', 'khach1.test@4m1w.local'),
           ('0900000003', 'Khách Test Hai', 'khach2.test@4m1w.local'),
           ('0900000004', 'Thợ Test Một', 'tho1.test@4m1w.local'),
           ('0900000005', 'Thợ Test Hai', 'tho2.test@4m1w.local')
)
INSERT INTO barbershop.account (phone, password_hash, full_name, email, status, created_at, updated_at)
SELECT s.phone, '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC', s.full_name, s.email,
       'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM seed s
WHERE NOT EXISTS (SELECT 1 FROM barbershop.account a WHERE a.phone = s.phone);

INSERT INTO barbershop.admin (admin_id, created_at, updated_at)
SELECT a.account_id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM barbershop.account a
WHERE a.phone = '0900000001'
  AND NOT EXISTS (SELECT 1 FROM barbershop.admin d WHERE d.admin_id = a.account_id);

INSERT INTO barbershop.customer (customer_id, created_at, updated_at)
SELECT a.account_id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM barbershop.account a
WHERE a.phone IN ('0900000002', '0900000003')
  AND NOT EXISTS (SELECT 1 FROM barbershop.customer c WHERE c.customer_id = a.account_id);

-- Hạng khách mặc định (F31). Admin sửa, thêm, ngừng dùng được ở trang Quản lý khách hàng.
WITH tiers(name, description) AS (
    VALUES ('Khách mới', 'Khách mới đăng ký hoặc mới đến lần đầu'),
           ('Thân thiết', 'Khách quay lại thường xuyên'),
           ('VIP Gold', 'Khách chi tiêu cao, ưu tiên chăm sóc')
)
INSERT INTO barbershop.customer_tier (name, description, status, created_at, updated_at)
SELECT t.name, t.description, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM tiers t
WHERE NOT EXISTS (SELECT 1 FROM barbershop.customer_tier x WHERE lower(x.name) = lower(t.name));

COMMIT;

-- Kiểm tra sau khi chạy:
-- SELECT a.account_id, a.phone, a.full_name,
--        CASE WHEN d.admin_id IS NOT NULL THEN 'ADMIN'
--             WHEN b.barber_id IS NOT NULL THEN 'BARBER'
--             WHEN c.customer_id IS NOT NULL THEN 'CUSTOMER'
--             ELSE '(chưa có vai trò)' END AS role
-- FROM barbershop.account a
-- LEFT JOIN barbershop.admin d ON d.admin_id = a.account_id
-- LEFT JOIN barbershop.barber b ON b.barber_id = a.account_id
-- LEFT JOIN barbershop.customer c ON c.customer_id = a.account_id
-- WHERE a.phone LIKE '090000000_'
-- ORDER BY a.phone;

-- Xóa tài khoản test (chỉ khi chúng chưa có lịch hẹn, thanh toán, đánh giá...; nếu có, xóa dữ liệu đó trước):
-- BEGIN;
-- DELETE FROM barbershop.password_reset_token WHERE account_id IN (SELECT account_id FROM barbershop.account WHERE phone LIKE '090000000_');
-- DELETE FROM barbershop.customer WHERE customer_id IN (SELECT account_id FROM barbershop.account WHERE phone LIKE '090000000_');
-- DELETE FROM barbershop.admin WHERE admin_id IN (SELECT account_id FROM barbershop.account WHERE phone LIKE '090000000_');
-- DELETE FROM barbershop.account WHERE phone LIKE '090000000_' AND NOT EXISTS (SELECT 1 FROM barbershop.barber b WHERE b.barber_id = account.account_id);
-- COMMIT;
