-- Seed dữ liệu mẫu đầy đủ và ánh xạ đồng bộ giữa 3 vai trò ADMIN / BARBER / CUSTOMER
-- Có thể chạy lại nhiều lần (idempotent): chỉ bổ sung hoặc kích hoạt dữ liệu mẫu còn thiếu.
-- Mật khẩu chung của các tài khoản test (0900000001..0900000008): Test@123
-- Trên DB mới, chạy 004_seed_base_system.sql và 002_seed_test_accounts.sql trước.

BEGIN;
SELECT pg_advisory_xact_lock(hashtext('barbershop_seed_full_demo_v1'));

DO $$
DECLARE
    v_pwd_hash CONSTANT TEXT := '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC';
    v_today DATE := (CURRENT_TIMESTAMP AT TIME ZONE 'Asia/Ho_Chi_Minh')::DATE;
    v_now TIMESTAMPTZ := CURRENT_TIMESTAMP;

    v_admin_id BIGINT;
    v_branch1_id BIGINT;
    v_branch2_id BIGINT;

    v_lvl_std BIGINT;
    v_lvl_sen BIGINT;
    v_lvl_mst BIGINT;

    v_cat_cut BIGINT;
    v_cat_care BIGINT;
    v_cat_style BIGINT;

    v_spec_cut BIGINT;
    v_spec_care BIGINT;
    v_spec_perm BIGINT;

    v_tier_new BIGINT;
    v_tier_loyal BIGINT;
    v_tier_vip BIGINT;

    v_cust1_id BIGINT;
    v_cust2_id BIGINT;
    v_cust3_id BIGINT;
    v_cust4_id BIGINT;

    v_barber1_id BIGINT; -- 0900000004 Thợ Test Một
    v_barber2_id BIGINT; -- 0900000005 Thợ Test Hai
    v_barber3_id BIGINT; -- 0900000006 Trần Tuấn Khang
    v_barber4_id BIGINT; -- 0900000007 Lê Anh Tuấn (Chi nhánh Q1)
    v_tmp_barber_id BIGINT;

    v_svc_basic BIGINT;
    v_svc_fade BIGINT;
    v_svc_wash BIGINT;
    v_svc_pomp BIGINT;
    v_svc_combo_vip BIGINT;
    v_svc_combo_dye BIGINT;
    v_svc_q1_cut BIGINT;
    v_svc_q1_fade BIGINT;
    v_svc_q1_combo BIGINT;

    v_st_basic BIGINT;
    v_st_fade BIGINT;
    v_st_wash BIGINT;
    v_st_pomp BIGINT;
    v_st_cvip_1 BIGINT;
    v_st_cvip_2 BIGINT;
    v_st_cdye_1 BIGINT;
    v_st_cdye_2 BIGINT;
    v_st_cdye_3 BIGINT;
    v_st_q1_cut BIGINT;

    v_tpl_id BIGINT;
    v_leave_app_id BIGINT;
    v_day DATE;
    v_dow INT;
    v_s_ts TIMESTAMPTZ;
    v_e_ts TIMESTAMPTZ;

    v_appt_id BIGINT;
    v_as_id BIGINT;
    v_as_id2 BIGINT;
    v_asch_id BIGINT;
    v_asch_id2 BIGINT;
    v_ad_id BIGINT;
    v_ad_id2 BIGINT;
    v_pay_id BIGINT;
    v_art_id BIGINT;
    v_sample_sch_id BIGINT;
