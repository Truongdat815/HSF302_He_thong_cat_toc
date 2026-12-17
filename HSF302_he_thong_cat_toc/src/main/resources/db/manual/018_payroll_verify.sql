-- Read only. For the initial cutover, before starting the new application.
WITH periods AS (
    SELECT p.*, lag(ends_at) OVER (PARTITION BY branch_id ORDER BY payroll_month) AS prior_end
    FROM barbershop.payroll_period p
), ledger AS (
    SELECT b.*, p.branch_id, p.payroll_month, p.starts_at, p.ends_at,
           lag(b.closing_balance,1,0) OVER (PARTITION BY p.branch_id,b.barber_id ORDER BY p.payroll_month) AS prior
    FROM barbershop.barber_payroll b JOIN periods p USING (payroll_period_id)
), checks AS (
    SELECT 'ERROR' AS severity, 'missing_or_stale_open_period' AS item, count(*) AS n
    FROM barbershop.branch b WHERE NOT EXISTS (SELECT 1 FROM periods p WHERE p.branch_id = b.branch_id
        AND p.status = 'OPEN' AND now() >= p.starts_at AND now() < p.ends_at)
    UNION ALL SELECT 'ERROR','period_gap_or_overlap',count(*) FROM periods WHERE prior_end <> starts_at
    UNION ALL SELECT 'ERROR','credit_not_in_origin_period',count(*)
    FROM barbershop.barber_commission c JOIN barbershop.appointment_service s USING (appointment_service_id)
    JOIN barbershop.appointment a USING (appointment_id)
    LEFT JOIN periods p ON p.payroll_period_id = c.payroll_period_id
    WHERE p.branch_id IS DISTINCT FROM a.branch_id OR c.earned_at < p.starts_at OR c.earned_at >= p.ends_at
    UNION ALL SELECT 'ERROR','payout_link_mismatch',count(*)
    FROM barbershop.barber_commission_payout x JOIN barbershop.barber_commission c USING (barber_commission_id)
    JOIN barbershop.appointment_service s USING (appointment_service_id)
    JOIN barbershop.appointment a USING (appointment_id)
    LEFT JOIN barbershop.payroll_disbursement d USING (payroll_disbursement_id)
    WHERE (d.branch_id,d.barber_id,d.admin_id,d.reference,d.paid_at) IS DISTINCT FROM
          (a.branch_id,c.barber_id,x.admin_id,x.reference,x.paid_at)
    UNION ALL SELECT 'ERROR','payout_amount_mismatch',count(*) FROM barbershop.payroll_disbursement d
    WHERE d.amount IS DISTINCT FROM (SELECT sum(x.amount) FROM barbershop.barber_commission_payout x
                                      WHERE x.payroll_disbursement_id = d.payroll_disbursement_id)
    UNION ALL SELECT 'ERROR','missing_imported_balance',count(*) FROM periods p
    JOIN (SELECT q.branch_id,c.barber_id,min(c.earned_at) AS first_credit
          FROM barbershop.barber_commission c JOIN periods q USING (payroll_period_id) GROUP BY 1,2) w
      ON w.branch_id = p.branch_id AND w.first_credit < p.ends_at
    WHERE p.status = 'IMPORTED' AND NOT EXISTS (SELECT 1 FROM ledger l
        WHERE l.payroll_period_id = p.payroll_period_id AND l.barber_id = w.barber_id)
    UNION ALL SELECT 'ERROR','balance_carry_mismatch',count(*) FROM ledger WHERE opening_balance <> prior
    UNION ALL SELECT 'ERROR','period_paid_mismatch',count(*) FROM ledger l
    WHERE l.paid <> (SELECT coalesce(sum(d.amount),0) FROM barbershop.payroll_disbursement d
        WHERE d.branch_id = l.branch_id AND d.barber_id = l.barber_id AND d.paid_at >= l.starts_at AND d.paid_at < l.ends_at)
    UNION ALL SELECT 'ERROR','missing_rls',4-count(*) FROM pg_class WHERE relnamespace = 'barbershop'::regnamespace
        AND relname IN ('payroll_period','barber_payroll','payroll_adjustment','payroll_disbursement') AND relrowsecurity
    UNION ALL SELECT 'REVIEW','pending_credits',count(*) FROM barbershop.barber_commission WHERE commission_percent IS NULL
    UNION ALL SELECT 'REVIEW','historical_periods',count(*) FROM periods WHERE status = 'IMPORTED'
    UNION ALL SELECT 'INFO','open_periods',count(*) FROM periods WHERE status = 'OPEN'
    UNION ALL SELECT 'INFO','historical_worker_balances',count(*) FROM ledger
    UNION ALL SELECT 'INFO','disbursements',count(*) FROM barbershop.payroll_disbursement
)
SELECT severity, item, n FROM checks ORDER BY severity, item;
