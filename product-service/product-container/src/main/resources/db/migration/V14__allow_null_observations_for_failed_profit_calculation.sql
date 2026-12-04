ALTER TABLE profit_calculation
    MODIFY COLUMN buying_observation_id BINARY(16) NULL,
    MODIFY COLUMN selling_observation_id BINARY(16) NULL;
