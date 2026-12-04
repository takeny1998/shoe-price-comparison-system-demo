-- V8에서 복원한 현재 MUSINSA 옵션에 V7 시장 정책과 V9 상품별 혜택을 연결한다.
-- 이전 관측의 option 가격·재고·식별 결과, 기존 과거 계산 기록은 변경하지 않는다.
-- 새 수집기의 Observation에는 구버전 market_code가 없으므로 과거 관측만 대상으로 한다.

UPDATE product_option po
JOIN product p ON p.product_id = po.product_id
JOIN observation o ON o.observation_id = p.current_observation_id
JOIN observation_option opt
  ON opt.observation_option_id = po.observation_option_id
 AND opt.observation_id = o.observation_id
SET po.promotion_ids = JSON_MERGE_PRESERVE(
    -- V7 시장 정책: 할인 가능 여부와 아울렛·드롭 적립 제외는 현행 Domain 계약에 따른다.
    COALESCE((
        SELECT JSON_ARRAYAGG(
            JSON_OBJECT('marketCode', policy.market_code,
                        'source', policy.source,
                        'code', policy.promotion_code)
        )
        FROM promotion policy
        WHERE policy.market_code = p.market_code
          AND policy.source = 'POLICY'
          AND (
              policy.dtype = 'PAYMENT'
              OR (
                  policy.dtype = 'PROMOTION'
                  AND (
                      (
                          JSON_UNQUOTE(JSON_EXTRACT(policy.benefit, '$.type')) = 'DISCOUNT'
                          AND (
                              opt.grade_discount_eligible = 1
                              OR (
                                  opt.grade_discount_eligible IS NULL
                                  AND o.is_limited_dc = 0
                              )
                          )
                      )
                      OR (
                          JSON_UNQUOTE(JSON_EXTRACT(policy.benefit, '$.type')) = 'EARNING'
                          AND o.is_outlet = 0
                          AND o.is_drop = 0
                      )
                  )
              )
          )
    ), JSON_ARRAY()),

    -- 관측 쿠폰은 원본 상품별 제약을 보존한 V9 PRODUCT 식별자를 참조한다.
    COALESCE((
        SELECT JSON_ARRAYAGG(
            JSON_OBJECT('marketCode', p.market_code,
                        'source', 'PRODUCT',
                        'code', CONCAT(BIN_TO_UUID(p.product_id),
                                       ':legacy-coupon-', c.coupon_code))
        )
        FROM product_coupon c
        WHERE c.observation_id = o.observation_id
    ), JSON_ARRAY()),

    -- 기존 결제 할인은 적용 가능한 항목만 참조한다.
    COALESCE((
        SELECT JSON_ARRAYAGG(
            JSON_OBJECT('marketCode', p.market_code,
                        'source', 'PRODUCT',
                        'code', CONCAT(BIN_TO_UUID(p.product_id),
                                       ':legacy-payment-', payment.promotion_code))
        )
        FROM product_payment_promotion payment
        WHERE payment.observation_id = o.observation_id
          AND payment.is_applicable = 1
    ), JSON_ARRAY()),

    -- 원본 등급별 결제 적립률은 합산된 과거 값을 그대로 참조한다.
    COALESCE((
        SELECT JSON_ARRAYAGG(
            JSON_OBJECT('marketCode', p.market_code,
                        'source', 'PRODUCT',
                        'code', CONCAT(BIN_TO_UUID(p.product_id),
                                       ':legacy-payment-earning-',
                                       earning.promotion_code,
                                       '-grade-', rate.grade_level))
        )
        FROM product_payment_earning_promotion earning
        JOIN product_payment_earning_grade_rate rate
          ON rate.observation_id = earning.observation_id
         AND rate.promotion_code = earning.promotion_code
        WHERE earning.observation_id = o.observation_id
    ), JSON_ARRAY()),

    -- 상품 추가 혜택은 신규 수집 경로가 사용하는 동일 Product 식별자를 연결한다.
    IF(o.extra_discount_amount > 0,
       JSON_ARRAY(
           JSON_OBJECT('marketCode', p.market_code,
                       'source', 'PRODUCT',
                       'code', CONCAT(BIN_TO_UUID(p.product_id), ':extra-discount'))
       ),
       JSON_ARRAY()),
    IF(o.product_earning_amount > 0,
       JSON_ARRAY(
           JSON_OBJECT('marketCode', p.market_code,
                       'source', 'PRODUCT',
                       'code', CONCAT(BIN_TO_UUID(p.product_id), ':additional-earning'))
       ),
       JSON_ARRAY())
)
WHERE p.market_code = 'MUSINSA'
  AND p.trade_type = 'BUYING'
  AND o.market_code = 'MUSINSA'
  AND opt.in_stock = 1
  AND opt.base_price IS NOT NULL;
