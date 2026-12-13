ALTER TABLE barbershop.appointment_change_proposal
    ADD COLUMN IF NOT EXISTS duty_substitution boolean NOT NULL DEFAULT false;
