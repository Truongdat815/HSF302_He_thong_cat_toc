-- Build provisional historical balances only. OPEN uses live data, CLOSED is never rewritten.
BEGIN ISOLATION LEVEL REPEATABLE READ;
SET LOCAL lock_timeout = '5s';
SET LOCAL search_path = pg_catalog, barbershop;
SET LOCAL row_security = off;
LOCK TABLE barbershop.payroll_period IN SHARE ROW EXCLUSIVE MODE;
DO $check$
BEGIN
    IF EXISTS (SELECT 1 FROM barbershop.barber_commission WHERE payroll_period_id IS NULL)
       OR EXISTS (SELECT 1 FROM barbershop.barber_commission_payout WHERE payroll_disbursement_id IS NULL)
       OR EXISTS (SELECT 1 FROM barbershop.payroll_period WHERE status = 'CLOSED')
       OR EXISTS (SELECT 1 FROM barbershop.payroll_adjustment) THEN
        RAISE EXCEPTION 'Expected a fresh 017 import without live adjustments or closed periods.';
    END IF;
END
$check$;

-- Mirror historical PayrollServiceImpl: one representative per combo/worker,
-- preserve per-stage rounding on old records and keep pending credits unpayable.
CREATE TEMP TABLE migration_basis ON COMMIT DROP AS
WITH stages AS (
    SELECT s.appointment_service_id, count(*) AS n,
           sum(s.commission_base_amount) FILTER (WHERE a.status <> 'CANCELLED' OR s.status = 'COMPLETED') AS total,
           bool_or(s.commission_base_amount IS NULL AND (a.status <> 'CANCELLED' OR s.status = 'COMPLETED')) AS missing
    FROM barbershop.appointment_schedule s
    JOIN barbershop.appointment_service l USING (appointment_service_id)
    JOIN barbershop.appointment a ON a.appointment_id = l.appointment_id
    GROUP BY s.appointment_service_id
), ranked AS (
    SELECT c.*, row_number() OVER (PARTITION BY appointment_service_id, barber_id, is_combo_snapshot
                                    ORDER BY earned_at, barber_commission_id) AS seq
    FROM barbershop.barber_commission c
)
SELECT a.branch_id, c.barber_id, c.barber_commission_id, l.appointment_service_id, c.earned_at,
       l.agreed_price AS price, c.commission_percent AS rate,
       CASE WHEN c.is_combo_snapshot OR g.n = 1 THEN l.agreed_price
            WHEN NOT g.missing THEN s.commission_base_amount END AS part,
       CASE WHEN c.is_combo_snapshot OR g.n = 1 THEN l.agreed_price
            ELSE greatest(l.agreed_price, g.total) END AS denominator
FROM ranked c JOIN barbershop.appointment_service l USING (appointment_service_id)
JOIN barbershop.appointment a ON a.appointment_id = l.appointment_id
JOIN barbershop.appointment_detail d USING (appointment_detail_id)
JOIN barbershop.appointment_schedule s ON s.appointment_schedule_id = d.appointment_schedule_id
  AND s.appointment_service_id = l.appointment_service_id
JOIN stages g ON g.appointment_service_id = l.appointment_service_id
WHERE c.is_combo_snapshot IS NOT TRUE OR c.seq = 1;

DO $check$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_temp.migration_basis WHERE rate NOT BETWEEN 0 AND 100 OR price < 0
              OR part < 0 OR part > denominator OR (part IS NULL AND rate IS NOT NULL))
       OR EXISTS (SELECT 1 FROM barbershop.barber_commission c WHERE NOT EXISTS
             (SELECT 1 FROM barbershop.appointment_detail d JOIN barbershop.appointment_schedule s USING (appointment_schedule_id)
              WHERE d.appointment_detail_id = c.appointment_detail_id AND s.appointment_service_id = c.appointment_service_id)) THEN
        RAISE EXCEPTION 'Review stage allocations, historical rates or broken appointment links.';
    END IF;
END
$check$;

CREATE TEMP TABLE migration_balances ON COMMIT DROP AS
WITH cash AS (
    SELECT b.barber_commission_id, greatest(p.paid_at, b.earned_at) AS event_at,
           CASE WHEN p.paid_at <= b.earned_at THEN 0 ELSE p.payment_id END AS seq,
           sum(CASE WHEN p.type = 'REFUND' THEN -pa.amount ELSE pa.amount END) AS delta
    FROM pg_temp.migration_basis b JOIN barbershop.payment_allocation pa USING (appointment_service_id)
    JOIN barbershop.payment p USING (payment_id)
    WHERE p.status = 'SUCCEEDED' AND p.type IN ('COLLECTION','REFUND') AND b.rate IS NOT NULL
    GROUP BY 1,2,3
), running AS (
    SELECT b.*, c.event_at, c.seq, sum(c.delta) OVER (PARTITION BY c.barber_commission_id ORDER BY c.event_at,c.seq) AS net
    FROM cash c JOIN pg_temp.migration_basis b USING (barber_commission_id)
), cleared AS (
    SELECT *, coalesce(div(greatest(0,least(net,price)) * part * rate, nullif(denominator * 100,0)),0) AS due
    FROM running
), events AS (
    SELECT branch_id, barber_id, event_at, 0 AS gross,
           due - lag(due,1,0) OVER (PARTITION BY barber_commission_id ORDER BY event_at,seq) AS change, 0 AS paid
    FROM cleared
    UNION ALL
    SELECT branch_id, barber_id, earned_at, coalesce(div(price * part * rate, nullif(denominator * 100,0)),0), 0, 0
    FROM pg_temp.migration_basis
    UNION ALL
    SELECT branch_id, barber_id, paid_at, 0, 0, amount FROM barbershop.payroll_disbursement
), workers AS (
    SELECT branch_id, barber_id, min(event_at) AS first_event FROM events GROUP BY 1,2
), periods AS (
    SELECT p.branch_id, p.payroll_period_id, p.starts_at, w.barber_id, coalesce(sum(e.gross),0) AS gross,
           sum(greatest(e.change,0)) AS increased, sum(greatest(-e.change,0)) AS reduced, coalesce(sum(e.paid),0) AS paid
    FROM barbershop.payroll_period p JOIN workers w ON w.branch_id = p.branch_id AND w.first_event < p.ends_at
    LEFT JOIN events e ON e.branch_id = p.branch_id AND e.barber_id = w.barber_id
                      AND e.event_at >= p.starts_at AND e.event_at < p.ends_at
    WHERE p.status = 'IMPORTED' GROUP BY 1,2,3,4
)
SELECT *, coalesce(sum(increased - reduced - paid) OVER (PARTITION BY branch_id, barber_id ORDER BY starts_at
        ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING),0) AS opening FROM periods;

INSERT INTO barbershop.barber_payroll(payroll_period_id, barber_id, opening_balance, gross_earned,
                                     eligible_increase, refund_reduction, paid, closing_balance)
SELECT payroll_period_id, barber_id, opening, gross, increased, reduced, paid, opening + increased - reduced - paid
FROM pg_temp.migration_balances ON CONFLICT (payroll_period_id, barber_id) DO NOTHING;
DO $verify$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_temp.migration_balances m JOIN barbershop.barber_payroll b USING (payroll_period_id,barber_id)
               WHERE (m.opening,m.gross,m.increased,m.reduced,m.paid) IS DISTINCT FROM
                     (b.opening_balance,b.gross_earned,b.eligible_increase,b.refund_reduction,b.paid)) THEN
        RAISE EXCEPTION 'Existing balances differ from replay. Reconcile before continuing.';
    END IF;
END
$verify$;
COMMIT;
