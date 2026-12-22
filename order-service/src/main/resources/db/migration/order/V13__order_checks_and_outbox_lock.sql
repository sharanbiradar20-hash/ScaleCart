ALTER TABLE cart_items
    ADD CONSTRAINT chk_cart_items_quantity_positive CHECK (quantity > 0);

ALTER TABLE orders
    ADD CONSTRAINT chk_orders_total_non_negative CHECK (total_amount >= 0);

ALTER TABLE order_items
    ADD CONSTRAINT chk_order_items_quantity_positive CHECK (quantity > 0);

ALTER TABLE order_items
    ADD CONSTRAINT chk_order_items_price_non_negative CHECK (unit_price >= 0);

ALTER TABLE outbox_events
    ADD COLUMN locked_until TIMESTAMP;
