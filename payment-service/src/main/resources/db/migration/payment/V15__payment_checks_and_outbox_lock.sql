ALTER TABLE payments
    ADD CONSTRAINT chk_payments_amount_positive CHECK (amount > 0);

ALTER TABLE outbox_events
    ADD COLUMN locked_until TIMESTAMP;
