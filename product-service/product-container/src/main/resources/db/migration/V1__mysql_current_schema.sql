-- MySQL 26.10 final physical-schema baseline. Migrated from the verified
-- MariaDB 11.8.6 final Flyway state (CI 43818932492), excluding Flyway's own history.
-- UUID values use Hibernate-compatible BINARY(16) without byte reordering.
-- All foreign keys are added after tables so that cyclic references can be validated.

CREATE TABLE `article_resolution` (
  `resolution_id` binary(16) NOT NULL,
  `brand_code` varchar(32) NOT NULL,
  `article_text` varchar(255) NOT NULL,
  `catalog_entry_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`resolution_id`),
  UNIQUE KEY `uk_article_resolution_brand_article` (`brand_code`,`article_text`),
  KEY `fk_article_resolution_catalog_entry_final` (`catalog_entry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `catalog_outbox` (
  `id` binary(16) NOT NULL,
  `flow_id` binary(16) NOT NULL,
  `type` varchar(128) NOT NULL,
  `payload` longtext NOT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `processed_at` datetime(6) DEFAULT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `ix_catalog_outbox_type_status_created` (`type`,`outbox_status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `collection_outbox` (
  `id` binary(16) NOT NULL,
  `flow_id` binary(16) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `processed_at` datetime(6) DEFAULT NULL,
  `type` varchar(255) NOT NULL,
  `payload` longtext NOT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_collection_outbox_flow_id` (`type`,`flow_id`,`outbox_status`),
  KEY `ix_collection_outbox_status` (`type`,`outbox_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `integration_approval` (
  `integration_approval_id` binary(16) NOT NULL,
  `observation_id` binary(16) NOT NULL,
  `market_code` varchar(255) NOT NULL,
  `market_product_code` varchar(255) NOT NULL,
  `observation_observed_at` datetime(6) NOT NULL,
  `integration_id` binary(16) NOT NULL,
  `integration_created_at` datetime(6) NOT NULL,
  `status` varchar(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  PRIMARY KEY (`integration_approval_id`),
  UNIQUE KEY `uk_integration_approval_integration` (`integration_id`),
  KEY `fk_integration_approval_product` (`observation_id`),
  KEY `ix_integration_approval_market_status_observation_observed_at` (`market_code`,`market_product_code`,`status`,`observation_observed_at`),
  CONSTRAINT `ck_integration_approval_status` CHECK (`status` in ('APPROVED','CANCELLED','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `integration_outbox` (
  `id` binary(16) NOT NULL,
  `flow_id` binary(16) DEFAULT NULL,
  `saga_id` binary(16) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `processed_at` datetime(6) DEFAULT NULL,
  `type` varchar(255) NOT NULL,
  `payload` longtext NOT NULL,
  `integration_approval_status` varchar(32) DEFAULT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `saga_status` varchar(32) DEFAULT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_integration_outbox_saga_id` (`type`,`saga_id`,`integration_approval_status`,`outbox_status`),
  KEY `ix_integration_outbox_status` (`type`,`outbox_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `market_coupon` (
  `market_code` varchar(32) NOT NULL,
  `year_month` char(7) NOT NULL,
  `coupon_code` varchar(255) NOT NULL,
  `grade_level` int NOT NULL,
  `discount_rate` decimal(9,6) DEFAULT NULL,
  `discount_amount` decimal(19,2) DEFAULT NULL,
  `max_discount_amount` decimal(19,2) DEFAULT NULL,
  `min_purchase_amount` decimal(19,2) DEFAULT NULL,
  `start_date` datetime(3) DEFAULT NULL,
  `end_date` datetime(3) DEFAULT NULL,
  PRIMARY KEY (`market_code`,`year_month`,`coupon_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `market_grade_benefit` (
  `market_code` varchar(32) NOT NULL,
  `grade_level` int NOT NULL,
  `discount_rate` decimal(9,6) NOT NULL,
  `purchase_earn_rate` decimal(9,6) NOT NULL,
  PRIMARY KEY (`market_code`,`grade_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `market_payment_earning_grade_rate` (
  `grade_level` int NOT NULL,
  `earning_rate` decimal(9,6) NOT NULL,
  `market_code` varchar(32) NOT NULL,
  `promotion_code` varchar(255) NOT NULL,
  PRIMARY KEY (`market_code`,`promotion_code`,`grade_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `market_payment_earning_promotion` (
  `market_code` varchar(32) NOT NULL,
  `promotion_code` varchar(255) NOT NULL,
  `payment_method_id` binary(16) NOT NULL,
  `grade_specific` tinyint(1) NOT NULL,
  `base_rate` decimal(9,6) DEFAULT NULL,
  PRIMARY KEY (`market_code`,`promotion_code`),
  KEY `fk_market_payment_earning_method` (`payment_method_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `member_outbox` (
  `id` binary(16) NOT NULL,
  `saga_id` binary(16) NOT NULL,
  `type` varchar(255) NOT NULL,
  `payload` longtext NOT NULL,
  `profit_calculation_status` varchar(16) NOT NULL,
  `outbox_status` varchar(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `processed_at` datetime(6) DEFAULT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_outbox_type_saga` (`type`,`saga_id`),
  KEY `ix_member_outbox_type_status` (`type`,`outbox_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `observation` (
  `observation_id` binary(16) NOT NULL,
  `product_id` binary(16) NOT NULL,
  `market_code` varchar(255) NOT NULL,
  `market_product_code` varchar(255) NOT NULL,
  `brand_code` varchar(32) NOT NULL,
  `in_stock` tinyint(1) NOT NULL,
  `observed_at` datetime(6) NOT NULL,
  `valid_until` datetime(6) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `trade_type` varchar(16) NOT NULL,
  `revision` bigint NOT NULL DEFAULT 1,
  `is_limited_dc` tinyint(1) DEFAULT NULL,
  `is_outlet` tinyint(1) DEFAULT NULL,
  `is_drop` tinyint(1) DEFAULT NULL,
  `product_earning_amount` decimal(19,2) DEFAULT NULL,
  `extra_discount_amount` decimal(19,2) DEFAULT NULL,
  PRIMARY KEY (`observation_id`),
  KEY `fk_observation_product` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `observation_option` (
  `observation_option_id` binary(16) NOT NULL,
  `observation_id` binary(16) NOT NULL,
  `article_resolution_id` binary(16) NOT NULL,
  `size_resolution_id` binary(16) NOT NULL,
  `in_stock` tinyint(1) DEFAULT NULL,
  `base_price` decimal(19,2) DEFAULT NULL,
  `calculated_price` decimal(19,2) DEFAULT NULL,
  `grade_discount_eligible` tinyint(1) DEFAULT NULL,
  PRIMARY KEY (`observation_option_id`),
  KEY `ix_product_option_product` (`observation_id`),
  KEY `ix_product_option_article_resolution` (`article_resolution_id`),
  KEY `ix_product_option_size_resolution` (`size_resolution_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `observation_option_article_variant` (
  `observation_option_id` binary(16) NOT NULL,
  `article_id` binary(16) NOT NULL,
  `size_id` binary(16) NOT NULL,
  PRIMARY KEY (`observation_option_id`,`article_id`,`size_id`),
  KEY `ix_product_option_article_variant_option` (`observation_option_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `observation_option_metadata` (
  `observation_option_id` binary(16) NOT NULL,
  `detail_url` varchar(2048) DEFAULT NULL,
  PRIMARY KEY (`observation_option_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `payment_method` (
  `payment_method_id` binary(16) NOT NULL,
  `market_code` varchar(32) NOT NULL,
  `category_name` varchar(255) NOT NULL,
  `provider_name` varchar(255) DEFAULT NULL,
  `provider_key` varchar(255) GENERATED ALWAYS AS (coalesce(`provider_name`,'')) STORED,
  PRIMARY KEY (`payment_method_id`),
  UNIQUE KEY `uk_payment_method_identity` (`market_code`,`category_name`,`provider_key`),
  CONSTRAINT `ck_payment_method_category` CHECK (`category_name` <> ''),
  CONSTRAINT `ck_payment_method_provider` CHECK (`provider_name` is null or `provider_name` <> '')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product` (
  `product_id` binary(16) NOT NULL,
  `market_code` varchar(255) NOT NULL,
  `market_product_code` varchar(255) NOT NULL,
  `trade_type` varchar(16) NOT NULL,
  `current_observation_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`product_id`),
  UNIQUE KEY `uk_product_market` (`market_code`,`market_product_code`,`trade_type`),
  KEY `fk_product_current_observation` (`current_observation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product_coupon` (
  `observation_id` binary(16) NOT NULL,
  `coupon_code` varchar(255) NOT NULL,
  `discount_amount` decimal(19,2) DEFAULT NULL,
  `is_selected` tinyint(1) NOT NULL DEFAULT 0,
  `grade_level` int DEFAULT NULL,
  `discount_rate` decimal(9,6) DEFAULT NULL,
  `max_discount_amount` decimal(19,2) DEFAULT NULL,
  `min_purchase_amount` decimal(19,2) DEFAULT NULL,
  `start_date` datetime(3) DEFAULT NULL,
  `end_date` datetime(3) DEFAULT NULL,
  PRIMARY KEY (`observation_id`,`coupon_code`),
  CONSTRAINT `ck_product_coupon_discount_amount` CHECK (`discount_amount` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product_grade_benefit` (
  `observation_id` binary(16) NOT NULL,
  `grade_level` int NOT NULL,
  `discount_rate` decimal(9,6) NOT NULL,
  `purchase_earn_rate` decimal(9,6) NOT NULL,
  PRIMARY KEY (`observation_id`,`grade_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product_metadata` (
  `product_id` binary(16) NOT NULL,
  `display_name` varchar(255) DEFAULT NULL,
  `thumbnail_url` varchar(2048) DEFAULT NULL,
  `detail_url` varchar(2048) DEFAULT NULL,
  PRIMARY KEY (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product_payment_earning_grade_rate` (
  `grade_level` int NOT NULL,
  `earning_rate` decimal(9,6) NOT NULL,
  `observation_id` binary(16) NOT NULL,
  `promotion_code` varchar(255) NOT NULL,
  PRIMARY KEY (`observation_id`,`promotion_code`,`grade_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product_payment_earning_promotion` (
  `observation_id` binary(16) NOT NULL,
  `promotion_code` varchar(255) NOT NULL,
  `payment_method_id` binary(16) NOT NULL,
  PRIMARY KEY (`observation_id`,`promotion_code`),
  KEY `fk_product_payment_earning_promotion_method` (`payment_method_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product_payment_promotion` (
  `observation_id` binary(16) NOT NULL,
  `promotion_code` varchar(255) NOT NULL,
  `discount_amount` decimal(19,2) NOT NULL,
  `min_amount` decimal(19,2) DEFAULT NULL,
  `is_applicable` tinyint(1) DEFAULT NULL,
  `start_date` datetime(3) DEFAULT NULL,
  `end_date` datetime(3) DEFAULT NULL,
  `payment_method_id` binary(16) NOT NULL,
  PRIMARY KEY (`observation_id`,`promotion_code`),
  KEY `fk_product_payment_promotion_method` (`payment_method_id`),
  CONSTRAINT `ck_product_payment_promotion_discount_amount` CHECK (`discount_amount` >= 0),
  CONSTRAINT `ck_product_payment_promotion_min_amount` CHECK (`min_amount` is null or `min_amount` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `profit_calculation` (
  `profit_calculation_id` binary(16) NOT NULL,
  `buying_observation_id` binary(16) NOT NULL,
  `selling_observation_id` binary(16) NOT NULL,
  `article_id` binary(16) NOT NULL,
  `size_id` binary(16) NOT NULL,
  `grade_market_code` varchar(32) DEFAULT NULL,
  `grade_level` int DEFAULT NULL,
  `include_earning_benefits` tinyint(1) NOT NULL,
  `status` varchar(16) NOT NULL,
  `buying_price` decimal(19,2) DEFAULT NULL,
  `selling_price` decimal(19,2) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `buying_base_price` decimal(19,2) DEFAULT NULL,
  `failure_messages` longtext NOT NULL,
  `condition_all` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`profit_calculation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `profit_calculation_benefit` (
  `profit_calculation_id` binary(16) NOT NULL,
  `benefit_order` int NOT NULL,
  `benefit_type` varchar(32) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `description` varchar(1024) NOT NULL,
  `category_name` varchar(255) DEFAULT NULL,
  `provider_name` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`profit_calculation_id`,`benefit_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `profit_calculation_payment_method` (
  `profit_calculation_id` binary(16) NOT NULL,
  `payment_method_order` int NOT NULL,
  `category_name` varchar(255) NOT NULL,
  `provider_name` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`profit_calculation_id`,`payment_method_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `resolution` (
  `resolution_id` binary(16) NOT NULL,
  `type` varchar(16) NOT NULL,
  `status` varchar(32) DEFAULT NULL,
  `candidate_count` bigint NOT NULL DEFAULT 0,
  `pending_count` bigint NOT NULL DEFAULT 0,
  `resolved_count` bigint NOT NULL DEFAULT 0,
  `unresolved_count` bigint NOT NULL DEFAULT 0,
  PRIMARY KEY (`resolution_id`),
  UNIQUE KEY `uk_resolution_id_type` (`resolution_id`,`type`),
  CONSTRAINT `ck_resolution_type` CHECK (`type` in ('ARTICLE','SIZE')),
  CONSTRAINT `ck_resolution_status` CHECK (`status` in ('PENDING','RESOLVED','UNRESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `size_resolution` (
  `resolution_id` binary(16) NOT NULL,
  `size_text` varchar(255) NOT NULL,
  PRIMARY KEY (`resolution_id`),
  UNIQUE KEY `uk_size_resolution_next_size_text` (`size_text`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `size_resolution_target` (
  `resolution_id` binary(16) NOT NULL,
  `catalog_entry_id` binary(16) NOT NULL,
  PRIMARY KEY (`resolution_id`,`catalog_entry_id`),
  KEY `fk_size_resolution_target_catalog_entry_final` (`catalog_entry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE `article_resolution` ADD CONSTRAINT `fk_article_resolution_resolution` FOREIGN KEY (`resolution_id`) REFERENCES `resolution` (`resolution_id`);
ALTER TABLE `market_payment_earning_grade_rate` ADD CONSTRAINT `fk_market_payment_earning_rate_promotion` FOREIGN KEY (`market_code`, `promotion_code`) REFERENCES `market_payment_earning_promotion` (`market_code`, `promotion_code`) ON DELETE CASCADE;
ALTER TABLE `market_payment_earning_promotion` ADD CONSTRAINT `fk_market_payment_earning_method` FOREIGN KEY (`payment_method_id`) REFERENCES `payment_method` (`payment_method_id`);
ALTER TABLE `observation` ADD CONSTRAINT `fk_observation_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`product_id`);
ALTER TABLE `observation_option` ADD CONSTRAINT `fk_observation_option_observation` FOREIGN KEY (`observation_id`) REFERENCES `observation` (`observation_id`) ON DELETE CASCADE;
ALTER TABLE `observation_option` ADD CONSTRAINT `fk_product_option_article_resolution` FOREIGN KEY (`article_resolution_id`) REFERENCES `article_resolution` (`resolution_id`);
ALTER TABLE `observation_option` ADD CONSTRAINT `fk_product_option_size_resolution` FOREIGN KEY (`size_resolution_id`) REFERENCES `size_resolution` (`resolution_id`);
ALTER TABLE `observation_option_article_variant` ADD CONSTRAINT `fk_observation_option_article_variant_option` FOREIGN KEY (`observation_option_id`) REFERENCES `observation_option` (`observation_option_id`) ON DELETE CASCADE;
ALTER TABLE `observation_option_metadata` ADD CONSTRAINT `fk_observation_option_metadata_option` FOREIGN KEY (`observation_option_id`) REFERENCES `observation_option` (`observation_option_id`) ON DELETE CASCADE;
ALTER TABLE `product` ADD CONSTRAINT `fk_product_current_observation` FOREIGN KEY (`current_observation_id`) REFERENCES `observation` (`observation_id`);
ALTER TABLE `product_coupon` ADD CONSTRAINT `fk_product_coupon_observation` FOREIGN KEY (`observation_id`) REFERENCES `observation` (`observation_id`) ON DELETE CASCADE;
ALTER TABLE `product_grade_benefit` ADD CONSTRAINT `fk_product_grade_benefit_observation` FOREIGN KEY (`observation_id`) REFERENCES `observation` (`observation_id`) ON DELETE CASCADE;
ALTER TABLE `product_payment_earning_grade_rate` ADD CONSTRAINT `fk_product_payment_earning_grade_rate_observation` FOREIGN KEY (`observation_id`) REFERENCES `observation` (`observation_id`) ON DELETE CASCADE;
ALTER TABLE `product_payment_earning_promotion` ADD CONSTRAINT `fk_product_payment_earning_promotion_method` FOREIGN KEY (`payment_method_id`) REFERENCES `payment_method` (`payment_method_id`);
ALTER TABLE `product_payment_earning_promotion` ADD CONSTRAINT `fk_product_payment_earning_promotion_observation` FOREIGN KEY (`observation_id`) REFERENCES `observation` (`observation_id`) ON DELETE CASCADE;
ALTER TABLE `product_payment_promotion` ADD CONSTRAINT `fk_product_payment_promotion_method` FOREIGN KEY (`payment_method_id`) REFERENCES `payment_method` (`payment_method_id`);
ALTER TABLE `product_payment_promotion` ADD CONSTRAINT `fk_product_payment_promotion_observation` FOREIGN KEY (`observation_id`) REFERENCES `observation` (`observation_id`) ON DELETE CASCADE;
ALTER TABLE `profit_calculation_benefit` ADD CONSTRAINT `fk_profit_calculation_benefit` FOREIGN KEY (`profit_calculation_id`) REFERENCES `profit_calculation` (`profit_calculation_id`) ON DELETE CASCADE;
ALTER TABLE `profit_calculation_payment_method` ADD CONSTRAINT `fk_profit_calculation_payment_method` FOREIGN KEY (`profit_calculation_id`) REFERENCES `profit_calculation` (`profit_calculation_id`) ON DELETE CASCADE;
ALTER TABLE `size_resolution` ADD CONSTRAINT `fk_size_resolution_resolution` FOREIGN KEY (`resolution_id`) REFERENCES `resolution` (`resolution_id`);
ALTER TABLE `size_resolution_target` ADD CONSTRAINT `fk_size_resolution_target_resolution` FOREIGN KEY (`resolution_id`) REFERENCES `size_resolution` (`resolution_id`);
