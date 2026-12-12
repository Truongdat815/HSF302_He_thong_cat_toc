BEGIN;

ALTER TABLE barbershop.service_stage ADD COLUMN IF NOT EXISTS restrict_barbers BOOLEAN;

CREATE TABLE IF NOT EXISTS barbershop.service_stage_barber (
    service_stage_id BIGINT NOT NULL REFERENCES barbershop.service_stage(service_stage_id),
    barber_id BIGINT NOT NULL REFERENCES barbershop.barber(barber_id),
    PRIMARY KEY (service_stage_id, barber_id)
);

COMMIT;
