BEGIN;

-- Keep the original requested deposit for audit when an unpaid invoice becomes free.
ALTER TABLE barbershop.booking_hold DROP CONSTRAINT IF EXISTS booking_hold_status_check;
ALTER TABLE barbershop.booking_hold ADD CONSTRAINT booking_hold_status_check
    CHECK (status IN ('WAITING', 'PAID', 'EXPIRED', 'WAIVED'));

COMMIT;
