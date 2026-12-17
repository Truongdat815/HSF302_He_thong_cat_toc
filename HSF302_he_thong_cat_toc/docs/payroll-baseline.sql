-- Read-only control totals for comparing the SAME database before/after migration.
-- Not a payroll calculation. Deliberately includes legacy and pending credits.
WITH credits AS (
    SELECT a.branch_id, c.barber_id, count(*) AS credits,
           count(*) FILTER (WHERE c.commission_percent IS NULL) AS pending,
           count(*) FILTER (WHERE c.is_combo_snapshot IS NULL) AS legacy,
           count(*) FILTER (WHERE b.branch_id IS DISTINCT FROM a.branch_id) AS moved,
           min(c.earned_at) AS first_credit
    FROM barbershop.barber_commission c
    JOIN barbershop.appointment_service s USING (appointment_service_id)
    JOIN barbershop.appointment a USING (appointment_id)
    JOIN barbershop.barber b ON b.barber_id = c.barber_id
    GROUP BY a.branch_id, c.barber_id
), payouts AS (
    SELECT a.branch_id, c.barber_id, count(*) AS allocations, sum(p.amount) AS paid
    FROM barbershop.barber_commission_payout p
    JOIN barbershop.barber_commission c USING (barber_commission_id)
    JOIN barbershop.appointment_service s USING (appointment_service_id)
    JOIN barbershop.appointment a USING (appointment_id)
    GROUP BY a.branch_id, c.barber_id
), cash AS (
    SELECT a.branch_id, sum(pa.amount) FILTER (WHERE p.type = 'COLLECTION') AS collected,
           sum(pa.amount) FILTER (WHERE p.type = 'REFUND') AS refunded,
           count(*) FILTER (WHERE p.paid_at IS NULL) AS undated_allocations
    FROM barbershop.payment_allocation pa
    JOIN barbershop.payment p USING (payment_id)
    JOIN barbershop.appointment_service s ON s.appointment_service_id = pa.appointment_service_id
    JOIN barbershop.appointment a ON a.appointment_id = s.appointment_id
    WHERE p.status = 'SUCCEEDED' AND p.type IN ('COLLECTION', 'REFUND')
    GROUP BY a.branch_id
)
SELECT 'BARBER' AS scope, c.*, coalesce(p.allocations, 0) AS payout_rows, coalesce(p.paid, 0) AS paid,
       NULL::numeric AS collected, NULL::numeric AS refunded, NULL::bigint AS undated_allocations
FROM credits c LEFT JOIN payouts p USING (branch_id, barber_id)
UNION ALL
SELECT 'BRANCH', b.branch_id, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
       coalesce(k.collected, 0), coalesce(k.refunded, 0), coalesce(k.undated_allocations, 0)
FROM barbershop.branch b LEFT JOIN cash k USING (branch_id)
ORDER BY branch_id, scope, barber_id;
