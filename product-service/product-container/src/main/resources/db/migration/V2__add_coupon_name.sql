ALTER TABLE market_coupon
    ADD COLUMN coupon_name VARCHAR(1024) NULL;

ALTER TABLE product_coupon
    ADD COLUMN coupon_name VARCHAR(1024) NULL;
