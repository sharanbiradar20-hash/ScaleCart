ALTER TABLE stock_items
    ADD CONSTRAINT chk_stock_items_non_negative CHECK (available_quantity >= 0);

ALTER TABLE stock_reservations
    ADD CONSTRAINT chk_stock_reservations_quantity_positive CHECK (quantity > 0);

CREATE TABLE cancelled_orders (
    order_id BIGINT PRIMARY KEY,
    created_at TIMESTAMP NOT NULL
);

ALTER TABLE outbox_events
    ADD COLUMN locked_until TIMESTAMP;
