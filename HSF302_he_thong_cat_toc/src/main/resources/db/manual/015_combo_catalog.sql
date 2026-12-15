BEGIN;

CREATE TABLE IF NOT EXISTS barbershop.service_combo_item (
    combo_service_id BIGINT NOT NULL REFERENCES barbershop.service(service_id),
    child_service_id BIGINT NOT NULL REFERENCES barbershop.service(service_id),
    position INTEGER NOT NULL CHECK (position >= 0),
    PRIMARY KEY (combo_service_id, position),
    UNIQUE (combo_service_id, child_service_id),
    CHECK (combo_service_id <> child_service_id)
);

CREATE INDEX IF NOT EXISTS idx_service_combo_item_child
    ON barbershop.service_combo_item (child_service_id);

ALTER TABLE barbershop.barber_level
    ADD COLUMN IF NOT EXISTS commission_bonus_percent NUMERIC(5, 2) NOT NULL DEFAULT 0
        CHECK (commission_bonus_percent BETWEEN 0 AND 100);

COMMIT;
