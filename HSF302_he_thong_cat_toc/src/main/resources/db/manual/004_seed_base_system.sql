-- PostgreSQL / Supabase: seed configuration and catalog only, on the existing application schema.
-- Prerequisites: existing core schema + manual migrations 001 and 003.
-- Sample address, contact details and prices; replace them before using real shop information.
-- No customer/barber, appointment, booking hold, payment, review, notification or staff roster is inserted.
-- Re-running does not reset passwords, change configured hours/prices, or delete existing data.
BEGIN;
SELECT pg_advisory_xact_lock(hashtext('barbershop_seed_base_system_v1'));

DO $$
DECLARE
    v_table TEXT;
    v_branch_id BIGINT;
    v_account_id BIGINT;
    v_category_id BIGINT;
    v_service_id BIGINT;
    v_today DATE := (CURRENT_TIMESTAMP AT TIME ZONE 'Asia/Ho_Chi_Minh')::DATE;
    v_item RECORD;
BEGIN
    FOREACH v_table IN ARRAY ARRAY['branch','branch_opening_hour','booking_hold','account','admin',
        'barber','customer','service_category','barber_level','specialty','customer_tier','service','service_stage']
    LOOP
        IF to_regclass('barbershop.' || v_table) IS NULL THEN
            RAISE EXCEPTION 'Missing table barbershop.%. Install the core schema and migrations 001, 003 first.', v_table;
        END IF;
    END LOOP;

    -- Refuse to add a second branch or delete/rename the user's existing branches.
    IF EXISTS (SELECT 1 FROM barbershop.branch WHERE name <> '4M1W Thủ Đức')
       OR (SELECT count(*) FROM barbershop.branch) > 1 THEN
        RAISE EXCEPTION 'Existing branches differ from this seed. No data changed. Use an empty development schema, or adapt the branch selection in this script.';
    END IF;
    SELECT branch_id INTO v_branch_id FROM barbershop.branch WHERE name = '4M1W Thủ Đức';
    IF v_branch_id IS NULL THEN
        INSERT INTO barbershop.branch(name,address,phone,email,timezone,cancellation_notice_minutes,status,created_at,updated_at)
        VALUES ('4M1W Thủ Đức','123 Võ Văn Ngân, Thủ Đức, TP. Hồ Chí Minh','0900000099',
                'contact@4m1w.example','Asia/Ho_Chi_Minh',120,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
        RETURNING branch_id INTO v_branch_id;
    END IF;

    -- Only initialize opening hours when this branch has no recurring configuration yet.
    IF NOT EXISTS (SELECT 1 FROM barbershop.branch_opening_hour WHERE branch_id=v_branch_id) THEN
        INSERT INTO barbershop.branch_opening_hour
            (branch_id,day_of_week,opens_at,closes_at,effective_from,status,created_at)
        SELECT v_branch_id,day_number,TIME '08:00',TIME '20:00',v_today,'ACTIVE',CURRENT_TIMESTAMP
        FROM generate_series(1,7) AS days(day_number);
    END IF;

    -- Bootstrap exactly one Admin only if the system has none. No customer/barber account is created.
    IF NOT EXISTS (SELECT 1 FROM barbershop.admin) THEN
        SELECT account_id INTO v_account_id FROM barbershop.account WHERE phone='0900000001';
        IF v_account_id IS NOT NULL AND (
            EXISTS (SELECT 1 FROM barbershop.customer WHERE customer_id=v_account_id)
            OR EXISTS (SELECT 1 FROM barbershop.barber WHERE barber_id=v_account_id)) THEN
            RAISE EXCEPTION '0900000001 belongs to a Customer/Barber. Choose a different bootstrap Admin phone.';
        END IF;
        IF v_account_id IS NULL THEN
            -- Password Test@123, BCrypt hash used by the project's existing account seed.
            INSERT INTO barbershop.account(phone,password_hash,full_name,email,status,created_at,updated_at)
            VALUES ('0900000001','$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC',
                    'Quản trị hệ thống','admin@4m1w.example','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
            RETURNING account_id INTO v_account_id;
        END IF;
        INSERT INTO barbershop.admin(admin_id,created_at,updated_at)
        VALUES (v_account_id,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
    END IF;

    INSERT INTO barbershop.service_category(name,description,status,created_at,updated_at)
    SELECT s.name,s.description,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP
    FROM (VALUES ('Cắt tóc','Dịch vụ cắt và tạo kiểu tóc'),('Chăm sóc tóc','Gội đầu và chăm sóc tóc'),
                 ('Tạo kiểu','Uốn, nhuộm và tạo kiểu')) AS s(name,description)
    WHERE NOT EXISTS (SELECT 1 FROM barbershop.service_category c WHERE lower(c.name)=lower(s.name));

    INSERT INTO barbershop.barber_level(name,description,rank_order,status,created_at,updated_at)
    SELECT s.name,s.description,s.rank_order,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP
    FROM (VALUES ('Standard','Cấp bậc cơ bản',1),('Senior','Cấp bậc nâng cao',2),('Master','Cấp bậc chuyên gia',3)) AS s(name,description,rank_order)
    WHERE NOT EXISTS (SELECT 1 FROM barbershop.barber_level b WHERE lower(b.name)=lower(s.name));

    INSERT INTO barbershop.specialty(name,description,status,created_at,updated_at)
    SELECT s.name,s.description,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP
    FROM (VALUES ('Cắt tóc nam','Cắt và tạo kiểu tóc nam'),('Chăm sóc tóc','Gội và chăm sóc tóc'),
                 ('Uốn và nhuộm','Kỹ thuật uốn, nhuộm tóc')) AS s(name,description)
    WHERE NOT EXISTS (SELECT 1 FROM barbershop.specialty x WHERE lower(x.name)=lower(s.name));

    -- Tier definitions only: these do not create any Customer.
    INSERT INTO barbershop.customer_tier(name,description,status,created_at,updated_at)
    SELECT s.name,s.description,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP
    FROM (VALUES ('Khách mới','Hạng khách cơ bản'),('Thân thiết','Hạng khách thân thiết'),('VIP Gold','Hạng khách VIP')) AS s(name,description)
    WHERE NOT EXISTS (SELECT 1 FROM barbershop.customer_tier x WHERE lower(x.name)=lower(s.name));

    -- Catalog prices/durations are sample configuration, not payment/deposit rules.
    FOR v_item IN SELECT * FROM (VALUES
        ('Cắt tóc nam cơ bản','Cắt tóc','Cắt và tạo kiểu tóc nam',100000,30,'/img/work-textured-crop.jpg'),
        ('Cắt tóc Fade','Cắt tóc','Cắt Fade và hoàn thiện kiểu tóc',150000,45,'/img/work-skin-fade.jpg'),
        ('Gội đầu thư giãn','Chăm sóc tóc','Gội đầu và massage da đầu',60000,30,NULL),
        ('Tạo kiểu Pompadour','Tạo kiểu','Tạo kiểu Pompadour',120000,30,'/img/work-pompadour.jpg')
    ) AS s(name,category_name,description,price,duration_minutes,image_url)
    LOOP
        SELECT service_category_id INTO v_category_id FROM barbershop.service_category
        WHERE lower(name)=lower(v_item.category_name) ORDER BY service_category_id LIMIT 1;
        SELECT service_id INTO v_service_id FROM barbershop.service
        WHERE branch_id=v_branch_id AND name=v_item.name ORDER BY service_id LIMIT 1;
        IF v_service_id IS NULL THEN
            INSERT INTO barbershop.service(branch_id,service_category_id,name,description,base_price,image_url,is_combo,status,created_at,updated_at)
            VALUES (v_branch_id,v_category_id,v_item.name,v_item.description,v_item.price,v_item.image_url,false,'ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
            RETURNING service_id INTO v_service_id;
            INSERT INTO barbershop.service_stage(service_id,name,description,sequence_order,estimated_duration_minutes,
                minimum_gap_minutes,is_required,created_at,updated_at)
            VALUES (v_service_id,v_item.name,v_item.description,1,v_item.duration_minutes,0,true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
        END IF;
    END LOOP;
END $$;
COMMIT;

-- Read-only summary after a successful seed.
SELECT branch_id,name,address,timezone,status FROM barbershop.branch;
SELECT day_of_week,opens_at,closes_at,effective_from FROM barbershop.branch_opening_hour ORDER BY day_of_week;
SELECT s.name,s.base_price,st.estimated_duration_minutes
FROM barbershop.service s JOIN barbershop.service_stage st ON st.service_id=s.service_id ORDER BY s.service_id,st.sequence_order;
