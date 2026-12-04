-- 기존 MUSINSA 현재 Observation에 저장된 상품별 혜택을 새 Promotion 정의로 복원한다.
-- 동일 쿠폰 코드의 상품별 조건이 서로 다를 수 있으므로 과거 스냅샷에는 PRODUCT 식별자를 쓴다.
-- 새 관측에서 공급하는 COUPON/PAYMENT 식별자와 기존 상품별 조건을 혼합하지 않는다.

-- 현재 상품의 관측 쿠폰. 쿠폰별 등급·최소 금액·기간·정률 상한을 그대로 옮긴다.
INSERT INTO promotion (
    market_code, source, promotion_code, dtype, name, conditions, benefit
)
SELECT p.market_code,
       'PRODUCT',
       CONCAT(BIN_TO_UUID(p.product_id), ':legacy-coupon-', c.coupon_code),
       'COUPON',
       COALESCE(NULLIF(c.coupon_name, ''), c.coupon_code),
       JSON_MERGE_PRESERVE(
           IF(c.grade_level IS NULL, JSON_ARRAY(),
              JSON_ARRAY(JSON_OBJECT('type', 'GRADE', 'gradeLevel', c.grade_level))),
           IF(c.min_purchase_amount IS NULL, JSON_ARRAY(),
              JSON_ARRAY(JSON_OBJECT('type', 'MINIMUM_AMOUNT',
                                     'minimumAmount', c.min_purchase_amount))),
           IF(c.start_date IS NULL AND c.end_date IS NULL, JSON_ARRAY(),
              JSON_ARRAY(
                  JSON_MERGE_PATCH(
                      JSON_OBJECT('type', 'TIME'),
                      IF(c.start_date IS NULL, JSON_OBJECT(),
                         JSON_OBJECT('start', CONCAT(
                             DATE_FORMAT(c.start_date, '%Y-%m-%dT%H:%i:%s.%f'), 'Z'))),
                      IF(c.end_date IS NULL, JSON_OBJECT(),
                         JSON_OBJECT('end', CONCAT(
                             DATE_FORMAT(c.end_date, '%Y-%m-%dT%H:%i:%s.%f'), 'Z')))
                  )
              ))
       ),
       CASE
           WHEN c.discount_rate IS NOT NULL THEN
               JSON_MERGE_PATCH(
                   JSON_OBJECT('type', 'DISCOUNT', 'amountType', 'PERCENTAGE',
                               'rate', c.discount_rate, 'roundingUnit', 10),
                   IF(c.max_discount_amount IS NULL, JSON_OBJECT(),
                      JSON_OBJECT('maxAmount', c.max_discount_amount))
               )
           ELSE JSON_OBJECT('type', 'DISCOUNT', 'amountType', 'FIXED',
                            'amount', c.discount_amount)
       END
FROM product p
JOIN observation o ON o.observation_id = p.current_observation_id
JOIN product_coupon c ON c.observation_id = o.observation_id
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND o.market_code = 'MUSINSA';

-- 과거 관측에서 실제 적용 가능했던 결제 할인만 복원한다.
INSERT INTO promotion (
    market_code, source, promotion_code, dtype, name, conditions, benefit
)
SELECT p.market_code,
       'PRODUCT',
       CONCAT(BIN_TO_UUID(p.product_id), ':legacy-payment-', pp.promotion_code),
       'PAYMENT',
       pp.promotion_code,
       JSON_MERGE_PRESERVE(
           JSON_ARRAY(JSON_OBJECT('type', 'PAYMENT',
                                  'categoryName', m.category_name,
                                  'providerName', m.provider_name)),
           IF(pp.min_amount IS NULL, JSON_ARRAY(),
              JSON_ARRAY(JSON_OBJECT('type', 'MINIMUM_AMOUNT',
                                     'minimumAmount', pp.min_amount))),
           IF(pp.start_date IS NULL AND pp.end_date IS NULL, JSON_ARRAY(),
              JSON_ARRAY(
                  JSON_MERGE_PATCH(
                      JSON_OBJECT('type', 'TIME'),
                      IF(pp.start_date IS NULL, JSON_OBJECT(),
                         JSON_OBJECT('start', CONCAT(
                             DATE_FORMAT(pp.start_date, '%Y-%m-%dT%H:%i:%s.%f'), 'Z'))),
                      IF(pp.end_date IS NULL, JSON_OBJECT(),
                         JSON_OBJECT('end', CONCAT(
                             DATE_FORMAT(pp.end_date, '%Y-%m-%dT%H:%i:%s.%f'), 'Z')))
                  )
              ))
       ),
       JSON_OBJECT('type', 'DISCOUNT', 'amountType', 'FIXED',
                   'amount', pp.discount_amount)
