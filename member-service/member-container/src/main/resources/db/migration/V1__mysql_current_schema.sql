-- MySQL 26.10 final physical-schema baseline. Migrated from the verified
-- MariaDB 11.8.6 final Flyway state (CI 43818932492), excluding Flyway's own history.
-- UUID values use Hibernate-compatible BINARY(16) without byte reordering.
-- All foreign keys are added after tables so that cyclic references can be validated.

CREATE TABLE `delivery_outbox` (
  `id` binary(16) NOT NULL,
  `notification_id` binary(16) NOT NULL,
  `type` varchar(32) NOT NULL,
  `channel` varchar(32) NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `processed_at` timestamp(6) NULL DEFAULT NULL,
  `payload` longtext NOT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_delivery_outbox_notification_type` (`notification_id`,`type`),
  KEY `ix_delivery_outbox_type_channel_status` (`type`,`channel`,`outbox_status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `member_account` (
  `member_id` binary(16) NOT NULL,
  `email` varchar(320) NOT NULL,
  `role` varchar(32) NOT NULL DEFAULT 'USER',
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  `grade_level` int DEFAULT NULL,
  `include_earning_benefits` tinyint(1) NOT NULL DEFAULT 0,
  `grade_market_code` varchar(32) DEFAULT NULL,
  `minimum_profit` decimal(19,2) NOT NULL DEFAULT 5000.00,
  `password_hash` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`member_id`),
  UNIQUE KEY `uk_member_account_email` (`email`),
  CONSTRAINT `ck_member_minimum_profit` CHECK (`minimum_profit` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `member_discord_delivery_target` (
  `member_id` binary(16) NOT NULL,
  `discord_user_id` varchar(32) NOT NULL,
  `dm_channel_id` varchar(32) NOT NULL,
  PRIMARY KEY (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `member_discord_destination` (
  `member_id` binary(16) NOT NULL,
  `webhook_id` varchar(32) NOT NULL,
  `webhook_token_ciphertext` varchar(1024) NOT NULL,
  `channel_id` varchar(32) NOT NULL,
  `guild_id` varchar(32) DEFAULT NULL,
  PRIMARY KEY (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `member_notification_channel_preference` (
  `member_id` binary(16) NOT NULL,
  `channel` varchar(32) NOT NULL,
  `enabled` tinyint(1) NOT NULL,
  PRIMARY KEY (`member_id`,`channel`),
  KEY `ix_member_notification_channel_preference_target` (`channel`,`enabled`,`member_id`),
  CONSTRAINT `ck_member_notification_channel_preference_channel` CHECK (`channel` in ('EMAIL','DISCORD'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `member_payment_method` (
  `member_id` binary(16) NOT NULL,
  `sequence` int NOT NULL,
  `category_name` varchar(255) NOT NULL,
  `provider_name` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`member_id`,`sequence`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `member_provider_account` (
  `member_id` binary(16) NOT NULL,
  `issuer` varchar(512) NOT NULL,
  `subject` varchar(512) CHARACTER SET ascii NOT NULL,
  UNIQUE KEY `uk_member_provider_account_issuer_subject` (`issuer`,`subject`),
  KEY `fk_member_provider_account_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notification` (
  `notification_id` binary(16) NOT NULL,
  `member_id` binary(16) NOT NULL,
  `channel` varchar(32) NOT NULL,
  `profit_id` binary(16) NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `read_at` timestamp(6) NULL DEFAULT NULL,
  `status` varchar(16) NOT NULL,
  `minimum_profit_at_evaluation` decimal(19,2) DEFAULT NULL,
  `failure_messages` longtext NOT NULL,
  PRIMARY KEY (`notification_id`),
  UNIQUE KEY `uk_notification_member_channel_profit` (`member_id`,`channel`,`profit_id`),
  KEY `ix_notification_member_created` (`member_id`,`created_at`),
  KEY `ix_notification_member_read` (`member_id`,`read_at`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `opportunity_outbox` (
  `id` binary(16) NOT NULL,
  `flow_id` binary(16) NOT NULL,
  `member_id` binary(16) NOT NULL,
  `channel` varchar(32) NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `processed_at` timestamp(6) NULL DEFAULT NULL,
  `type` varchar(255) NOT NULL,
  `payload` longtext NOT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_opportunity_outbox_scope` (`type`,`member_id`,`channel`,`flow_id`),
  KEY `ix_opportunity_outbox_status` (`type`,`outbox_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product_outbox` (
  `id` binary(16) NOT NULL,
  `saga_id` binary(16) NOT NULL,
  `type` varchar(255) NOT NULL,
  `member_id` binary(16) NOT NULL,
  `channel` varchar(32) NOT NULL,
  `flow_id` binary(16) NOT NULL,
  `payload` longtext NOT NULL,
  `profit_calculation_status` varchar(16) NOT NULL,
  `saga_status` varchar(32) NOT NULL,
  `outbox_status` varchar(16) NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `processed_at` timestamp(6) NULL DEFAULT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_outbox_saga` (`type`,`saga_id`),
  UNIQUE KEY `uk_product_outbox_scope` (`type`,`member_id`,`channel`,`flow_id`),
  KEY `ix_product_outbox_publish` (`type`,`outbox_status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `subscription_channel_outbox` (
  `id` binary(16) NOT NULL,
  `flow_id` binary(16) NOT NULL,
  `created_at` timestamp(6) NOT NULL,
  `processed_at` timestamp(6) NULL DEFAULT NULL,
  `type` varchar(255) NOT NULL,
  `payload` longtext NOT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_subscription_channel_outbox_flow_id` (`type`,`flow_id`,`outbox_status`),
  KEY `ix_subscription_channel_outbox_status` (`type`,`outbox_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE `delivery_outbox` ADD CONSTRAINT `fk_delivery_outbox_notification` FOREIGN KEY (`notification_id`) REFERENCES `notification` (`notification_id`) ON DELETE CASCADE;
ALTER TABLE `member_discord_delivery_target` ADD CONSTRAINT `fk_member_discord_delivery_target_member` FOREIGN KEY (`member_id`) REFERENCES `member_account` (`member_id`) ON DELETE CASCADE;
ALTER TABLE `member_discord_destination` ADD CONSTRAINT `fk_member_discord_destination_member` FOREIGN KEY (`member_id`) REFERENCES `member_account` (`member_id`) ON DELETE CASCADE;
ALTER TABLE `member_notification_channel_preference` ADD CONSTRAINT `fk_member_notification_channel_preference_member` FOREIGN KEY (`member_id`) REFERENCES `member_account` (`member_id`) ON DELETE CASCADE;
ALTER TABLE `member_payment_method` ADD CONSTRAINT `fk_member_payment_method_member` FOREIGN KEY (`member_id`) REFERENCES `member_account` (`member_id`) ON DELETE CASCADE;
ALTER TABLE `member_provider_account` ADD CONSTRAINT `fk_member_provider_account_member` FOREIGN KEY (`member_id`) REFERENCES `member_account` (`member_id`) ON DELETE CASCADE;
