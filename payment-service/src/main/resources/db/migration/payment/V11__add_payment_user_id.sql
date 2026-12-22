ALTER TABLE payments ADD COLUMN user_id BIGINT;
CREATE INDEX idx_payments_user ON payments(user_id);
