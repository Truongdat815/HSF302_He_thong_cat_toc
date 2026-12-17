-- TV5. Apply manually on PostgreSQL/Supabase after 016-018.
-- NULL means no monthly review bonus tiers are configured (0%).
BEGIN;

ALTER TABLE barbershop.branch
    ADD COLUMN IF NOT EXISTS payroll_review_tiers JSONB;

COMMIT;