BEGIN
    -- 1. Admin & Branches
    SELECT account_id INTO v_admin_id FROM barbershop.account WHERE phone = '0900000001' LIMIT 1;
    IF v_admin_id IS NULL THEN
        INSERT INTO barbershop.account (phone, password_hash, full_name, email, status, created_at, updated_at)
        VALUES ('0900000001', v_pwd_hash, 'Nguyễn Minh Quân', 'admin@4m1w.local', 'ACTIVE', v_now, v_now)
        RETURNING account_id INTO v_admin_id;
    END IF;
    INSERT INTO barbershop.admin (admin_id, created_at, updated_at)
    SELECT v_admin_id, v_now, v_now
    WHERE NOT EXISTS (SELECT 1 FROM barbershop.admin WHERE admin_id = v_admin_id);

    SELECT branch_id INTO v_branch1_id FROM barbershop.branch WHERE name = '4M1W Thủ Đức' LIMIT 1;
    IF v_branch1_id IS NULL THEN
        INSERT INTO barbershop.branch (name, address, phone, email, timezone, cancellation_notice_minutes, status, created_at, updated_at)
        VALUES ('4M1W Thủ Đức', '123 Võ Văn Ngân, Thủ Đức, TP. Hồ Chí Minh', '0900000099', 'thuduc@4m1w.local', 'Asia/Ho_Chi_Minh', 120, 'ACTIVE', v_now, v_now)
        RETURNING branch_id INTO v_branch1_id;
    END IF;

    SELECT branch_id INTO v_branch2_id FROM barbershop.branch WHERE name = '4M1W Quận 1' LIMIT 1;
    IF v_branch2_id IS NULL THEN
        INSERT INTO barbershop.branch (name, address, phone, email, timezone, cancellation_notice_minutes, status, created_at, updated_at)
        VALUES ('4M1W Quận 1', '88 Nguyễn Huệ, Bến Nghé, Quận 1, TP. Hồ Chí Minh', '0900000098', 'quan1@4m1w.local', 'Asia/Ho_Chi_Minh', 120, 'ACTIVE', v_now, v_now)
        RETURNING branch_id INTO v_branch2_id;
    END IF;

    -- Chuẩn hóa giờ mở cửa T2-CN (08:00 - 21:00) cho cả 2 chi nhánh để khách đặt được tất cả các ngày trong tuần
    UPDATE barbershop.branch_opening_hour
    SET status = 'CANCELLED'
    WHERE branch_id = v_branch1_id AND status = 'ACTIVE';

    INSERT INTO barbershop.branch_opening_hour (branch_id, day_of_week, opens_at, closes_at, effective_from, status, created_at)
    SELECT v_branch1_id, d, TIME '08:00', TIME '21:00', v_today - 10, 'ACTIVE', v_now
    FROM generate_series(1, 7) AS d;

    IF NOT EXISTS (SELECT 1 FROM barbershop.branch_opening_hour WHERE branch_id = v_branch2_id AND status = 'ACTIVE') THEN
        INSERT INTO barbershop.branch_opening_hour (branch_id, day_of_week, opens_at, closes_at, effective_from, status, created_at)
        SELECT v_branch2_id, d, TIME '08:00', TIME '21:00', v_today - 10, 'ACTIVE', v_now
        FROM generate_series(1, 7) AS d;
    END IF;

    -- Ngoại lệ giờ mở cửa chi nhánh (hiển thị trong tab Giờ mở cửa & Chi nhánh)
    IF NOT EXISTS (SELECT 1 FROM barbershop.branch_schedule WHERE branch_id = v_branch1_id) THEN
        INSERT INTO barbershop.branch_schedule (branch_id, starts_at, ends_at, type, status, note, created_at, updated_at)
        VALUES
            (v_branch1_id, ((v_today + 9) + TIME '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh', ((v_today + 9) + TIME '22:00') AT TIME ZONE 'Asia/Ho_Chi_Minh', 'OPEN', 'ACTIVE', 'Mở tăng cường cuối tuần phục vụ khách dịp lễ', v_now, v_now),
            (v_branch1_id, ((v_today + 14) + TIME '18:00') AT TIME ZONE 'Asia/Ho_Chi_Minh', ((v_today + 14) + TIME '21:00') AT TIME ZONE 'Asia/Ho_Chi_Minh', 'CLOSED', 'ACTIVE', 'Bảo trì định kỳ hệ thống ghế gội', v_now, v_now);
    END IF;

    -- 2. Master Categories / Levels / Specialties / Tiers
    SELECT barber_level_id INTO v_lvl_std FROM barbershop.barber_level WHERE lower(name) = 'standard' LIMIT 1;
    SELECT barber_level_id INTO v_lvl_sen FROM barbershop.barber_level WHERE lower(name) = 'senior' LIMIT 1;
    SELECT barber_level_id INTO v_lvl_mst FROM barbershop.barber_level WHERE lower(name) = 'master' LIMIT 1;

    SELECT service_category_id INTO v_cat_cut FROM barbershop.service_category WHERE lower(name) = 'cắt tóc' LIMIT 1;
    SELECT service_category_id INTO v_cat_care FROM barbershop.service_category WHERE lower(name) = 'chăm sóc tóc' LIMIT 1;
    SELECT service_category_id INTO v_cat_style FROM barbershop.service_category WHERE lower(name) = 'tạo kiểu' LIMIT 1;

    SELECT specialty_id INTO v_spec_cut FROM barbershop.specialty WHERE lower(name) = 'cắt tóc nam' LIMIT 1;
    SELECT specialty_id INTO v_spec_care FROM barbershop.specialty WHERE lower(name) = 'chăm sóc tóc' LIMIT 1;
    SELECT specialty_id INTO v_spec_perm FROM barbershop.specialty WHERE lower(name) = 'uốn và nhuộm' LIMIT 1;

    SELECT customer_tier_id INTO v_tier_new FROM barbershop.customer_tier WHERE lower(name) = 'khách mới' LIMIT 1;
    SELECT customer_tier_id INTO v_tier_loyal FROM barbershop.customer_tier WHERE lower(name) = 'thân thiết' LIMIT 1;
    SELECT customer_tier_id INTO v_tier_vip FROM barbershop.customer_tier WHERE lower(name) = 'vip gold' LIMIT 1;

    -- 3. Accounts + Barbers (0900000004..0900000007)
    SELECT account_id INTO v_barber1_id FROM barbershop.account WHERE phone = '0900000004' LIMIT 1;
    INSERT INTO barbershop.barber (barber_id, branch_id, barber_level_id, status, created_at, updated_at)
    SELECT v_barber1_id, v_branch1_id, v_lvl_sen, 'ACTIVE', v_now, v_now
    WHERE v_barber1_id IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM barbershop.barber WHERE barber_id = v_barber1_id);
    UPDATE barbershop.barber
    SET branch_id = v_branch1_id,
        barber_level_id = v_lvl_sen,
        avatar_url = COALESCE(NULLIF(avatar_url, ''), '/img/barber-hoang.jpg'),
        bio = COALESCE(NULLIF(bio, ''), 'Chuyên Fade sắc nét, Textured Crop và tư vấn form đầu nam Á Đông với hơn 5 năm kinh nghiệm.'),
        career_started_on = COALESCE(career_started_on, DATE '2021-03-01'),
        instagram_url = CASE WHEN instagram_url IS NULL OR instagram_url = '' OR instagram_url LIKE '%thotestmot%'
                             THEN 'https://www.instagram.com/4m1w.hoangminhkhoi' ELSE instagram_url END,
        status = 'ACTIVE',
        updated_at = v_now
    WHERE barber_id = v_barber1_id;

    -- Kích hoạt 0900000005 (Nguyễn Đức Minh)
    SELECT account_id INTO v_barber2_id FROM barbershop.account WHERE phone = '0900000005' LIMIT 1;
    IF v_barber2_id IS NULL THEN
        INSERT INTO barbershop.account (phone, password_hash, full_name, email, status, created_at, updated_at)
        VALUES ('0900000005', v_pwd_hash, 'Nguyễn Đức Minh', 'minh.barber@4m1w.local', 'ACTIVE', v_now, v_now)
        RETURNING account_id INTO v_barber2_id;
    END IF;
    INSERT INTO barbershop.barber (barber_id, branch_id, barber_level_id, avatar_url, bio, career_started_on, instagram_url, status, created_at, updated_at)
    SELECT v_barber2_id, v_branch1_id, v_lvl_mst, '/img/barber-minh.jpg',
           'Master Stylist chuyên Pompadour cổ điển, uốn Premlock và nhuộm khói thời trang.',
           DATE '2019-03-15', 'https://www.instagram.com/4m1w.nguyenducminh', 'ACTIVE', v_now, v_now
    WHERE NOT EXISTS (SELECT 1 FROM barbershop.barber WHERE barber_id = v_barber2_id);

    -- Thợ 3 (Chi nhánh Thủ Đức - Standard)
    SELECT account_id INTO v_barber3_id FROM barbershop.account WHERE phone = '0900000006' LIMIT 1;
    IF v_barber3_id IS NULL THEN
        INSERT INTO barbershop.account (phone, password_hash, full_name, email, status, created_at, updated_at)
        VALUES ('0900000006', v_pwd_hash, 'Trần Tuấn Khang', 'khang.barber@4m1w.local', 'ACTIVE', v_now, v_now)
        RETURNING account_id INTO v_barber3_id;
    END IF;
    INSERT INTO barbershop.barber (barber_id, branch_id, barber_level_id, avatar_url, bio, career_started_on, instagram_url, status, created_at, updated_at)
    SELECT v_barber3_id, v_branch1_id, v_lvl_std, '/img/barber-khang.jpg',
           'Phong cách trẻ trung, tỉ mỉ trong từng đường kéo, chuyên cắt gọn công sở và gội massage.',
           DATE '2023-06-01', 'https://www.instagram.com/4m1w.khangbarber', 'ACTIVE', v_now, v_now
    WHERE NOT EXISTS (SELECT 1 FROM barbershop.barber WHERE barber_id = v_barber3_id);

    -- Thợ 4 (Chi nhánh Quận 1 - Master)
    SELECT account_id INTO v_barber4_id FROM barbershop.account WHERE phone = '0900000007' LIMIT 1;
    IF v_barber4_id IS NULL THEN
        INSERT INTO barbershop.account (phone, password_hash, full_name, email, status, created_at, updated_at)
        VALUES ('0900000007', v_pwd_hash, 'Lê Anh Tuấn', 'tuan.barber@4m1w.local', 'ACTIVE', v_now, v_now)
        RETURNING account_id INTO v_barber4_id;
    END IF;
    INSERT INTO barbershop.barber (barber_id, branch_id, barber_level_id, avatar_url, bio, career_started_on, instagram_url, status, created_at, updated_at)
    SELECT v_barber4_id, v_branch2_id, v_lvl_mst, '/img/barber-tuan.jpg',
           'Trưởng chi nhánh Quận 1 — 8 năm kinh nghiệm tạo kiểu quý ông, cạo râu chuẩn cổ điển.',
           DATE '2018-09-10', 'https://www.instagram.com/4m1w.tuanbarber', 'ACTIVE', v_now, v_now
    WHERE NOT EXISTS (SELECT 1 FROM barbershop.barber WHERE barber_id = v_barber4_id);

    -- 4. Customers + ánh xạ Hạng khách & Thợ yêu thích
    SELECT account_id INTO v_cust1_id FROM barbershop.account WHERE phone = '0900000002' LIMIT 1;
    SELECT account_id INTO v_cust2_id FROM barbershop.account WHERE phone = '0900000003' LIMIT 1;
    SELECT account_id INTO v_cust3_id FROM barbershop.account WHERE phone = '0938145188' LIMIT 1;
    SELECT account_id INTO v_cust4_id FROM barbershop.account WHERE phone = '0900000008' LIMIT 1;
    IF v_cust4_id IS NULL THEN
        INSERT INTO barbershop.account (phone, password_hash, full_name, email, status, created_at, updated_at)
        VALUES ('0900000008', v_pwd_hash, 'Nguyễn Hoàng Nam', 'nam.khach@4m1w.local', 'ACTIVE', v_now, v_now)
        RETURNING account_id INTO v_cust4_id;
    END IF;
    INSERT INTO barbershop.customer (customer_id, favorite_barber_id, customer_tier_id, default_hair_note, created_at, updated_at)
    SELECT v_cust4_id, v_barber4_id, v_tier_loyal, 'Cắt Side Part 7/3, sấy nhẹ giữ nếp tự nhiên.', v_now, v_now
    WHERE NOT EXISTS (SELECT 1 FROM barbershop.customer WHERE customer_id = v_cust4_id);

    UPDATE barbershop.customer
    SET customer_tier_id = COALESCE(customer_tier_id, v_tier_vip),
        favorite_barber_id = COALESCE(favorite_barber_id, v_barber1_id),
        default_hair_note = COALESCE(NULLIF(default_hair_note, ''), 'Undercut 2 bên cạo sát 3mm, giữ mái dài vừa phải.')
    WHERE customer_id = v_cust1_id;

    UPDATE barbershop.customer
    SET customer_tier_id = COALESCE(customer_tier_id, v_tier_loyal),
        favorite_barber_id = COALESCE(favorite_barber_id, v_barber2_id),
        default_hair_note = COALESCE(NULLIF(default_hair_note, ''), 'Tóc dày xoăn nhẹ, ưu tiên tỉa layer thoáng.')
    WHERE customer_id = v_cust2_id;

    IF v_cust3_id IS NOT NULL THEN
        UPDATE barbershop.customer
        SET customer_tier_id = COALESCE(customer_tier_id, v_tier_new),
            favorite_barber_id = COALESCE(favorite_barber_id, v_barber1_id),
            default_hair_note = COALESCE(NULLIF(default_hair_note, ''), 'Cắt gọn 2 bên, gội thư giãn.')
        WHERE customer_id = v_cust3_id;
    END IF;

    -- 5. Services + Multi-stage Combos + Level Prices + Barber Skills
    SELECT service_id INTO v_svc_basic FROM barbershop.service WHERE branch_id = v_branch1_id AND name = 'Cắt tóc nam cơ bản' LIMIT 1;
    SELECT service_id INTO v_svc_fade  FROM barbershop.service WHERE branch_id = v_branch1_id AND name = 'Cắt tóc Fade' LIMIT 1;
    SELECT service_id INTO v_svc_wash  FROM barbershop.service WHERE branch_id = v_branch1_id AND name = 'Gội đầu thư giãn' LIMIT 1;
    SELECT service_id INTO v_svc_pomp  FROM barbershop.service WHERE branch_id = v_branch1_id AND name = 'Tạo kiểu Pompadour' LIMIT 1;

    UPDATE barbershop.service SET image_url = '/img/work-beard-shave.jpg' WHERE service_id = v_svc_wash AND (image_url IS NULL OR image_url = '');

    -- Combo 1 (2 chặng liên tiếp)
    SELECT service_id INTO v_svc_combo_vip FROM barbershop.service WHERE branch_id = v_branch1_id AND name = 'Combo Gội - Cắt - Tạo Kiểu VIP' LIMIT 1;
    IF v_svc_combo_vip IS NULL THEN
        INSERT INTO barbershop.service (branch_id, service_category_id, name, description, base_price, image_url, is_combo, status, created_at, updated_at)
        VALUES (v_branch1_id, v_cat_cut, 'Combo Gội - Cắt - Tạo Kiểu VIP',
                'Trải nghiệm trọn gói 2 chặng: Gội xả thư giãn & tư vấn kiểu tóc, tiếp nối bằng Cắt Fade và sấy tạo kiểu chuyên sâu.',
                240000, '/img/work-dye-silver.jpg', true, 'ACTIVE', v_now, v_now)
        RETURNING service_id INTO v_svc_combo_vip;
        INSERT INTO barbershop.service_stage (service_id, name, description, sequence_order, estimated_duration_minutes, minimum_gap_minutes, is_required, created_at, updated_at)
        VALUES
            (v_svc_combo_vip, 'Gội xả & Tư vấn form tóc', 'Gội sạch, massage thư giãn da đầu và chọn form phù hợp.', 1, 30, 0, true, v_now, v_now),
            (v_svc_combo_vip, 'Cắt Fade & Tạo kiểu hoàn thiện', 'Cắt tỉa chính xác, cạo viền và tạo kiểu sáp giữ nếp.', 2, 45, 0, true, v_now, v_now);
    END IF;

    -- Combo 2 (3 chặng có khoảng nghỉ thuốc)
    SELECT service_id INTO v_svc_combo_dye FROM barbershop.service WHERE branch_id = v_branch1_id AND name = 'Combo Uốn Nhuộm Thời Trang' LIMIT 1;
    IF v_svc_combo_dye IS NULL THEN
        INSERT INTO barbershop.service (branch_id, service_category_id, name, description, base_price, image_url, is_combo, status, created_at, updated_at)
        VALUES (v_branch1_id, v_cat_style, 'Combo Uốn Nhuộm Thời Trang',
                'Quy trình 3 chặng chuẩn salon: Vào thuốc (chờ kích nhiệt 30 phút), Xả phục hồi keratin và Cắt tỉa tạo kiểu.',
                480000, '/img/work-dye-fashion.jpg', true, 'ACTIVE', v_now, v_now)
        RETURNING service_id INTO v_svc_combo_dye;
        INSERT INTO barbershop.service_stage (service_id, name, description, sequence_order, estimated_duration_minutes, minimum_gap_minutes, is_required, created_at, updated_at)
        VALUES
            (v_svc_combo_dye, 'Xử lý nền & Vào thuốc', 'Kiểm tra chất tóc và vào thuốc uốn/nhuộm.', 1, 30, 30, true, v_now, v_now),
            (v_svc_combo_dye, 'Xả thuốc & Hấp phục hồi', 'Xả sạch hóa chất và khóa ẩm keratin.', 2, 30, 0, true, v_now, v_now),
            (v_svc_combo_dye, 'Cắt tỉa & Sấy tạo kiểu', 'Hoàn thiện form tóc và hướng dẫn chăm sóc tại nhà.', 3, 30, 0, true, v_now, v_now);
    END IF;

    -- Dịch vụ chi nhánh 2 (Quận 1)
    SELECT service_id INTO v_svc_q1_cut FROM barbershop.service WHERE branch_id = v_branch2_id AND name = 'Cắt tóc quý ông Quận 1' LIMIT 1;
    IF v_svc_q1_cut IS NULL THEN
        INSERT INTO barbershop.service (branch_id, service_category_id, name, description, base_price, image_url, is_combo, status, created_at, updated_at)
        VALUES (v_branch2_id, v_cat_cut, 'Cắt tóc quý ông Quận 1', 'Cắt tỉa, cạo râu khăn nóng và tạo kiểu chuẩn quý ông.', 180000, '/img/work-textured-crop.jpg', false, 'ACTIVE', v_now, v_now)
        RETURNING service_id INTO v_svc_q1_cut;
        INSERT INTO barbershop.service_stage (service_id, name, description, sequence_order, estimated_duration_minutes, minimum_gap_minutes, is_required, created_at, updated_at)
        VALUES (v_svc_q1_cut, 'Cắt & Tạo kiểu quý ông', 'Cắt form, cạo viền và tạo kiểu sáp cao cấp.', 1, 45, 0, true, v_now, v_now);
    END IF;
    SELECT service_id INTO v_svc_q1_fade FROM barbershop.service WHERE branch_id = v_branch2_id AND name = 'Skin Fade Cao Cấp' LIMIT 1;
    IF v_svc_q1_fade IS NULL THEN
        INSERT INTO barbershop.service (branch_id, service_category_id, name, description, base_price, image_url, is_combo, status, created_at, updated_at)
        VALUES (v_branch2_id, v_cat_cut, 'Skin Fade Cao Cấp', 'Fade chân mượt 0mm kết hợp gội dưỡng chất.', 220000, '/img/work-skin-fade.jpg', false, 'ACTIVE', v_now, v_now)
        RETURNING service_id INTO v_svc_q1_fade;
        INSERT INTO barbershop.service_stage (service_id, name, description, sequence_order, estimated_duration_minutes, minimum_gap_minutes, is_required, created_at, updated_at)
        VALUES (v_svc_q1_fade, 'Skin Fade & Gội xả', 'Fade chuyển tầng 0mm và gội sạch.', 1, 45, 0, true, v_now, v_now);
    END IF;
    SELECT service_id INTO v_svc_q1_combo FROM barbershop.service WHERE branch_id = v_branch2_id AND name = 'Combo Thư Giãn & Cắt Tóc Q1' LIMIT 1;
    IF v_svc_q1_combo IS NULL THEN
        INSERT INTO barbershop.service (branch_id, service_category_id, name, description, base_price, image_url, is_combo, status, created_at, updated_at)
        VALUES (v_branch2_id, v_cat_care, 'Combo Thư Giãn & Cắt Tóc Q1', 'Combo 2 chặng: Cạo râu khăn nóng + Cắt tóc tạo kiểu.', 280000, '/img/work-beard-trim.jpg', true, 'ACTIVE', v_now, v_now)
        RETURNING service_id INTO v_svc_q1_combo;
        INSERT INTO barbershop.service_stage (service_id, name, description, sequence_order, estimated_duration_minutes, minimum_gap_minutes, is_required, created_at, updated_at)
        VALUES
            (v_svc_q1_combo, 'Cạo râu khăn nóng & Gội mặt', 'Ủ khăn nóng và cạo sạch thư giãn.', 1, 30, 0, true, v_now, v_now),
            (v_svc_q1_combo, 'Cắt tỉa & Sấy tạo kiểu', 'Tạo kiểu tóc chuẩn form.', 2, 45, 0, true, v_now, v_now);
    END IF;

    -- Bảng giá theo cấp bậc thợ (service_level_price)
    INSERT INTO barbershop.service_level_price (service_id, barber_level_id, price, status, created_at, updated_at)
    SELECT v.svc_id, v.lvl_id, v.price, 'ACTIVE', v_now, v_now
    FROM (VALUES
        (v_svc_basic, v_lvl_std, 100000::numeric),
        (v_svc_basic, v_lvl_sen, 120000::numeric),
        (v_svc_basic, v_lvl_mst, 150000::numeric),
        (v_svc_fade,  v_lvl_std, 150000::numeric),
        (v_svc_fade,  v_lvl_sen, 180000::numeric),
        (v_svc_fade,  v_lvl_mst, 210000::numeric),
        (v_svc_pomp,  v_lvl_sen, 140000::numeric),
        (v_svc_pomp,  v_lvl_mst, 160000::numeric),
        (v_svc_combo_vip, v_lvl_sen, 260000::numeric),
        (v_svc_combo_vip, v_lvl_mst, 290000::numeric)
    ) AS v(svc_id, lvl_id, price)
    WHERE NOT EXISTS (
        SELECT 1 FROM barbershop.service_level_price slp
        WHERE slp.service_id = v.svc_id AND slp.barber_level_id = v.lvl_id
    );

    -- Gán toàn bộ dịch vụ chi nhánh 1 cho 3 thợ chi nhánh 1, và chi nhánh 2 cho Lê Anh Tuấn
    INSERT INTO barbershop.barber_service (barber_id, service_id)
    SELECT b.b_id, s.service_id
    FROM (VALUES (v_barber1_id), (v_barber2_id), (v_barber3_id)) AS b(b_id)
    CROSS JOIN barbershop.service s
    WHERE s.branch_id = v_branch1_id AND s.status = 'ACTIVE'
    ON CONFLICT DO NOTHING;

    INSERT INTO barbershop.barber_service (barber_id, service_id)
    SELECT v_barber4_id, s.service_id
    FROM barbershop.service s
    WHERE s.branch_id = v_branch2_id AND s.status = 'ACTIVE'
    ON CONFLICT DO NOTHING;

    INSERT INTO barbershop.barber_specialty (barber_id, specialty_id)
    SELECT b.b_id, sp.sp_id
    FROM (VALUES (v_barber1_id), (v_barber2_id), (v_barber3_id), (v_barber4_id)) AS b(b_id)
    CROSS JOIN (VALUES (v_spec_cut), (v_spec_care), (v_spec_perm)) AS sp(sp_id)
    WHERE sp.sp_id IS NOT NULL
    ON CONFLICT DO NOTHING;

    -- 6. Lịch làm việc T2-CN (08:00-20:00) cho cả 4 thợ + nghỉ trưa xen kẽ + materialize vào barber_schedule
    -- Chỉ khởi tạo bộ lịch mẫu 7 ngày nếu thợ chưa có đủ 7 ngày WORKING ACTIVE (tránh ghi đè tùy chỉnh của Admin)
    IF (SELECT COUNT(DISTINCT day_of_week) FROM barbershop.schedule_template WHERE barber_id = v_barber1_id AND type = 'WORKING' AND status = 'ACTIVE') < 7 THEN
        UPDATE barbershop.schedule_template
        SET status = 'INACTIVE', updated_at = v_now
        WHERE barber_id IN (v_barber1_id, v_barber2_id, v_barber3_id, v_barber4_id)
          AND status = 'ACTIVE';

        UPDATE barbershop.barber_schedule
        SET status = 'CANCELLED', updated_at = v_now
        WHERE type IN ('WORKING', 'BREAK')
          AND status = 'ACTIVE'
          AND schedule_template_id IN (
              SELECT schedule_template_id FROM barbershop.schedule_template WHERE status = 'INACTIVE'
          );

        FOR v_dow IN 1..7 LOOP
            -- Barber 1 & 4: nghỉ trưa 12:30-13:30; Barber 2: 12:00-13:00; Barber 3: 13:00-14:00
            INSERT INTO barbershop.schedule_template (barber_id, day_of_week, starts_local, ends_local, type, effective_from, effective_to, status, created_at, updated_at)
            VALUES
                (v_barber1_id, v_dow, TIME '08:00', TIME '20:00', 'WORKING', v_today - 10, v_today + 30, 'ACTIVE', v_now, v_now),
                (v_barber1_id, v_dow, TIME '12:30', TIME '13:30', 'BREAK',   v_today - 10, v_today + 30, 'ACTIVE', v_now, v_now),
                (v_barber2_id, v_dow, TIME '08:00', TIME '20:00', 'WORKING', v_today - 10, v_today + 30, 'ACTIVE', v_now, v_now),
                (v_barber2_id, v_dow, TIME '12:00', TIME '13:00', 'BREAK',   v_today - 10, v_today + 30, 'ACTIVE', v_now, v_now),
                (v_barber3_id, v_dow, TIME '08:00', TIME '20:00', 'WORKING', v_today - 10, v_today + 30, 'ACTIVE', v_now, v_now),
                (v_barber3_id, v_dow, TIME '13:00', TIME '14:00', 'BREAK',   v_today - 10, v_today + 30, 'ACTIVE', v_now, v_now),
                (v_barber4_id, v_dow, TIME '08:00', TIME '20:00', 'WORKING', v_today - 10, v_today + 30, 'ACTIVE', v_now, v_now),
                (v_barber4_id, v_dow, TIME '12:30', TIME '13:30', 'BREAK',   v_today - 10, v_today + 30, 'ACTIVE', v_now, v_now);
        END LOOP;
    END IF;

    -- Bổ sung hai thợ tại Thủ Đức để thử phân 2 thợ trực từ nhóm 5 người.
    WITH extra(phone, full_name, email) AS (VALUES
        ('0900000009', 'Phan Quốc Đạt', 'dat.barber@4m1w.local'),
        ('0900000010', 'Đỗ Thành Long', 'long.barber@4m1w.local')
    )
    INSERT INTO barbershop.account (phone, password_hash, full_name, email, status, created_at, updated_at)
    SELECT e.phone, v_pwd_hash, e.full_name, e.email, 'ACTIVE', v_now, v_now
    FROM extra e WHERE NOT EXISTS (SELECT 1 FROM barbershop.account a WHERE a.phone = e.phone);

    FOR v_tmp_barber_id IN SELECT account_id FROM barbershop.account WHERE phone IN ('0900000009', '0900000010') LOOP
        INSERT INTO barbershop.barber (barber_id, branch_id, barber_level_id, status, created_at, updated_at)
        VALUES (v_tmp_barber_id, v_branch1_id, v_lvl_std, 'ACTIVE', v_now, v_now)
        ON CONFLICT DO NOTHING;

        INSERT INTO barbershop.barber_service (barber_id, service_id)
        SELECT v_tmp_barber_id, s.service_id FROM barbershop.service s
        JOIN barbershop.barber b ON b.barber_id = v_tmp_barber_id AND b.branch_id = s.branch_id
        WHERE s.branch_id = v_branch1_id AND s.status = 'ACTIVE'
        ON CONFLICT DO NOTHING;

        IF NOT EXISTS (SELECT 1 FROM barbershop.schedule_template WHERE barber_id = v_tmp_barber_id) THEN
            INSERT INTO barbershop.schedule_template (barber_id, day_of_week, starts_local, ends_local, type,
                                                       effective_from, effective_to, status, created_at, updated_at)
            SELECT v_tmp_barber_id, d, TIME '08:00', TIME '20:00', 'WORKING', v_today, v_today + 30, 'ACTIVE', v_now, v_now
            FROM generate_series(1, 7) AS d;
        END IF;
    END LOOP;

    -- Materialize lịch 10 ngày quanh hôm nay cho calendar Admin/Barber hiển thị đầy đủ
    FOR v_day IN SELECT (v_today + offs)::date FROM generate_series(-2, 7) AS offs LOOP
        v_dow := EXTRACT(ISODOW FROM v_day)::INT;
        FOR v_tpl_id, v_tmp_barber_id, v_s_ts, v_e_ts IN
            SELECT t.schedule_template_id, t.barber_id,
                   (v_day + t.starts_local) AT TIME ZONE 'Asia/Ho_Chi_Minh',
                   (v_day + t.ends_local) AT TIME ZONE 'Asia/Ho_Chi_Minh'
            FROM barbershop.schedule_template t
            WHERE t.status = 'ACTIVE' AND t.day_of_week = v_dow
        LOOP
            INSERT INTO barbershop.barber_schedule (barber_id, schedule_template_id, starts_at, ends_at, type, status, note, created_at, updated_at)
            SELECT v_tmp_barber_id, v_tpl_id, v_s_ts, v_e_ts, t.type, 'ACTIVE',
                   CASE WHEN t.type = 'BREAK' THEN 'Nghỉ trưa theo ca' ELSE NULL END, v_now, v_now
            FROM barbershop.schedule_template t
            WHERE t.schedule_template_id = v_tpl_id
              AND NOT EXISTS (
                  SELECT 1 FROM barbershop.barber_schedule bs
                  WHERE bs.schedule_template_id = v_tpl_id AND bs.starts_at = v_s_ts
              );
        END LOOP;
    END LOOP;

    -- 1 block PERSONAL (họp nội bộ) ngày +4
    IF NOT EXISTS (SELECT 1 FROM barbershop.barber_schedule WHERE barber_id = v_barber3_id AND type = 'PERSONAL') THEN
        INSERT INTO barbershop.barber_schedule (barber_id, starts_at, ends_at, type, status, note, created_at, updated_at)
        VALUES (v_barber3_id, ((v_today + 4) + TIME '17:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
                ((v_today + 4) + TIME '18:00') AT TIME ZONE 'Asia/Ho_Chi_Minh', 'PERSONAL', 'ACTIVE',
                'Đào tạo kỹ thuật Fade mới nội bộ', v_now, v_now);
    END IF;

    -- Đơn xin nghỉ (PENDING / APPROVED / REJECTED)
    IF NOT EXISTS (SELECT 1 FROM barbershop.barber_leave) THEN
        INSERT INTO barbershop.barber_leave (barber_id, starts_at, ends_at, reason, status, created_at, updated_at)
        VALUES (v_barber1_id, ((v_today + 11) + TIME '13:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
                ((v_today + 11) + TIME '18:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
                'Khám sức khỏe định kỳ buổi chiều', 'PENDING', v_now, v_now);

        INSERT INTO barbershop.barber_leave (barber_id, starts_at, ends_at, reason, status, reviewed_by, reviewed_at, decision_note, created_at, updated_at)
        VALUES (v_barber3_id, ((v_today + 8) + TIME '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
                ((v_today + 8) + TIME '12:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
                'Việc gia đình buổi sáng', 'APPROVED', v_admin_id, v_now - INTERVAL '1 day', 'Đã duyệt, các thợ khác hỗ trợ ca sáng.', v_now - INTERVAL '1 day', v_now)
        RETURNING barber_leave_id INTO v_leave_app_id;

        INSERT INTO barbershop.barber_schedule (barber_id, barber_leave_id, starts_at, ends_at, type, status, note, created_at, updated_at)
        VALUES (v_barber3_id, v_leave_app_id,
                ((v_today + 8) + TIME '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
                ((v_today + 8) + TIME '12:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
                'LEAVE', 'ACTIVE', 'Nghỉ phép đã duyệt', v_now, v_now);

        INSERT INTO barbershop.barber_leave (barber_id, starts_at, ends_at, reason, status, reviewed_by, reviewed_at, decision_note, created_at, updated_at)
        VALUES (v_barber2_id, ((v_today + 6) + TIME '09:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
                ((v_today + 6) + TIME '17:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
                'Xin nghỉ cuối tuần', 'REJECTED', v_admin_id, v_now - INTERVAL '2 days', 'Cuối tuần lượng khách cao, vui lòng đổi sang giữa tuần.', v_now - INTERVAL '2 days', v_now);
    END IF;

    -- 7. Certifications + Badge Rules + Barber Portfolios
    IF NOT EXISTS (SELECT 1 FROM barbershop.certification) THEN
        INSERT INTO barbershop.certification (barber_id, name, issuer, issued_on, expires_on, certificate_url, verification_status, created_at, updated_at)
        VALUES
            (v_barber1_id, 'Chứng chỉ Toni&Guy Fade Mastery', 'Toni&Guy Academy', DATE '2022-05-10', NULL, NULL, 'VERIFIED', v_now, v_now),
            (v_barber1_id, 'An toàn vệ sinh dụng cụ Barber', 'Sở Y tế TP.HCM', DATE '2026-10-01', DATE '2028-10-01', NULL, 'PENDING', v_now, v_now),
            (v_barber2_id, 'Master Barber International Diploma', 'Wahl Education', DATE '2020-08-20', NULL, NULL, 'VERIFIED', v_now, v_now),
            (v_barber2_id, 'Kỹ thuật Uốn & Nhuộm Thời trang', 'Schwarzkopf Pro VN', DATE '2023-02-14', NULL, NULL, 'VERIFIED', v_now, v_now),
            (v_barber3_id, 'Chứng chỉ Barber Cơ bản 4M1W', '4M1W Academy', DATE '2024-01-15', NULL, NULL, 'VERIFIED', v_now, v_now),
            (v_barber4_id, 'Asian Men Hair Design Award', 'Vietnam Barber Expo', DATE '2021-11-11', NULL, NULL, 'VERIFIED', v_now, v_now);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM barbershop.badge_rule) THEN
        INSERT INTO barbershop.badge_rule (name, icon_url, minimum_review_count, minimum_average_rating, rank_order, status, created_at, updated_at)
        VALUES
            ('Thợ Triển Vọng', NULL, 1, 4.0, 1, 'ACTIVE', v_now, v_now),
            ('Nghệ Nhân Tỉ Mỉ', NULL, 2, 4.5, 2, 'ACTIVE', v_now, v_now),
            ('Bậc Thầy Kéo Vàng', NULL, 3, 4.7, 3, 'ACTIVE', v_now, v_now);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM barbershop.barber_portfolio) THEN
        INSERT INTO barbershop.barber_portfolio (barber_id, title, image_url, caption, sort_order, status, created_at, updated_at)
        VALUES
            (v_barber1_id, 'Mid Skin Fade & Textured Crop', '/img/work-skin-fade.jpg', 'Độ chuyển mượt từ 0mm kết hợp mái tỉa layer tự nhiên.', 0, 'PUBLISHED', v_now, v_now),
            (v_barber1_id, 'Textured Crop Mùa Hè', '/img/work-textured-crop.jpg', 'Gọn gàng, dễ vuốt sáp trong 2 phút mỗi sáng.', 1, 'PUBLISHED', v_now, v_now),
            (v_barber1_id, 'Taper Fade Cổ Điển (Chờ duyệt)', '/img/work-beard-trim.jpg', 'Mẫu tác phẩm mới chụp tuần này, chờ Admin công bố.', 2, 'DRAFT', v_now, v_now),
            (v_barber2_id, 'Classic Pompadour Lịch Lãm', '/img/work-pompadour.jpg', 'Phồng mái chuẩn form doanh nhân, giữ nếp cả ngày.', 0, 'PUBLISHED', v_now, v_now),
            (v_barber2_id, 'Nhuộm Khói Bạc Thời Thượng', '/img/work-dye-silver.jpg', 'Nâng nền an toàn kèm hấp phục hồi keratin.', 1, 'PUBLISHED', v_now, v_now),
            (v_barber2_id, 'Uốn Premlock Cá Tính (Chờ duyệt)', '/img/work-dye-fashion.jpg', 'Kiểu tóc mới hoàn thành chờ Admin kiểm duyệt.', 2, 'DRAFT', v_now, v_now),
            (v_barber3_id, 'Side Part Công Sở Gọn Gàng', '/img/work-textured-crop.jpg', 'Phù hợp môi trường văn phòng.', 0, 'PUBLISHED', v_now, v_now),
            (v_barber4_id, 'Cạo Râu Khăn Nóng & Fade Quý Ông', '/img/work-beard-shave.jpg', 'Trải nghiệm chăm sóc toàn diện tại chi nhánh Quận 1.', 0, 'PUBLISHED', v_now, v_now);
    END IF;

    -- Lấy stage đầu của các dịch vụ chính
    SELECT service_stage_id INTO v_st_basic  FROM barbershop.service_stage WHERE service_id = v_svc_basic ORDER BY sequence_order LIMIT 1;
    SELECT service_stage_id INTO v_st_fade   FROM barbershop.service_stage WHERE service_id = v_svc_fade ORDER BY sequence_order LIMIT 1;
    SELECT service_stage_id INTO v_st_wash   FROM barbershop.service_stage WHERE service_id = v_svc_wash ORDER BY sequence_order LIMIT 1;
    SELECT service_stage_id INTO v_st_pomp   FROM barbershop.service_stage WHERE service_id = v_svc_pomp ORDER BY sequence_order LIMIT 1;
    SELECT service_stage_id INTO v_st_cvip_1 FROM barbershop.service_stage WHERE service_id = v_svc_combo_vip AND sequence_order = 1 LIMIT 1;
    SELECT service_stage_id INTO v_st_cvip_2 FROM barbershop.service_stage WHERE service_id = v_svc_combo_vip AND sequence_order = 2 LIMIT 1;
    SELECT service_stage_id INTO v_st_q1_cut FROM barbershop.service_stage WHERE service_id = v_svc_q1_cut ORDER BY sequence_order LIMIT 1;

    -- 8. Seed 10 Appointments đủ các trạng thái + Payments + Allocations + Booking Holds + Reviews + Notifications
    IF NOT EXISTS (SELECT 1 FROM barbershop.appointment WHERE appointment_code LIKE 'BK-DEMO-%') THEN

        -- A1: COMPLETED (-5 ngày), Thợ Test Một, Khách 1, Đã thu đủ 120.000đ, Review PUBLISHED 5★
        v_s_ts := ((v_today - 5) + TIME '10:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today - 5) + TIME '10:30') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-001', v_cust1_id, v_branch1_id, 'COMPLETED', 'Phạm Gia Huy', '0900000002', 'Cắt gọn 2 bên', 120, v_now - INTERVAL '6 days', v_now - INTERVAL '6 days', v_s_ts)
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_basic, 1, v_barber1_id, 120000, 'Cắt tóc nam cơ bản', 'COMPLETED', v_now - INTERVAL '6 days', v_s_ts)
        RETURNING appointment_service_id INTO v_as_id;
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, note, created_at, updated_at)
        VALUES (v_as_id, v_st_basic, v_s_ts, v_e_ts, 'COMPLETED', NULL, v_now - INTERVAL '6 days', v_e_ts)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, note, created_at, updated_at)
        VALUES (v_asch_id, v_barber1_id, 'Cắt tóc nam cơ bản', v_s_ts, v_e_ts, 'COMPLETED', 'Khách hài lòng form tóc.', v_now - INTERVAL '6 days', v_e_ts)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber1_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now - INTERVAL '6 days', v_e_ts);
        INSERT INTO barbershop.booking_hold (appointment_id, required_amount, created_at, expires_at, status, resolved_at)
        VALUES (v_appt_id, 50000, v_now - INTERVAL '6 days', v_now - INTERVAL '6 days' + INTERVAL '15 minutes', 'PAID', v_now - INTERVAL '6 days' + INTERVAL '5 minutes');
        INSERT INTO barbershop.payment (appointment_id, amount, method, type, status, transaction_reference, idempotency_key, paid_at, created_at, updated_at)
        VALUES (v_appt_id, 120000, 'EWALLET', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-001', 'IDEMP-DEMO-001', v_e_ts, v_e_ts, v_e_ts)
        RETURNING payment_id INTO v_pay_id;
        INSERT INTO barbershop.payment_allocation (payment_id, appointment_service_id, amount) VALUES (v_pay_id, v_as_id, 120000);
        INSERT INTO barbershop.review (appointment_detail_id, rating, comment, status, created_at, updated_at)
        VALUES (v_ad_id, 5, 'Thợ cắt rất tỉ mỉ, đường fade đều và tư vấn kiểu hợp khuôn mặt.', 'PUBLISHED', v_e_ts + INTERVAL '1 hour', v_e_ts + INTERVAL '1 hour');

        -- A2: COMPLETED (-3 ngày), Thợ Test Một, Khách 2, Đã thu đủ 180.000đ, Review PUBLISHED 5★
        v_s_ts := ((v_today - 3) + TIME '14:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today - 3) + TIME '14:45') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-002', v_cust2_id, v_branch1_id, 'COMPLETED', 'Võ Quốc Bảo', '0900000003', 'Mid fade sát', 120, v_now - INTERVAL '4 days', v_now - INTERVAL '4 days', v_s_ts)
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_fade, 1, v_barber1_id, 180000, 'Cắt tóc Fade', 'COMPLETED', v_now - INTERVAL '4 days', v_s_ts)
        RETURNING appointment_service_id INTO v_as_id;
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, note, created_at, updated_at)
        VALUES (v_as_id, v_st_fade, v_s_ts, v_e_ts, 'COMPLETED', NULL, v_now - INTERVAL '4 days', v_e_ts)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, note, created_at, updated_at)
        VALUES (v_asch_id, v_barber1_id, 'Cắt tóc Fade', v_s_ts, v_e_ts, 'COMPLETED', 'Đã tạo kiểu hoàn chỉnh.', v_now - INTERVAL '4 days', v_e_ts)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber1_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now - INTERVAL '4 days', v_e_ts);
        INSERT INTO barbershop.payment (appointment_id, amount, method, type, status, transaction_reference, idempotency_key, paid_at, created_at, updated_at)
        VALUES (v_appt_id, 180000, 'BANK_TRANSFER', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-002', 'IDEMP-DEMO-002', v_e_ts, v_e_ts, v_e_ts)
        RETURNING payment_id INTO v_pay_id;
        INSERT INTO barbershop.payment_allocation (payment_id, appointment_service_id, amount) VALUES (v_pay_id, v_as_id, 180000);
        INSERT INTO barbershop.review (appointment_detail_id, rating, comment, status, created_at, updated_at)
        VALUES (v_ad_id, 5, 'Fade cực mượt, không gian tiệm sạch sẽ sang trọng.', 'PUBLISHED', v_e_ts + INTERVAL '2 hours', v_e_ts + INTERVAL '2 hours');

        -- A3: COMPLETED (-2 ngày), Thợ Test Một + Thợ Test Hai (Combo 2 chặng!), Đã thu 290.000đ, Review PUBLISHED 5★ cho Thợ 1 & Thợ 2
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-003', v_cust2_id, v_branch1_id, 'COMPLETED', 'Võ Quốc Bảo', '0900000003', 'Combo thư giãn cuối tuần', 120, v_now - INTERVAL '3 days', v_now - INTERVAL '3 days', v_now - INTERVAL '2 days')
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_combo_vip, 1, v_barber2_id, 290000, 'Combo Gội - Cắt - Tạo Kiểu VIP', 'COMPLETED', v_now - INTERVAL '3 days', v_now - INTERVAL '2 days')
        RETURNING appointment_service_id INTO v_as_id;
        v_s_ts := ((v_today - 2) + TIME '10:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today - 2) + TIME '10:30') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_cvip_1, v_s_ts, v_e_ts, 'COMPLETED', v_now - INTERVAL '3 days', v_e_ts)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_asch_id, v_barber1_id, 'Chặng 1: Gội xả & Tư vấn form tóc', v_s_ts, v_e_ts, 'COMPLETED', v_now - INTERVAL '3 days', v_e_ts)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber1_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now - INTERVAL '3 days', v_e_ts);
        INSERT INTO barbershop.review (appointment_detail_id, rating, comment, status, created_at, updated_at)
        VALUES (v_ad_id, 5, 'Gội massage da đầu rất đã, đúng giờ hẹn.', 'PUBLISHED', v_e_ts + INTERVAL '1 hour', v_e_ts + INTERVAL '1 hour');

        v_s_ts := ((v_today - 2) + TIME '10:30') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today - 2) + TIME '11:15') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_cvip_2, v_s_ts, v_e_ts, 'COMPLETED', v_now - INTERVAL '3 days', v_e_ts)
        RETURNING appointment_schedule_id INTO v_asch_id2;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_asch_id2, v_barber2_id, 'Chặng 2: Cắt Fade & Tạo kiểu hoàn thiện', v_s_ts, v_e_ts, 'COMPLETED', v_now - INTERVAL '3 days', v_e_ts)
        RETURNING appointment_detail_id INTO v_ad_id2;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber2_id, v_ad_id2, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now - INTERVAL '3 days', v_e_ts);
        INSERT INTO barbershop.review (appointment_detail_id, rating, comment, status, created_at, updated_at)
        VALUES (v_ad_id2, 5, 'Master cắt cực chuẩn, vào nếp đẹp tự nhiên.', 'PUBLISHED', v_e_ts + INTERVAL '1 hour', v_e_ts + INTERVAL '1 hour');

        INSERT INTO barbershop.payment (appointment_id, amount, method, type, status, transaction_reference, idempotency_key, paid_at, created_at, updated_at)
        VALUES (v_appt_id, 290000, 'CARD', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-003', 'IDEMP-DEMO-003', v_e_ts, v_e_ts, v_e_ts)
        RETURNING payment_id INTO v_pay_id;
        INSERT INTO barbershop.payment_allocation (payment_id, appointment_service_id, amount) VALUES (v_pay_id, v_as_id, 290000);

        -- A4: COMPLETED (hôm qua -1 ngày), Khách 1, Thợ Test Hai, MỚI THU CỌC 50.000đ / 210.000đ (Admin "Hoàn thành chưa thu đủ"), CHƯA REVIEW (Khách 1 test Đánh giá ngay!)
        v_s_ts := ((v_today - 1) + TIME '16:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today - 1) + TIME '16:45') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-004', v_cust1_id, v_branch1_id, 'COMPLETED', 'Phạm Gia Huy', '0900000002', 'Thanh toán phần còn lại tại quầy', 120, v_now - INTERVAL '2 days', v_now - INTERVAL '2 days', v_e_ts)
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_fade, 1, v_barber2_id, 210000, 'Cắt tóc Fade', 'COMPLETED', v_now - INTERVAL '2 days', v_e_ts)
        RETURNING appointment_service_id INTO v_as_id;
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_fade, v_s_ts, v_e_ts, 'COMPLETED', v_now - INTERVAL '2 days', v_e_ts)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, note, created_at, updated_at)
        VALUES (v_asch_id, v_barber2_id, 'Cắt tóc Fade', v_s_ts, v_e_ts, 'COMPLETED', 'Hoàn thành đúng hẹn, chờ quầy thu phần còn lại.', v_now - INTERVAL '2 days', v_e_ts)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber2_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now - INTERVAL '2 days', v_e_ts);
        INSERT INTO barbershop.booking_hold (appointment_id, required_amount, created_at, expires_at, status, resolved_at)
        VALUES (v_appt_id, 50000, v_now - INTERVAL '2 days', v_now - INTERVAL '2 days' + INTERVAL '15 minutes', 'PAID', v_now - INTERVAL '2 days' + INTERVAL '5 minutes');
        INSERT INTO barbershop.payment (appointment_id, amount, method, type, status, transaction_reference, idempotency_key, paid_at, created_at, updated_at)
        VALUES (v_appt_id, 50000, 'BANK_TRANSFER', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-004', 'IDEMP-DEMO-004', v_now - INTERVAL '2 days', v_now - INTERVAL '2 days', v_now - INTERVAL '2 days')
        RETURNING payment_id INTO v_pay_id;
        INSERT INTO barbershop.payment_allocation (payment_id, appointment_service_id, amount) VALUES (v_pay_id, v_as_id, 50000);

        -- A5: COMPLETED (-1 ngày), Khách 3 (0938145188), Tuấn Khang, 150.000đ + 1 REFUND 30.000đ + 1 Review HIDDEN (để Admin test tab Đánh giá ẩn)
        v_s_ts := ((v_today - 1) + TIME '11:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today - 1) + TIME '11:45') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-005', COALESCE(v_cust3_id, v_cust1_id), v_branch1_id, 'COMPLETED', 'Dương Khởi Minh', '0938145188', 'Cắt gọn đi tiệc', 120, v_now - INTERVAL '2 days', v_now - INTERVAL '2 days', v_e_ts)
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_fade, 1, v_barber3_id, 150000, 'Cắt tóc Fade', 'COMPLETED', v_now - INTERVAL '2 days', v_e_ts)
        RETURNING appointment_service_id INTO v_as_id;
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_fade, v_s_ts, v_e_ts, 'COMPLETED', v_now - INTERVAL '2 days', v_e_ts)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, note, created_at, updated_at)
        VALUES (v_asch_id, v_barber3_id, 'Cắt tóc Fade', v_s_ts, v_e_ts, 'COMPLETED', 'Hoàn thành, hoàn lại 30k voucher khách mới.', v_now - INTERVAL '2 days', v_e_ts)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber3_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now - INTERVAL '2 days', v_e_ts);
        INSERT INTO barbershop.payment (appointment_id, amount, method, type, status, transaction_reference, idempotency_key, paid_at, created_at, updated_at)
        VALUES (v_appt_id, 150000, 'CASH', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-005', 'IDEMP-DEMO-005', v_e_ts, v_e_ts, v_e_ts)
        RETURNING payment_id INTO v_pay_id;
        INSERT INTO barbershop.payment_allocation (payment_id, appointment_service_id, amount) VALUES (v_pay_id, v_as_id, 150000);
        INSERT INTO barbershop.payment (appointment_id, original_payment_id, amount, method, type, status, transaction_reference, idempotency_key, paid_at, created_at, updated_at)
        VALUES (v_appt_id, v_pay_id, 30000, 'CASH', 'REFUND', 'SUCCEEDED', 'TX-DEMO-005-REF', 'IDEMP-DEMO-005-REF', v_e_ts + INTERVAL '30 minutes', v_e_ts + INTERVAL '30 minutes', v_e_ts + INTERVAL '30 minutes');
        INSERT INTO barbershop.review (appointment_detail_id, rating, comment, status, created_at, updated_at)
        VALUES (v_ad_id, 4, 'Cắt khá ổn, đợi hơi lâu 5 phút.', 'HIDDEN', v_e_ts + INTERVAL '1 hour', v_e_ts + INTERVAL '1 hour');

        -- A6: IN_PROGRESS HÔM NAY, Thợ Test Một (0900000004), Khách 1 -> Barber 1 vào Dashboard bấm "Hoàn thành công việc" được NGAY!
        v_s_ts := (v_today + TIME '09:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := (v_today + TIME '09:30') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-006', v_cust1_id, v_branch1_id, 'IN_PROGRESS', 'Phạm Gia Huy', '0900000002', 'Đang ngồi ghế cắt', 120, v_now - INTERVAL '1 day', v_now - INTERVAL '1 day', v_now)
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_pomp, 1, v_barber1_id, 140000, 'Tạo kiểu Pompadour', 'IN_PROGRESS', v_now - INTERVAL '1 day', v_now)
        RETURNING appointment_service_id INTO v_as_id;
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_pomp, v_s_ts, v_e_ts, 'IN_PROGRESS', v_now - INTERVAL '1 day', v_now)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, note, created_at, updated_at)
        VALUES (v_asch_id, v_barber1_id, 'Tạo kiểu Pompadour', v_s_ts, v_e_ts, 'IN_PROGRESS', 'Thợ đang thực hiện tạo kiểu.', v_now - INTERVAL '1 day', v_now)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber1_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now - INTERVAL '1 day', v_now);
        INSERT INTO barbershop.booking_hold (appointment_id, required_amount, created_at, expires_at, status, resolved_at)
        VALUES (v_appt_id, 50000, v_now - INTERVAL '1 day', v_now - INTERVAL '1 day' + INTERVAL '15 minutes', 'PAID', v_now - INTERVAL '1 day' + INTERVAL '2 minutes');

        -- A7: CONFIRMED HÔM NAY (giờ đã qua / đang hiệu lực 00:30-01:00 hôm nay), Thợ Test Hai (0900000005), Khách 2 -> Barber 2 bấm "Bắt đầu phục vụ" được NGAY bất kể mấy giờ!
        v_s_ts := (v_today + TIME '00:30') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := (v_today + TIME '01:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-007', v_cust2_id, v_branch1_id, 'CONFIRMED', 'Võ Quốc Bảo', '0900000003', 'Ca phục vụ tiêu chuẩn (Nguyễn Đức Minh)', 120, v_now - INTERVAL '1 day', v_now - INTERVAL '1 day', v_now)
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_basic, 1, v_barber2_id, 150000, 'Cắt tóc nam cơ bản', 'CONFIRMED', v_now - INTERVAL '1 day', v_now)
        RETURNING appointment_service_id INTO v_as_id;
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_basic, v_s_ts, v_e_ts, 'CONFIRMED', v_now - INTERVAL '1 day', v_now)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, note, created_at, updated_at)
        VALUES (v_asch_id, v_barber2_id, 'Cắt tóc nam cơ bản', v_s_ts, v_e_ts, 'CONFIRMED', 'Đã cọc, sẵn sàng phục vụ.', v_now - INTERVAL '1 day', v_now)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber2_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now - INTERVAL '1 day', v_now);
        INSERT INTO barbershop.booking_hold (appointment_id, required_amount, created_at, expires_at, status, resolved_at)
        VALUES (v_appt_id, 50000, v_now - INTERVAL '1 day', v_now - INTERVAL '1 day' + INTERVAL '15 minutes', 'PAID', v_now - INTERVAL '1 day' + INTERVAL '3 minutes');
        INSERT INTO barbershop.payment (appointment_id, amount, method, type, status, transaction_reference, idempotency_key, paid_at, created_at, updated_at)
        VALUES (v_appt_id, 50000, 'EWALLET', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-007', 'IDEMP-DEMO-007', v_now - INTERVAL '1 day', v_now - INTERVAL '1 day', v_now - INTERVAL '1 day')
        RETURNING payment_id INTO v_pay_id;
        INSERT INTO barbershop.payment_allocation (payment_id, appointment_service_id, amount) VALUES (v_pay_id, v_as_id, 50000);

        v_sample_sch_id := v_asch_id;

        -- A8: CONFIRMED HÔM NAY CHIỀU (15:00-15:45), Khách 1, Thợ Test Một -> Khách 1 xem Sắp tới / Đổi giờ / Tải .ics / Đặt lại
        v_s_ts := (v_today + TIME '15:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := (v_today + TIME '15:45') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-008', v_cust1_id, v_branch1_id, 'CONFIRMED', 'Phạm Gia Huy', '0900000002', 'Chiều ghé đúng giờ', 120, v_now, v_now, v_now)
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_fade, 1, v_barber1_id, 180000, 'Cắt tóc Fade', 'CONFIRMED', v_now, v_now)
        RETURNING appointment_service_id INTO v_as_id;
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_fade, v_s_ts, v_e_ts, 'CONFIRMED', v_now, v_now)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_asch_id, v_barber1_id, 'Cắt tóc Fade', v_s_ts, v_e_ts, 'CONFIRMED', v_now, v_now)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber1_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now, v_now);

        -- A9: PENDING (+1 ngày) với Booking Hold WAITING (expires_at +7 ngày để không bị cron auto-expire), Combo 2 chặng -> Admin test "Thu tiền cọc -> tự xác nhận giữ chỗ F19"
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-009', v_cust2_id, v_branch1_id, 'PENDING', 'Võ Quốc Bảo', '0900000003', 'Chờ thu cọc giữ chỗ 50.000đ', 120, v_now, v_now, v_now)
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_combo_vip, 1, v_barber2_id, 290000, 'Combo Gội - Cắt - Tạo Kiểu VIP', 'PENDING', v_now, v_now)
        RETURNING appointment_service_id INTO v_as_id;
        v_s_ts := ((v_today + 1) + TIME '15:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today + 1) + TIME '15:30') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_cvip_1, v_s_ts, v_e_ts, 'PENDING', v_now, v_now)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_asch_id, v_barber3_id, 'Gội xả & Tư vấn form tóc', v_s_ts, v_e_ts, 'PENDING', v_now, v_now)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber3_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now, v_now);

        v_s_ts := ((v_today + 1) + TIME '15:30') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today + 1) + TIME '16:15') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_cvip_2, v_s_ts, v_e_ts, 'PENDING', v_now, v_now)
        RETURNING appointment_schedule_id INTO v_asch_id2;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_asch_id2, v_barber2_id, 'Cắt Fade & Tạo kiểu hoàn thiện', v_s_ts, v_e_ts, 'PENDING', v_now, v_now)
        RETURNING appointment_detail_id INTO v_ad_id2;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber2_id, v_ad_id2, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now, v_now);

        INSERT INTO barbershop.booking_hold (appointment_id, required_amount, created_at, expires_at, status)
        VALUES (v_appt_id, 50000, v_now, v_now + INTERVAL '7 days', 'WAITING');

        -- A10: CANCELLED (+1 ngày), Khách 3 (0938145188) -> hiển thị tab Đã hủy & tỷ lệ hủy
        v_s_ts := ((v_today + 1) + TIME '11:00') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today + 1) + TIME '11:30') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, cancelled_at, cancellation_reason, created_at, updated_at)
        VALUES ('BK-DEMO-010', COALESCE(v_cust3_id, v_cust1_id), v_branch1_id, 'CANCELLED', 'Dương Khởi Minh', '0938145188', NULL, 120, v_now - INTERVAL '1 day', v_now - INTERVAL '6 hours', 'Thay đổi kế hoạch cá nhân', v_now - INTERVAL '1 day', v_now - INTERVAL '6 hours')
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_wash, 1, v_barber3_id, 60000, 'Gội đầu thư giãn', 'CANCELLED', v_now - INTERVAL '1 day', v_now - INTERVAL '6 hours')
        RETURNING appointment_service_id INTO v_as_id;
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_wash, v_s_ts, v_e_ts, 'CANCELLED', v_now - INTERVAL '1 day', v_now - INTERVAL '6 hours')
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_asch_id, v_barber3_id, 'Gội đầu thư giãn', v_s_ts, v_e_ts, 'CANCELLED', v_now - INTERVAL '1 day', v_now - INTERVAL '6 hours')
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber3_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'CANCELLED', v_now - INTERVAL '1 day', v_now - INTERVAL '6 hours');

        -- A11: CONFIRMED (+1 ngày) chi nhánh Quận 1, Lê Anh Tuấn, Khách 4
        v_s_ts := ((v_today + 1) + TIME '09:30') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        v_e_ts := ((v_today + 1) + TIME '10:15') AT TIME ZONE 'Asia/Ho_Chi_Minh';
        INSERT INTO barbershop.appointment (appointment_code, customer_id, branch_id, status, contact_name, contact_phone, note, cancel_notice_minutes, policy_accepted_at, created_at, updated_at)
        VALUES ('BK-DEMO-011', v_cust4_id, v_branch2_id, 'CONFIRMED', 'Nguyễn Hoàng Nam', '0900000008', 'Lịch chi nhánh Quận 1', 120, v_now, v_now, v_now)
        RETURNING appointment_id INTO v_appt_id;
        INSERT INTO barbershop.appointment_service (appointment_id, service_id, line_no, pricing_barber_id, agreed_price, service_name_snapshot, status, created_at, updated_at)
        VALUES (v_appt_id, v_svc_q1_cut, 1, v_barber4_id, 180000, 'Cắt tóc quý ông Quận 1', 'CONFIRMED', v_now, v_now)
        RETURNING appointment_service_id INTO v_as_id;
        INSERT INTO barbershop.appointment_schedule (appointment_service_id, service_stage_id, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_as_id, v_st_q1_cut, v_s_ts, v_e_ts, 'CONFIRMED', v_now, v_now)
        RETURNING appointment_schedule_id INTO v_asch_id;
        INSERT INTO barbershop.appointment_detail (appointment_schedule_id, barber_id, task_description, starts_at, ends_at, status, created_at, updated_at)
        VALUES (v_asch_id, v_barber4_id, 'Cắt tóc quý ông Quận 1', v_s_ts, v_e_ts, 'CONFIRMED', v_now, v_now)
        RETURNING appointment_detail_id INTO v_ad_id;
        INSERT INTO barbershop.barber_schedule (barber_id, appointment_detail_id, starts_at, ends_at, type, status, created_at, updated_at)
        VALUES (v_barber4_id, v_ad_id, v_s_ts, v_e_ts, 'BOOKING', 'ACTIVE', v_now, v_now);

        -- 9. Notifications (SENT / PENDING / FAILED / CANCELLED) cho trang Admin Notifications & Dashboard
        INSERT INTO barbershop.notification (appointment_schedule_id, channel, type, destination, payload, scheduled_at, sent_at, status, attempt_count, idempotency_key, provider_reference, last_error, created_at, updated_at)
        VALUES
            (v_sample_sch_id, 'EMAIL', 'CONFIRMATION', 'khach2.test@4m1w.local', '{"code":"BK-DEMO-007","message":"Lịch hẹn đã được xác nhận thành công."}', v_now - INTERVAL '1 day', v_now - INTERVAL '1 day', 'SENT', 1, 'NOTIF-DEMO-001', 'MAIL-OK-001', NULL, v_now - INTERVAL '1 day', v_now - INTERVAL '1 day'),
            (v_sample_sch_id, 'ZALO',  'BOOKED',       '0900000002',            '{"code":"BK-DEMO-008","message":"Bạn vừa đặt lịch cắt tóc tại 4M1W Thủ Đức."}', v_now - INTERVAL '2 hours', v_now - INTERVAL '2 hours', 'SENT', 1, 'NOTIF-DEMO-002', 'ZALO-OK-002', NULL, v_now - INTERVAL '2 hours', v_now - INTERVAL '2 hours'),
            (v_asch_id,       'SMS',   'REMINDER',     '0900000008',            '{"code":"BK-DEMO-011","message":"Nhắc lịch hẹn ngày mai 09:30 tại 4M1W Quận 1."}', v_now + INTERVAL '2 days', NULL, 'PENDING', 0, 'NOTIF-DEMO-003', NULL, NULL, v_now, v_now),
            (v_asch_id2,      'SMS',   'CONFIRMATION', '0900000003',            '{"code":"BK-DEMO-009","message":"Nhắc thanh toán cọc giữ chỗ BK-DEMO-009."}', v_now - INTERVAL '30 minutes', NULL, 'FAILED', 2, 'NOTIF-DEMO-004', NULL, 'Gateway timeout từ nhà mạng giả lập - có thể bấm Gửi lại.', v_now - INTERVAL '1 hour', v_now - INTERVAL '30 minutes'),
            (v_sample_sch_id, 'EMAIL', 'CANCELLED',    'hominhlanhat123@gmail.com', '{"code":"BK-DEMO-010","message":"Lịch hẹn BK-DEMO-010 đã được hủy."}', v_now - INTERVAL '5 hours', NULL, 'CANCELLED', 0, 'NOTIF-DEMO-005', NULL, NULL, v_now - INTERVAL '5 hours', v_now - INTERVAL '5 hours');
    END IF;

    -- 10. Articles + Article-Service mapping cho Customer Cẩm nang tóc & Admin Bài viết
    IF NOT EXISTS (SELECT 1 FROM barbershop.article) THEN
        INSERT INTO barbershop.article (admin_id, title, slug, summary, content, cover_image_url, status, published_at, created_at, updated_at)
        VALUES
            (v_admin_id, 'Chọn kiểu Fade phù hợp từng dáng khuôn mặt nam', 'chon-kieu-fade-phu-hop-tung-dang-khuon-mat',
             'Phân biệt Low Fade, Mid Fade và High Skin Fade để tôn đường nét khuôn mặt tròn, vuông hay dài.',
             E'Fade là kỹ thuật cắt chuyển tầng mượt mà từ sát chân tóc lên đỉnh đầu.\n\n1. Mặt tròn hoặc hơi đầy: Ưu tiên High Fade hoặc Mid Fade để tạo cảm giác khuôn mặt thon dài và sắc nét hơn.\n2. Mặt vuông góc cạnh: Low Fade giữ lại độ dày vừa phải hai bên thái dương giúp tổng thể hài hòa.\n3. Chăm sóc tại nhà: Sử dụng sáp matte clay lượng bằng hạt đậu và gội sạch bằng dầu gội dịu nhẹ sau 24 giờ.',
             '/img/work-skin-fade.jpg', 'PUBLISHED', v_now - INTERVAL '5 days', v_now - INTERVAL '5 days', v_now - INTERVAL '5 days')
        RETURNING article_id INTO v_art_id;
        INSERT INTO barbershop.article_service (article_id, service_id) VALUES (v_art_id, v_svc_fade) ON CONFLICT DO NOTHING;

        INSERT INTO barbershop.article (admin_id, title, slug, summary, content, cover_image_url, status, published_at, created_at, updated_at)
        VALUES
            (v_admin_id, 'Bí quyết giữ nếp Pompadour chuẩn quý ông cả ngày dài', 'bi-quyet-giu-nep-pompadour-chuan-quy-ong',
             'Hướng dẫn sấy tạo phồng chân tóc kết hợp pomade gốc nước cho mái tóc bóng mượt không bết dính.',
             E'Pompadour đòi hỏi độ phồng tự nhiên ở phần mái trước nhưng vẫn gọn gàng hai bên mai.\n\n- Bước 1: Gội sạch và lau ẩm tóc khoảng 70%, xịt một lớp pre-styling bảo vệ nhiệt.\n- Bước 2: Dùng lược tròn kết hợp máy sấy thổi ngược chân tóc từ trước ra sau.\n- Bước 3: Xoa đều pomade gốc nước trong lòng bàn tay rồi vuốt định hình, khóa nếp bằng luồng gió mát.',
             '/img/work-pompadour.jpg', 'PUBLISHED', v_now - INTERVAL '3 days', v_now - INTERVAL '3 days', v_now - INTERVAL '3 days')
        RETURNING article_id INTO v_art_id;
        INSERT INTO barbershop.article_service (article_id, service_id) VALUES (v_art_id, v_svc_pomp), (v_art_id, v_svc_combo_vip) ON CONFLICT DO NOTHING;

        INSERT INTO barbershop.article (admin_id, title, slug, summary, content, cover_image_url, status, published_at, created_at, updated_at)
        VALUES
            (v_admin_id, 'Chăm sóc tóc uốn nhuộm luôn bóng khỏe không khô xơ', 'cham-soc-toc-uon-nhuom-khong-kho-xo',
             'Quy tắc vàng trong 48 giờ đầu sau khi uốn hoặc nhuộm khói để giữ màu bền và lọn tóc vào nếp.',
             E'Sau quy trình xử lý hóa chất, biểu bì tóc cần thời gian ổn định cấu trúc.\n\n1. Không gội đầu bằng nước quá nóng trong 48 giờ đầu sau nhuộm/uốn.\n2. Bổ sung dầu xả dưỡng ẩm hoặc hấp phục hồi keratin định kỳ 2 tuần/lần.\n3. Khi đi nắng nên đội mũ thoáng khí để hạn chế tia UV làm phai tông màu khói.',
             '/img/work-dye-fashion.jpg', 'PUBLISHED', v_now - INTERVAL '1 day', v_now - INTERVAL '1 day', v_now - INTERVAL '1 day')
        RETURNING article_id INTO v_art_id;
        INSERT INTO barbershop.article_service (article_id, service_id) VALUES (v_art_id, v_svc_combo_dye), (v_art_id, v_svc_wash) ON CONFLICT DO NOTHING;

        INSERT INTO barbershop.article (admin_id, title, slug, summary, content, cover_image_url, status, published_at, created_at, updated_at)
        VALUES
            (v_admin_id, 'Textured Crop — Kiểu tóc tối giản cho ngày bận rộn (Bản nháp)', 'textured-crop-toi-gian-ban-nhap',
             'Bài viết nháp để Admin kiểm thử thao tác chỉnh sửa và xuất bản trong mục Bài viết.',
             E'Nội dung bản nháp đang hoàn thiện hình ảnh trước khi xuất bản ra trang Cẩm nang tóc của khách hàng.',
             '/img/work-textured-crop.jpg', 'DRAFT', NULL, v_now, v_now)
        RETURNING article_id INTO v_art_id;
        INSERT INTO barbershop.article_service (article_id, service_id) VALUES (v_art_id, v_svc_basic) ON CONFLICT DO NOTHING;
    END IF;
    -- 11. Chuẩn hóa tên tài khoản & tên liên hệ lịch hẹn mẫu sang tên tiếng Việt tự nhiên
    UPDATE barbershop.account SET full_name = 'Nguyễn Minh Quân', updated_at = v_now WHERE phone = '0900000001' AND full_name = 'Quản trị Test';
    UPDATE barbershop.account SET full_name = 'Phạm Gia Huy', updated_at = v_now WHERE phone = '0900000002' AND full_name = 'Khách Test Một';
    UPDATE barbershop.account SET full_name = 'Võ Quốc Bảo', updated_at = v_now WHERE phone = '0900000003' AND full_name = 'Khách Test Hai';
    UPDATE barbershop.account SET full_name = 'Hoàng Minh Khôi', updated_at = v_now WHERE phone = '0900000004' AND full_name = 'Thợ Test Một';
    UPDATE barbershop.account SET full_name = 'Nguyễn Đức Minh', updated_at = v_now WHERE phone = '0900000005' AND full_name = 'Thợ Test Hai';
    UPDATE barbershop.account SET full_name = 'Dương Khởi Minh', updated_at = v_now WHERE phone = '0938145188' AND full_name = 'Duong Khoi Minh';

    UPDATE barbershop.appointment SET contact_name = 'Phạm Gia Huy', updated_at = v_now WHERE contact_phone = '0900000002' AND contact_name = 'Khách Test Một';
    UPDATE barbershop.appointment SET contact_name = 'Võ Quốc Bảo', updated_at = v_now WHERE contact_phone = '0900000003' AND contact_name = 'Khách Test Hai';
    UPDATE barbershop.appointment SET contact_name = 'Dương Khởi Minh', updated_at = v_now WHERE contact_phone = '0938145188' AND contact_name = 'Duong Khoi Minh';
END $$;

COMMIT;
