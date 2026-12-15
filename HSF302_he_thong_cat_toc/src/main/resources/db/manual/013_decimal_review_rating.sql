-- TV5. Apply manually on PostgreSQL/Supabase after 012.
-- Converts review.rating to NUMERIC(2,1) with 0.5-star steps and adds badge_rule.commission_bonus_percent.
BEGIN;

DO $$
DECLARE
    v_constraint RECORD;
BEGIN
    FOR v_constraint IN
        SELECT c.conname
        FROM pg_constraint c
        JOIN pg_class t ON t.oid = c.conrelid
        JOIN pg_namespace n ON n.oid = t.relnamespace
        JOIN pg_attribute a ON a.attrelid = t.oid AND a.attnum = ANY (c.conkey)
        WHERE n.nspname = 'barbershop'
          AND t.relname = 'review'
          AND a.attname = 'rating'
          AND c.contype = 'c'
    LOOP
        EXECUTE format('ALTER TABLE barbershop.review DROP CONSTRAINT IF EXISTS %I', v_constraint.conname);
    END LOOP;
END $$;

ALTER TABLE barbershop.review
    ALTER COLUMN rating TYPE NUMERIC(2, 1) USING rating::NUMERIC(2, 1);

ALTER TABLE barbershop.review
    ADD CONSTRAINT ck_review_rating_half_step
        CHECK (rating >= 1.0 AND rating <= 5.0 AND (rating * 2) = FLOOR(rating * 2));

ALTER TABLE barbershop.badge_rule
    ADD COLUMN IF NOT EXISTS commission_bonus_percent NUMERIC(5, 2) NOT NULL DEFAULT 0;

ALTER TABLE barbershop.badge_rule
    DROP CONSTRAINT IF EXISTS ck_badge_rule_commission_bonus_percent;

ALTER TABLE barbershop.badge_rule
    ADD CONSTRAINT ck_badge_rule_commission_bonus_percent
        CHECK (commission_bonus_percent BETWEEN 0 AND 100);

COMMIT;
