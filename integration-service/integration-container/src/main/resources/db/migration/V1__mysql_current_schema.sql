-- MySQL 26.10 final physical-schema baseline. Migrated from the verified
-- MariaDB 11.8.6 final Flyway state (CI 43818932492), excluding Flyway's own history.
-- UUID values use Hibernate-compatible BINARY(16) without byte reordering.
-- All foreign keys are added after tables so that cyclic references can be validated.

CREATE TABLE `integration` (
  `integration_id` binary(16) NOT NULL,
  `tracking_id` binary(16) NOT NULL,
  `observation_id` binary(16) NOT NULL,
  `market_code` varchar(255) NOT NULL,
  `market_product_code` varchar(255) NOT NULL,
  `status` enum('PENDING','APPROVED','CONTRIBUTED','CANCELLING','CANCELLED') NOT NULL,
  `valid_until` datetime(6) NOT NULL,
  `observed_at` datetime(6) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `trade_type` varchar(16) NOT NULL,
  `revision` bigint NOT NULL DEFAULT 1,
  `failure_messages` longtext NOT NULL,
  PRIMARY KEY (`integration_id`),
  UNIQUE KEY `uk_integration_tracking_id` (`tracking_id`),
  KEY `ix_integration_market_status_updated_at` (`market_code`,`market_product_code`,`trade_type`,`status`,`updated_at`),
  KEY `ix_integration_observation` (`observation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `integration_contribution_outbox` (
  `id` binary(16) NOT NULL,
  `saga_id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `processed_at` datetime(6) DEFAULT NULL,
  `type` varchar(255) NOT NULL,
  `payload` longtext NOT NULL,
  `saga_status` varchar(32) NOT NULL,
  `integration_status` varchar(32) NOT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `ix_integration_contribution_outbox_status` (`type`,`outbox_status`,`saga_status`),
  KEY `ix_integration_contribution_outbox_saga` (`type`,`saga_id`,`saga_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `integration_line` (
  `integration_line_id` binary(16) NOT NULL,
  `integration_id` binary(16) NOT NULL,
  `article_id` binary(16) NOT NULL,
  `size_id` binary(16) NOT NULL,
  `max_selling_price` decimal(19,2) DEFAULT NULL,
  `min_buying_price` decimal(19,2) DEFAULT NULL,
  PRIMARY KEY (`integration_line_id`),
  UNIQUE KEY `uk_integration_line_article_variant` (`integration_id`,`article_id`,`size_id`),
  CONSTRAINT `ck_integration_line_max_selling_price` CHECK (`max_selling_price` is null or `max_selling_price` > 0),
  CONSTRAINT `ck_integration_line_min_buying_price` CHECK (`min_buying_price` is null or `min_buying_price` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `observation_outbox` (
  `id` binary(16) NOT NULL,
  `saga_id` binary(16) DEFAULT NULL,
  `flow_id` binary(16) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `processed_at` datetime(6) DEFAULT NULL,
  `type` varchar(255) NOT NULL,
  `payload` longtext NOT NULL,
  `saga_status` varchar(32) DEFAULT NULL,
  `integration_status` varchar(32) DEFAULT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_observation_outbox_flow_id` (`type`,`flow_id`,`outbox_status`),
  KEY `ix_observation_outbox_status` (`type`,`outbox_status`,`saga_status`),
  KEY `ix_observation_outbox_saga` (`type`,`saga_id`,`saga_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE `integration_line` ADD CONSTRAINT `fk_integration_line_integration` FOREIGN KEY (`integration_id`) REFERENCES `integration` (`integration_id`);
