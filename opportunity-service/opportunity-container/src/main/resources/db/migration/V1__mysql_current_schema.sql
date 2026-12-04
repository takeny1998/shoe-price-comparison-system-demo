-- MySQL 26.10 final physical-schema baseline. Migrated from the verified
-- MariaDB 11.8.6 final Flyway state (CI 43818932492), excluding Flyway's own history.
-- UUID values use Hibernate-compatible BINARY(16) without byte reordering.
-- All foreign keys are added after tables so that cyclic references can be validated.

CREATE TABLE `contribution` (
  `contribution_id` binary(16) NOT NULL,
  `integration_id` binary(16) NOT NULL,
  `observation_id` binary(16) NOT NULL,
  `market_code` varchar(255) NOT NULL,
  `market_product_code` varchar(255) NOT NULL,
  `authority_at` timestamp(6) NOT NULL,
  `integrated_at` timestamp(6) NOT NULL,
  `status` varchar(16) NOT NULL,
  `valid_until` timestamp(6) NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `revision` bigint NOT NULL DEFAULT 1,
  `released_at` timestamp(6) NULL DEFAULT NULL,
  PRIMARY KEY (`contribution_id`),
  UNIQUE KEY `uk_contribution_integration` (`integration_id`),
  KEY `ix_contribution_market_current` (`market_code`,`market_product_code`,`status`,`authority_at`,`integrated_at`,`created_at`,`contribution_id`),
  KEY `ix_contribution_observation` (`observation_id`),
  CONSTRAINT `ck_contribution_status` CHECK (`status` in ('COMPLETED','FAILED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `contribution_line` (
  `contribution_id` binary(16) NOT NULL,
  `line_order` int NOT NULL,
  `article_id` binary(16) NOT NULL,
  `size_id` binary(16) NOT NULL,
  `selling_price` decimal(19,2) DEFAULT NULL,
  `buying_price` decimal(19,2) DEFAULT NULL,
  `authority_at` timestamp(6) NULL DEFAULT NULL,
  `valid_until` timestamp(6) NULL DEFAULT NULL,
  PRIMARY KEY (`contribution_id`,`line_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `integration_outbox` (
  `id` binary(16) NOT NULL,
  `saga_id` binary(16) NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `processed_at` timestamp(6) NULL DEFAULT NULL,
  `type` varchar(255) NOT NULL,
  `payload` longtext NOT NULL,
  `contribution_status` varchar(32) NOT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_integration_outbox_saga_id` (`type`,`saga_id`,`contribution_status`,`outbox_status`),
  KEY `ix_integration_outbox_status` (`type`,`outbox_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notification_outbox` (
  `id` binary(16) NOT NULL,
  `flow_id` binary(16) NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `processed_at` timestamp(6) NULL DEFAULT NULL,
  `type` varchar(32) NOT NULL,
  `payload` longtext NOT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notification_outbox_type_flow` (`type`,`flow_id`),
  KEY `ix_notification_outbox_type_status` (`type`,`outbox_status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `opportunity` (
  `opportunity_id` binary(16) NOT NULL,
  `observation_id` binary(16) NOT NULL,
  `market_code` varchar(255) NOT NULL,
  `market_product_code` varchar(255) NOT NULL,
  `article_id` binary(16) NOT NULL,
  `size_id` binary(16) NOT NULL,
  `max_selling_price` decimal(19,2) DEFAULT NULL,
  `min_buying_price` decimal(19,2) DEFAULT NULL,
  `authority_at` timestamp(6) NOT NULL,
  `integrated_at` timestamp(6) NOT NULL,
  `valid_until` timestamp(6) NOT NULL,
  `invalidated_at` timestamp(6) NULL DEFAULT NULL,
  PRIMARY KEY (`opportunity_id`),
  UNIQUE KEY `uk_opportunity_market_variant` (`market_code`,`market_product_code`,`article_id`,`size_id`),
  KEY `ix_opportunity_current_variant` (`article_id`,`size_id`,`invalidated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `opportunity_history` (
  `opportunity_history_id` binary(16) NOT NULL,
  `opportunity_id` binary(16) NOT NULL,
  `market_code` varchar(255) NOT NULL,
  `market_product_code` varchar(255) NOT NULL,
  `article_id` binary(16) NOT NULL,
  `size_id` binary(16) NOT NULL,
  `active` tinyint(1) NOT NULL,
  `max_selling_price` decimal(19,2) DEFAULT NULL,
  `min_buying_price` decimal(19,2) DEFAULT NULL,
  `authority_at` timestamp(6) NULL DEFAULT NULL,
  `valid_until` timestamp(6) NULL DEFAULT NULL,
  `created_at` timestamp(6) NULL DEFAULT NULL,
  `contribution_id` binary(16) NOT NULL,
  `observation_id` binary(16) DEFAULT NULL,
  `integrated_at` timestamp(6) NULL DEFAULT NULL,
  PRIMARY KEY (`opportunity_history_id`),
  UNIQUE KEY `uk_opportunity_history_contribution_variant` (`contribution_id`,`article_id`,`size_id`),
  KEY `ix_opportunity_history_opportunity` (`opportunity_id`,`contribution_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `profit` (
  `profit_id` binary(16) NOT NULL,
  `article_id` binary(16) NOT NULL,
  `size_id` binary(16) NOT NULL,
  `selling_market_code` varchar(255) NOT NULL,
  `selling_market_product_code` varchar(255) NOT NULL,
  `buying_market_code` varchar(255) NOT NULL,
  `buying_market_product_code` varchar(255) NOT NULL,
  `selling_price` decimal(19,2) NOT NULL,
  `buying_price` decimal(19,2) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `selling_observation_id` binary(16) DEFAULT NULL,
  `buying_observation_id` binary(16) DEFAULT NULL,
  `contribution_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`profit_id`),
  KEY `ix_profit_variant_created` (`article_id`,`size_id`,`created_at`),
  KEY `ix_profit_amount` (`amount`),
  KEY `ix_profit_created_at` (`created_at`),
  KEY `ix_profit_contribution` (`contribution_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `profit_evaluation_lock` (
  `article_id` binary(16) NOT NULL,
  `size_id` binary(16) NOT NULL,
  PRIMARY KEY (`article_id`,`size_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE `contribution_line` ADD CONSTRAINT `fk_contribution_line_contribution` FOREIGN KEY (`contribution_id`) REFERENCES `contribution` (`contribution_id`) ON DELETE CASCADE;
ALTER TABLE `opportunity_history` ADD CONSTRAINT `fk_opportunity_history_contribution` FOREIGN KEY (`contribution_id`) REFERENCES `contribution` (`contribution_id`);
ALTER TABLE `profit` ADD CONSTRAINT `fk_profit_contribution` FOREIGN KEY (`contribution_id`) REFERENCES `contribution` (`contribution_id`);
