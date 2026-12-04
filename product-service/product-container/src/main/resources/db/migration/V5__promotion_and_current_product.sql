ALTER TABLE product
    ADD COLUMN brand_code VARCHAR(32) NULL;

UPDATE product p
JOIN observation o
    ON o.observation_id = p.current_observation_id
SET p.brand_code = o.brand_code;

ALTER TABLE observation_option
    ADD COLUMN article_variants JSON NULL;

UPDATE observation_option o
LEFT JOIN (
    SELECT
        observation_option_id,
        JSON_ARRAYAGG(
            JSON_OBJECT(
                'articleId', BIN_TO_UUID(article_id),
                'sizeId', BIN_TO_UUID(size_id)
            )
        ) AS variants
    FROM observation_option_article_variant
    GROUP BY observation_option_id
) v
    ON v.observation_option_id = o.observation_option_id
SET o.article_variants = COALESCE(v.variants, JSON_ARRAY());

ALTER TABLE observation_option
    MODIFY COLUMN article_variants JSON NOT NULL;

CREATE TABLE product_option (
    observation_option_id BINARY(16) NOT NULL,
    product_id BINARY(16) NOT NULL,
    option_order INT NULL,
    base_price DECIMAL(19,2) NOT NULL,
    article_variants JSON NOT NULL,
    promotion_ids JSON NOT NULL,

    PRIMARY KEY (observation_option_id),
    KEY ix_current_option_product (product_id),

    CONSTRAINT fk_current_option_product
        FOREIGN KEY (product_id)
        REFERENCES product(product_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_current_option_observation
        FOREIGN KEY (observation_option_id)
        REFERENCES observation_option(observation_option_id)
);

INSERT INTO product_option (
    observation_option_id,
    product_id,
    option_order,
    base_price,
    article_variants,
    promotion_ids
)
SELECT
    opt.observation_option_id,
    p.product_id,
    ROW_NUMBER() OVER (
        PARTITION BY p.product_id
        ORDER BY opt.observation_option_id
    ) - 1,
    opt.base_price,
    opt.article_variants,
    JSON_ARRAY()
FROM product p
JOIN observation ob
    ON ob.observation_id = p.current_observation_id
JOIN observation_option opt
    ON opt.observation_id = p.current_observation_id
WHERE p.market_code = 'POIZON'
  AND p.trade_type = 'SELLING'
  AND opt.in_stock = 1
  AND opt.base_price IS NOT NULL;

CREATE TABLE promotion (
    market_code VARCHAR(32) NOT NULL,
    source VARCHAR(32) NOT NULL,
    promotion_code VARCHAR(512) NOT NULL,
    dtype VARCHAR(32) NOT NULL,
    name VARCHAR(1024) NOT NULL,
    conditions JSON NOT NULL,
    benefit JSON NOT NULL,

    PRIMARY KEY (market_code, source, promotion_code)
);

CREATE TABLE coupon_group (
    coupon_group_id BINARY(16) NOT NULL,
    name VARCHAR(1024) NOT NULL,
    priority INT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    policy VARCHAR(16) NOT NULL,
    coupon_ids JSON NOT NULL,

    PRIMARY KEY (coupon_group_id)
);
