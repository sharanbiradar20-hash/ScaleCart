ALTER TABLE products
    ADD CONSTRAINT chk_products_price_non_negative CHECK (price >= 0);
