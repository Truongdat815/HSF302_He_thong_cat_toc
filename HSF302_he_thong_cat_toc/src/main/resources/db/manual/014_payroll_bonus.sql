-- TV3. Apply manually after 010, on a database with the existing payroll tables.
BEGIN;

ALTER TABLE barbershop.barber_pay_rate
    ADD COLUMN IF NOT EXISTS effective_to DATE,
    DROP CONSTRAINT IF EXISTS ck_barber_pay_rate_percent;
ALTER TABLE barbershop.barber_pay_rate
    ADD CONSTRAINT ck_barber_pay_rate_percent CHECK (commission_percent BETWEEN 0 AND 100);

-- NULL uses the default tiers. An explicit [] disables all shift bonuses.
ALTER TABLE barbershop.branch ADD COLUMN IF NOT EXISTS payroll_shift_tiers JSONB;

-- A NULL combo marker identifies a historical credit. Never backfill it.
ALTER TABLE barbershop.barber_commission
    ADD COLUMN IF NOT EXISTS is_combo_snapshot BOOLEAN,
    ADD COLUMN IF NOT EXISTS base_percent NUMERIC(5,2) CHECK (base_percent BETWEEN 0 AND 100),
    ADD COLUMN IF NOT EXISTS shift_percent NUMERIC(5,2) CHECK (shift_percent BETWEEN 0 AND 100),
    ADD COLUMN IF NOT EXISTS badge_percent NUMERIC(5,2) CHECK (badge_percent BETWEEN 0 AND 100),
    ADD COLUMN IF NOT EXISTS level_percent NUMERIC(5,2) CHECK (level_percent BETWEEN 0 AND 100);

COMMIT;