FROM product p
JOIN observation o ON o.observation_id = p.current_observation_id
JOIN product_payment_promotion pp ON pp.observation_id = o.observation_id
JOIN payment_method m ON m.payment_method_id = pp.payment_method_id
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND o.market_code = 'MUSINSA'
  AND pp.is_applicable = 1;

-- 구버전 상품별 결제 적립은 등급별 합산 적립률로 저장되어 있다.
-- 현재 데이터에서 분리할 수 없는 M_MONEY 기본·프로모션 적립률을 임의로 생성하지 않는다.
-- 기존 각 등급의 합산 적립률을 하나의 상품별 PaymentPromotion으로 보존한다.
INSERT INTO promotion (
    market_code, source, promotion_code, dtype, name, conditions, benefit
)
SELECT p.market_code,
       'PRODUCT',
       CONCAT(BIN_TO_UUID(p.product_id), ':legacy-payment-earning-',
              ep.promotion_code, '-grade-', er.grade_level),
       'PAYMENT',
       CONCAT(ep.promotion_code, ' 등급 ', er.grade_level, ' 적립'),
       JSON_ARRAY(
           JSON_OBJECT('type', 'GRADE', 'gradeLevel', er.grade_level),
           JSON_OBJECT('type', 'PAYMENT',
                       'categoryName', m.category_name,
                       'providerName', m.provider_name)
       ),
       JSON_OBJECT('type', 'EARNING', 'amountType', 'PERCENTAGE',
                   'rate', er.earning_rate, 'roundingUnit', 10)
FROM product p
JOIN observation o ON o.observation_id = p.current_observation_id
JOIN product_payment_earning_promotion ep
  ON ep.observation_id = o.observation_id
JOIN product_payment_earning_grade_rate er
  ON er.observation_id = ep.observation_id
 AND er.promotion_code = ep.promotion_code
JOIN payment_method m ON m.payment_method_id = ep.payment_method_id
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND o.market_code = 'MUSINSA';

-- 상품 추가 할인·적립은 신규 수집기의 기존 PRODUCT 식별자를 그대로 사용한다.
INSERT INTO promotion (
    market_code, source, promotion_code, dtype, name, conditions, benefit
)
SELECT p.market_code, 'PRODUCT',
       CONCAT(BIN_TO_UUID(p.product_id), ':extra-discount'),
       'PROMOTION', '상품 추가 할인', JSON_ARRAY(),
       JSON_OBJECT('type', 'DISCOUNT', 'amountType', 'FIXED',
                   'amount', o.extra_discount_amount)
FROM product p
JOIN observation o ON o.observation_id = p.current_observation_id
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND o.market_code = 'MUSINSA'
  AND o.extra_discount_amount > 0;

INSERT INTO promotion (
    market_code, source, promotion_code, dtype, name, conditions, benefit
)
SELECT p.market_code, 'PRODUCT',
       CONCAT(BIN_TO_UUID(p.product_id), ':additional-earning'),
       'PROMOTION', '상품 추가 적립', JSON_ARRAY(),
       JSON_OBJECT('type', 'EARNING', 'amountType', 'FIXED',
                   'amount', o.product_earning_amount)
FROM product p
JOIN observation o ON o.observation_id = p.current_observation_id
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND o.market_code = 'MUSINSA'
  AND o.product_earning_amount > 0;
