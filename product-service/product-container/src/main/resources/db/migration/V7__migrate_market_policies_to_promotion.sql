-- 기존 시장 등급 및 결제 적립 정책을 Promotion으로 이관한다.
-- 과거 검증을 위해 원본 행을 보존하고 월간 쿠폰은 변환하지 않는다.
INSERT INTO promotion (market_code, source, promotion_code, dtype, name, conditions, benefit)
SELECT market_code, 'POLICY', CONCAT('GRADE-', grade_level, '-DISCOUNT'), 'PROMOTION',
       CONCAT('등급 ', grade_level, ' 할인'),
       JSON_ARRAY(JSON_OBJECT('type', 'GRADE', 'gradeLevel', grade_level)),
       JSON_OBJECT('type', 'DISCOUNT', 'amountType', 'PERCENTAGE',
                   'rate', discount_rate, 'roundingUnit', 1)
FROM market_grade_benefit
UNION ALL
SELECT market_code, 'POLICY', CONCAT('GRADE-', grade_level, '-PURCHASE-EARNING'), 'PROMOTION',
       CONCAT('등급 ', grade_level, ' 구매 적립'),
       JSON_ARRAY(JSON_OBJECT('type', 'GRADE', 'gradeLevel', grade_level)),
       JSON_OBJECT('type', 'EARNING', 'amountType', 'PERCENTAGE',
                   'rate', purchase_earn_rate, 'roundingUnit', 1)
FROM market_grade_benefit;

-- M_MONEY는 시장 공통 정책이 아닌 현재 상품 관측에서 공급한다.
-- V3에서 MPAY_GENERAL을 M_MONEY로 전환했다.
INSERT INTO promotion (market_code, source, promotion_code, dtype, name, conditions, benefit)
SELECT p.market_code, 'POLICY',
       CONCAT('PAYMENT-EARNING-', p.promotion_code, '-GRADE-', r.grade_level), 'PAYMENT',
       CONCAT(p.promotion_code, ' 등급 ', r.grade_level, ' 적립'),
       JSON_ARRAY(JSON_OBJECT('type', 'GRADE', 'gradeLevel', r.grade_level),
                  JSON_OBJECT('type', 'PAYMENT', 'categoryName', m.category_name,
                              'providerName', m.provider_name)),
       JSON_OBJECT('type', 'EARNING', 'amountType', 'PERCENTAGE',
                   'rate', r.earning_rate, 'roundingUnit', 1)
FROM market_payment_earning_promotion p
JOIN market_payment_earning_grade_rate r
    ON r.market_code = p.market_code AND r.promotion_code = p.promotion_code
JOIN payment_method m ON m.payment_method_id = p.payment_method_id
WHERE p.grade_specific = 1
  AND NOT (p.market_code = 'MUSINSA' AND p.promotion_code = 'M_MONEY')
UNION ALL
SELECT p.market_code, 'POLICY', CONCAT('PAYMENT-EARNING-', p.promotion_code, '-BASE'), 'PAYMENT',
       CONCAT(p.promotion_code, ' 적립'),
       JSON_ARRAY(JSON_OBJECT('type', 'PAYMENT', 'categoryName', m.category_name,
                              'providerName', m.provider_name)),
       JSON_OBJECT('type', 'EARNING', 'amountType', 'PERCENTAGE',
                   'rate', p.base_rate, 'roundingUnit', 1)
FROM market_payment_earning_promotion p
JOIN payment_method m ON m.payment_method_id = p.payment_method_id
WHERE p.grade_specific = 0
  AND NOT (p.market_code = 'MUSINSA' AND p.promotion_code = 'M_MONEY');
