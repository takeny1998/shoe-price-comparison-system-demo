-- V5에 포함되지 않았던 MUSINSA 현재 옵션과 Product 브랜드를 기존 데이터에서 복원한다.
-- 기존 Observation 및 원천 정책 테이블은 수정하거나 삭제하지 않는다.
-- 복원할 수 없는 기존 값은 임의 기본값으로 대체하지 않고 Flyway를 중단한다.

CREATE TEMPORARY TABLE migration_legacy_data_guard (
    valid_value TINYINT NOT NULL,
    CONSTRAINT ck_migration_legacy_data_guard CHECK (valid_value = 1)
);

-- 등급 무관 결제 적립은 기존 업무 계약상 base_rate가 필수다.
-- M_MONEY 시장 공통 정책은 기존 보류 결정대로 이관하지 않는다.
INSERT INTO migration_legacy_data_guard (valid_value)
SELECT 0
WHERE EXISTS (
    SELECT 1
    FROM market_payment_earning_promotion p
    WHERE p.grade_specific = 0
      AND p.base_rate IS NULL
      AND NOT (p.market_code = 'MUSINSA' AND p.promotion_code = 'M_MONEY')
);

-- Product 브랜드는 현재 또는 과거 Observation에 기록된 단일 브랜드에서만 복원한다.
-- 원천이 없거나 서로 다른 브랜드가 혼재한 Product는 추측하여 복원하지 않는다.
INSERT INTO migration_legacy_data_guard (valid_value)
SELECT 0
WHERE EXISTS (
    SELECT 1
    FROM product p
    LEFT JOIN (
        SELECT product_id, MIN(brand_code) AS brand_code,
               COUNT(DISTINCT brand_code) AS brand_count
        FROM observation
        GROUP BY product_id
    ) b ON b.product_id = p.product_id
    WHERE p.brand_code IS NULL
      AND (b.brand_count IS NULL OR b.brand_count <> 1)
);

-- 원본 쿠폰에 할인액·할인율이 모두 없는 경우 신규 Benefit을 만들 수 없다.
INSERT INTO migration_legacy_data_guard (valid_value)
SELECT 0
WHERE EXISTS (
    SELECT 1
    FROM product p
    JOIN product_coupon c ON c.observation_id = p.current_observation_id
    WHERE p.market_code = 'MUSINSA'
      AND p.trade_type = 'BUYING'
      AND c.discount_rate IS NULL
      AND c.discount_amount IS NULL
);

-- 가격 없는 옵션과 재고 없는 옵션은 이력 Observation에 유지하되
-- 현재 ProductOption에는 포함하지 않는 기존 acceptCollection 계약을 보존한다.
-- CURRENT 옵션이 있는데도 등급 정책 자체가 없는 경우 계산을 할 수 없으므로 중단한다.
INSERT INTO migration_legacy_data_guard (valid_value)
SELECT 0
WHERE EXISTS (
    SELECT 1
    FROM product p
    JOIN observation_option opt
      ON opt.observation_id = p.current_observation_id
    WHERE p.market_code = 'MUSINSA'
      AND p.trade_type = 'BUYING'
      AND opt.in_stock = 1
      AND opt.base_price IS NOT NULL
      AND NOT EXISTS (
          SELECT 1
          FROM market_grade_benefit grade
          WHERE grade.market_code = p.market_code
      )
);

DROP TEMPORARY TABLE migration_legacy_data_guard;

UPDATE product p
JOIN (
    SELECT product_id, MIN(brand_code) AS brand_code
    FROM observation
    GROUP BY product_id
    HAVING COUNT(DISTINCT brand_code) = 1
) b ON b.product_id = p.product_id
SET p.brand_code = b.brand_code
WHERE p.brand_code IS NULL;

-- ProductEntity는 brandCode를 필수로 복원한다.
ALTER TABLE product MODIFY COLUMN brand_code VARCHAR(32) NOT NULL;

-- V5의 POIZON 이관은 보존한다. MUSINSA는 기존 현재 Observation에서 복원한다.
-- option_order는 기존 V5와 동일하게 식별자 기준으로 확정한다.
INSERT INTO product_option (
    observation_option_id, product_id, option_order,
    base_price, article_variants, promotion_ids
)
SELECT opt.observation_option_id,
       p.product_id,
       ROW_NUMBER() OVER (
           PARTITION BY p.product_id
           ORDER BY opt.observation_option_id
       ) - 1,
       opt.base_price,
       opt.article_variants,
       JSON_ARRAY()
FROM product p
JOIN observation opt_ob
  ON opt_ob.observation_id = p.current_observation_id
JOIN observation_option opt
  ON opt.observation_id = opt_ob.observation_id
LEFT JOIN product_option existing
  ON existing.observation_option_id = opt.observation_option_id
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND opt.in_stock = 1
  AND opt.base_price IS NOT NULL
  AND existing.observation_option_id IS NULL;
