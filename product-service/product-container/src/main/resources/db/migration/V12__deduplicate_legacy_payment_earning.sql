-- 과거 상품별 결제 적립 행은 수집 당시 시장 공통 정책의 스냅샷이다.
-- V7의 최신 시장 공통 결제 적립 정책과 동시에 적용하지 않는다.
-- V7에서 의도적으로 제외한 M_MONEY 및 기존 이름 MPAY_GENERAL만 상품별 합산 적립률로 유지한다.

UPDATE product_option po
JOIN product p ON p.product_id = po.product_id
JOIN observation o ON o.observation_id = p.current_observation_id
SET po.promotion_ids = COALESCE((
    SELECT JSON_ARRAYAGG(
        JSON_OBJECT('marketCode', ref_id.market_code,
                    'source', ref_id.source_code,
                    'code', ref_id.promotion_code)
    )
    FROM JSON_TABLE(
        po.promotion_ids,
        '$[*]' COLUMNS (
            market_code VARCHAR(32) PATH '$.marketCode',
            source_code VARCHAR(32) PATH '$.source',
            promotion_code VARCHAR(512) PATH '$.code'
        )
    ) AS ref_id
    WHERE NOT EXISTS (
        SELECT 1
        FROM product_payment_earning_promotion legacy
        JOIN product_payment_earning_grade_rate rate
          ON rate.observation_id = legacy.observation_id
         AND rate.promotion_code = legacy.promotion_code
        WHERE legacy.observation_id = o.observation_id
          AND legacy.promotion_code NOT IN ('M_MONEY', 'MPAY_GENERAL')
          AND ref_id.market_code = p.market_code
          AND ref_id.source_code = 'PRODUCT'
          AND ref_id.promotion_code = CONCAT(
              BIN_TO_UUID(p.product_id), ':legacy-payment-earning-',
              legacy.promotion_code, '-grade-', rate.grade_level)
    )
), JSON_ARRAY())
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND o.market_code = 'MUSINSA';

-- V9에서 생성됐지만 이제 참조하지 않는 중복 시장 정책 스냅샷 정의를 제거한다.
-- 기존 product_payment_earning_* 원본 테이블은 삭제하지 않는다.
DELETE derived_promotion
FROM promotion derived_promotion
JOIN product p
  ON derived_promotion.market_code = p.market_code
 AND derived_promotion.source = 'PRODUCT'
JOIN observation o ON o.observation_id = p.current_observation_id
JOIN product_payment_earning_promotion legacy
  ON legacy.observation_id = o.observation_id
JOIN product_payment_earning_grade_rate rate
  ON rate.observation_id = legacy.observation_id
 AND rate.promotion_code = legacy.promotion_code
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND o.market_code = 'MUSINSA'
  AND legacy.promotion_code NOT IN ('M_MONEY', 'MPAY_GENERAL')
  AND derived_promotion.promotion_code = CONCAT(
      BIN_TO_UUID(p.product_id), ':legacy-payment-earning-',
      legacy.promotion_code, '-grade-', rate.grade_level);
