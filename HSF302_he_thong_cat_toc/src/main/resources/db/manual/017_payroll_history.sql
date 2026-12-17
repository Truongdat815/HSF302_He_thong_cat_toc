-- Run after 016 with application writes stopped. No reset, no seed.
BEGIN ISOLATION LEVEL REPEATABLE READ;
SET LOCAL lock_timeout = '5s';
SET LOCAL search_path = pg_catalog, barbershop;
SET LOCAL row_security = off;
LOCK TABLE barbershop.payroll_period IN SHARE ROW EXCLUSIVE MODE;

CREATE TEMP TABLE migration_credit ON COMMIT DROP AS
SELECT c.barber_commission_id, c.barber_id, a.branch_id, c.earned_at
FROM barbershop.barber_commission c
JOIN barbershop.appointment_service s USING (appointment_service_id)
JOIN barbershop.appointment a USING (appointment_id);

CREATE TEMP TABLE migration_payout ON COMMIT DROP AS
SELECT c.branch_id, c.barber_id, p.reference, p.admin_id, p.paid_at, sum(p.amount) AS amount
FROM barbershop.barber_commission_payout p
JOIN pg_temp.migration_credit c USING (barber_commission_id)
GROUP BY c.branch_id, c.barber_id, p.reference, p.admin_id, p.paid_at;

DO $check$
BEGIN
    IF EXISTS (SELECT 1 FROM barbershop.payroll_period WHERE status = 'CLOSED' OR
               (status = 'OPEN' AND NOT (now() >= starts_at AND now() < ends_at)))
       OR EXISTS (SELECT 1 FROM barbershop.branch WHERE payroll_closing_day <> 25
                  OR payroll_next_closing_day IS NOT NULL) THEN
        RAISE EXCEPTION 'Initial migration only. Periods already changed or closing day is not 25.';
    END IF;
    IF EXISTS (SELECT 1 FROM pg_temp.migration_payout GROUP BY branch_id, barber_id, reference
               HAVING count(*) > 1 OR btrim(reference) = '') THEN
        RAISE EXCEPTION 'Ambiguous payout references. Reconcile timestamps, admins and references first.';
    END IF;
    IF EXISTS (SELECT 1 FROM barbershop.payment p JOIN barbershop.payment_allocation pa USING (payment_id)
               WHERE p.status = 'SUCCEEDED' AND p.type IN ('COLLECTION','REFUND')
               AND (p.paid_at IS NULL OR p.paid_at > now() OR pa.amount < 0)) THEN
        RAISE EXCEPTION 'Check missing or future paid_at and negative allocations.';
    END IF;
    IF EXISTS (SELECT 1 FROM pg_temp.migration_credit WHERE earned_at > now())
       OR EXISTS (SELECT 1 FROM pg_temp.migration_payout WHERE paid_at > now()) THEN
        RAISE EXCEPTION 'Unexpected future commission or payout.';
    END IF;
END
$check$;

-- A date on the 26th belongs to the next payroll month, in branch local time.
WITH dates AS (
    SELECT branch_id, earned_at AS instant FROM pg_temp.migration_credit
    UNION ALL SELECT branch_id, paid_at FROM pg_temp.migration_payout
    UNION ALL SELECT branch_id, now() FROM barbershop.branch
), bounds AS (
    SELECT b.branch_id, b.timezone,
           date_trunc('month', min(d.instant) AT TIME ZONE b.timezone - interval '25 days') AS first_start,
           date_trunc('month', now() AT TIME ZONE b.timezone - interval '25 days') AS last_start
    FROM barbershop.branch b JOIN dates d USING (branch_id)
    GROUP BY b.branch_id, b.timezone
)
INSERT INTO barbershop.payroll_period(branch_id, payroll_month, starts_at, ends_at, timezone, closing_day, status)
SELECT branch_id, (m + interval '1 month')::date,
       (m + interval '25 days') AT TIME ZONE timezone,
       (m + interval '1 month 25 days') AT TIME ZONE timezone, timezone, 25,
       CASE WHEN m = last_start THEN 'OPEN' ELSE 'IMPORTED' END
FROM bounds CROSS JOIN LATERAL generate_series(first_start, last_start, interval '1 month') AS g(m)
ON CONFLICT (branch_id, payroll_month) DO NOTHING;

UPDATE barbershop.barber_commission c SET payroll_period_id = p.payroll_period_id
FROM pg_temp.migration_credit x JOIN barbershop.payroll_period p
  ON p.branch_id = x.branch_id AND x.earned_at >= p.starts_at AND x.earned_at < p.ends_at
WHERE c.barber_commission_id = x.barber_commission_id AND c.payroll_period_id IS NULL;

INSERT INTO barbershop.payroll_disbursement(branch_id, barber_id, reference, admin_id, paid_at, amount)
SELECT branch_id, barber_id, reference, admin_id, paid_at, amount FROM pg_temp.migration_payout
ON CONFLICT (branch_id, barber_id, reference) DO NOTHING;

UPDATE barbershop.barber_commission_payout p SET payroll_disbursement_id = d.payroll_disbursement_id
FROM pg_temp.migration_credit x JOIN barbershop.payroll_disbursement d
  ON d.branch_id = x.branch_id AND d.barber_id = x.barber_id
WHERE p.barber_commission_id = x.barber_commission_id AND p.reference = d.reference
  AND p.paid_at = d.paid_at AND p.admin_id = d.admin_id AND p.payroll_disbursement_id IS NULL;

DO $verify$
BEGIN
    IF EXISTS (SELECT 1 FROM barbershop.barber_commission WHERE payroll_period_id IS NULL)
       OR EXISTS (SELECT 1 FROM barbershop.barber_commission_payout WHERE payroll_disbursement_id IS NULL)
       OR EXISTS (SELECT 1 FROM barbershop.payroll_disbursement d
                  WHERE amount IS DISTINCT FROM (SELECT sum(p.amount) FROM barbershop.barber_commission_payout p
                         WHERE p.payroll_disbursement_id = d.payroll_disbursement_id)) THEN
        RAISE EXCEPTION 'Incomplete historical mapping or payout mismatch. Rolling back 017.';
    END IF;
END
$verify$;
COMMIT;
