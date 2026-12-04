START TRANSACTION;

INSERT INTO payment_method
    (payment_method_id, market_code, category_name, provider_name)
SELECT UUID_TO_BIN(UUID()), 'MUSINSA', '무신사머니', NULL
WHERE NOT EXISTS (
    SELECT 1 FROM payment_method
    WHERE market_code = 'MUSINSA'
      AND category_name = '무신사머니' AND provider_name IS NULL
);

INSERT INTO market_payment_earning_promotion
    (market_code, promotion_code, payment_method_id, grade_specific, base_rate)
SELECT p.market_code, 'M_MONEY', m.payment_method_id, p.grade_specific, p.base_rate
FROM market_payment_earning_promotion p
JOIN payment_method m ON m.market_code = p.market_code
 AND m.category_name = '무신사머니' AND m.provider_name IS NULL
WHERE p.market_code = 'MUSINSA' AND p.promotion_code = 'MPAY_GENERAL';

INSERT INTO market_payment_earning_grade_rate
    (market_code, promotion_code, grade_level, earning_rate)
SELECT market_code, 'M_MONEY', grade_level, earning_rate
FROM market_payment_earning_grade_rate
WHERE market_code = 'MUSINSA' AND promotion_code = 'MPAY_GENERAL';

DELETE FROM market_payment_earning_promotion
WHERE market_code = 'MUSINSA' AND promotion_code = 'MPAY_GENERAL';

COMMIT;
