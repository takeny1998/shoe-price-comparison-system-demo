-- 기존 M_MONEY 등급별 합산 적립률을 신규 Observation에도 적용한다.
-- V9/V12의 PRODUCT 스냅샷과 원본 적립률 테이블은 보존한다.
-- 기존 합산값을 기본·추가 적립률로 분해하지 않는다.
INSERT INTO promotion (market_code, source, promotion_code, dtype, name, conditions, benefit)
SELECT p.market_code, 'POLICY',
       CONCAT('PAYMENT-EARNING-', p.promotion_code, '-GRADE-', r.grade_level),
       'PAYMENT', CONCAT('무신사머니 등급 ', r.grade_level, ' 적립'),
       JSON_ARRAY(
           JSON_OBJECT('type', 'GRADE', 'gradeLevel', r.grade_level),
           JSON_OBJECT('type', 'PAYMENT',
                       'categoryName', m.category_name,
                       'providerName', m.provider_name)
       ),
       JSON_OBJECT('type', 'EARNING', 'amountType', 'PERCENTAGE',
                   'rate', r.earning_rate, 'roundingUnit', 10)
FROM market_payment_earning_promotion p
JOIN market_payment_earning_grade_rate r
  ON r.market_code = p.market_code AND r.promotion_code = p.promotion_code
JOIN payment_method m ON m.payment_method_id = p.payment_method_id
WHERE p.market_code = 'MUSINSA'
  AND p.promotion_code = 'M_MONEY'
  AND p.grade_specific = 1
  AND NOT EXISTS (
      SELECT 1 FROM promotion existing
      WHERE existing.market_code = p.market_code
        AND existing.source = 'POLICY'
        AND existing.promotion_code = CONCAT(
            'PAYMENT-EARNING-', p.promotion_code, '-GRADE-', r.grade_level)
  );
