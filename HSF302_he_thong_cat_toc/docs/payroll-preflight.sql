-- Read-only. Run separately on local PostgreSQL and Supabase. No business rows are exported.
WITH required(tbl, cols) AS (
    VALUES
    ('branch', 'branch_id timezone payroll_shift_tiers'),
    ('barber', 'barber_id branch_id'),
    ('admin', 'admin_id'),
    ('barber_level', 'commission_bonus_percent'),
    ('badge_rule', 'commission_bonus_percent'),
    ('appointment', 'appointment_id branch_id status'),
    ('appointment_service', 'appointment_service_id appointment_id agreed_price'),
    ('appointment_schedule', 'appointment_schedule_id appointment_service_id commission_base_amount status'),
    ('appointment_detail', 'appointment_detail_id appointment_schedule_id barber_id status'),
    ('service_stage', 'service_stage_id commission_base_amount'),
    ('service_combo_item', 'combo_service_id child_service_id'),
    ('barber_pay_rate', 'barber_id service_stage_id effective_from effective_to commission_percent'),
    ('barber_commission', 'barber_commission_id appointment_service_id appointment_detail_id barber_id earned_at earned_month commission_percent is_combo_snapshot base_percent shift_percent badge_percent level_percent'),
    ('barber_commission_payout', 'barber_commission_payout_id barber_commission_id admin_id amount paid_at reference'),
    ('payment', 'payment_id type status paid_at'),
    ('payment_allocation', 'payment_id appointment_service_id amount')
), expected AS (
    SELECT tbl, unnest(string_to_array(cols, ' ')) AS col FROM required
), checks AS (
    SELECT e.tbl, e.col, format_type(a.atttypid, a.atttypmod) AS actual_type,
           CASE WHEN t.oid IS NULL THEN 'MISSING TABLE'
                WHEN a.attnum IS NULL THEN 'MISSING COLUMN'
                WHEN NOT has_schema_privilege(t.relnamespace, 'USAGE')
                  OR NOT has_table_privilege(t.oid, 'SELECT') THEN 'CHECK ACCESS'
                WHEN row_security_active(t.oid) THEN 'CHECK RLS'
                ELSE 'FOUND' END AS result
    FROM expected e
    LEFT JOIN pg_class t ON t.relnamespace = to_regnamespace('barbershop')
                        AND t.relname = e.tbl AND t.relkind IN ('r','p')
    LEFT JOIN pg_attribute a ON a.attrelid = t.oid AND a.attname = e.col
                            AND a.attnum > 0 AND NOT a.attisdropped
)
SELECT current_database() AS db, current_user AS db_role, current_setting('server_version') AS version,
       tbl, col, actual_type, result
FROM checks ORDER BY (result = 'FOUND'), tbl, col;
