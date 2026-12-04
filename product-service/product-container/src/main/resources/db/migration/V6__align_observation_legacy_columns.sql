-- Preserve historical legacy values while allowing new Observations to use the V5 aggregate mapping.
ALTER TABLE observation
    MODIFY COLUMN market_code VARCHAR(255) NULL,
    MODIFY COLUMN market_product_code VARCHAR(255) NULL,
    MODIFY COLUMN brand_code VARCHAR(32) NULL,
    MODIFY COLUMN in_stock TINYINT(1) NULL,
    MODIFY COLUMN trade_type VARCHAR(16) NULL;
