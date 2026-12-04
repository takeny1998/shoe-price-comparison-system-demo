CREATE TABLE profit_calculation_selling_option (
    profit_calculation_id BINARY(16) NOT NULL,
    selling_option_order INT NOT NULL,
    observation_option_id BINARY(16) NOT NULL,
    PRIMARY KEY (profit_calculation_id, selling_option_order),
    CONSTRAINT fk_profit_calculation_selling_option_calculation
        FOREIGN KEY (profit_calculation_id)
        REFERENCES profit_calculation (profit_calculation_id)
);
