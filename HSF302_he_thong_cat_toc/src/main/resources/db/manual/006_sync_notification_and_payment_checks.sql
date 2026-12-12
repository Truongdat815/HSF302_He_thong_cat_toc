-- Align DB check constraints on barbershop.notification and barbershop.payment
-- with BookingServiceImpl ("BOOKED") and PaymentServiceImpl ("EWALLET").

ALTER TABLE barbershop.notification
    DROP CONSTRAINT IF EXISTS notification_type_check;

ALTER TABLE barbershop.notification
    ADD CONSTRAINT notification_type_check
    CHECK (type::text = ANY (ARRAY['BOOKED', 'CONFIRMATION', 'REMINDER', 'CHANGED', 'CANCELLED']::text[]));

ALTER TABLE barbershop.payment
    DROP CONSTRAINT IF EXISTS payment_method_check;

ALTER TABLE barbershop.payment
    ADD CONSTRAINT payment_method_check
    CHECK (method::text = ANY (ARRAY['CASH', 'BANK_TRANSFER', 'CARD', 'EWALLET']::text[]));
