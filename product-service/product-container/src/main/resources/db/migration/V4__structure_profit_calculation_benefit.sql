ALTER TABLE profit_calculation_benefit
    ADD COLUMN reference_code VARCHAR(255) NULL,
    MODIFY COLUMN description VARCHAR(1024) NULL;

UPDATE profit_calculation_benefit
SET reference_code = CASE
    WHEN benefit_type = 'GRADE_DISCOUNT'
      AND description REGEXP '^LV[.][0-9]{1,10} 등급 할인$'
      THEN SUBSTRING_INDEX(SUBSTRING(description, 4), ' ', 1)

    WHEN benefit_type = 'GRADE_EARNING'
      AND description REGEXP '^LV[.][0-9]{1,10} 등급 적립$'
      THEN SUBSTRING_INDEX(SUBSTRING(description, 4), ' ', 1)

    WHEN benefit_type = 'COUPON_DISCOUNT'
      AND LEFT(description, CHAR_LENGTH('쿠폰 MUSINSA:')) = '쿠폰 MUSINSA:'
      AND CHAR_LENGTH(description) BETWEEN CHAR_LENGTH('쿠폰 MUSINSA:') + 1
          AND CHAR_LENGTH('쿠폰 MUSINSA:') + 255
      THEN SUBSTRING(description, CHAR_LENGTH('쿠폰 MUSINSA:') + 1)

    WHEN benefit_type = 'PAYMENT_DISCOUNT'
      AND LEFT(description, CHAR_LENGTH('결제 할인 MUSINSA:')) = '결제 할인 MUSINSA:'
      AND CHAR_LENGTH(description) BETWEEN CHAR_LENGTH('결제 할인 MUSINSA:') + 1
          AND CHAR_LENGTH('결제 할인 MUSINSA:') + 255
      THEN SUBSTRING(description, CHAR_LENGTH('결제 할인 MUSINSA:') + 1)

    WHEN benefit_type = 'PAYMENT_EARNING'
      AND LEFT(description, CHAR_LENGTH('결제 적립 ')) = '결제 적립 '
      AND CHAR_LENGTH(description) BETWEEN CHAR_LENGTH('결제 적립 ') + 1
          AND CHAR_LENGTH('결제 적립 ') + 255
      THEN SUBSTRING(description, CHAR_LENGTH('결제 적립 ') + 1)

    ELSE NULL
END
WHERE description IS NOT NULL;
