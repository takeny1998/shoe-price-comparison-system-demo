-- 구버전 계산기에서 max_discount_amount = 0은 할인 상한이 없다는 뜻이었다.
-- 신규 PercentageAmount는 0을 실제 상한으로 처리하므로 JSON의 maxAmount 필드를 제거한다.
-- 원본 product_coupon 값은 보존한다.
UPDATE promotion new_coupon
JOIN product p
  ON new_coupon.market_code = p.market_code
 AND new_coupon.source = 'PRODUCT'
JOIN observation o
  ON o.observation_id = p.current_observation_id
JOIN product_coupon c
  ON c.observation_id = o.observation_id
 AND new_coupon.promotion_code = CONCAT(
     BIN_TO_UUID(p.product_id), ':legacy-coupon-', c.coupon_code)
SET new_coupon.benefit = JSON_REMOVE(new_coupon.benefit, '$.maxAmount')
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND o.market_code = 'MUSINSA'
  AND c.discount_rate IS NOT NULL
  AND c.max_discount_amount = 0;
