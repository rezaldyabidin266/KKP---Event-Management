-- Extend the agreed schema; V1-V11 remain immutable.
ALTER TABLE participant_pics ADD COLUMN user_id BIGINT REFERENCES users(id);
CREATE UNIQUE INDEX uq_pic_user ON participant_pics(user_id) WHERE user_id IS NOT NULL;

CREATE TABLE discounts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id BIGINT NOT NULL REFERENCES events(id),
    code VARCHAR(40) NOT NULL,
    name VARCHAR(160) NOT NULL,
    discount_type VARCHAR(10) NOT NULL CHECK (discount_type IN ('FIXED','PERCENT')),
    value NUMERIC(14,2) NOT NULL CHECK (value > 0),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (starts_at < ends_at),
    CHECK (discount_type <> 'PERCENT' OR value <= 100),
    UNIQUE (event_id, code)
);

ALTER TABLE invoices ADD COLUMN subtotal_amount NUMERIC(14,2);
UPDATE invoices SET subtotal_amount = total_amount;
ALTER TABLE invoices ALTER COLUMN subtotal_amount SET NOT NULL;
ALTER TABLE invoices ADD COLUMN discount_amount NUMERIC(14,2) NOT NULL DEFAULT 0;
ALTER TABLE invoices ADD COLUMN discount_id BIGINT REFERENCES discounts(id);
ALTER TABLE invoices ADD CONSTRAINT chk_invoice_discount_totals
    CHECK (subtotal_amount >= 0 AND discount_amount >= 0
        AND discount_amount <= subtotal_amount AND total_amount = subtotal_amount - discount_amount);

INSERT INTO roles(code,name) VALUES ('OWNER','Owner'),('PANITIA','Panitia'),('PARTICIPANT','Peserta / PIC')
ON CONFLICT(code) DO NOTHING;
INSERT INTO role_access(role_id,page_key,can_view,can_create,can_edit,can_delete,can_approve)
SELECT r.id,p.key,TRUE,TRUE,TRUE,FALSE,r.code='OWNER'
FROM roles r CROSS JOIN (VALUES ('EVENT_MANAGEMENT'),('REGISTRATION_MANAGEMENT')) p(key)
WHERE r.code IN ('OWNER','PANITIA') ON CONFLICT(role_id,page_key) DO NOTHING;
