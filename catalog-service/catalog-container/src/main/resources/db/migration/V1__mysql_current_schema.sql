-- MySQL 26.10 final physical-schema baseline. Migrated from the verified
-- MariaDB 11.8.6 final Flyway state (CI 43818932492), excluding Flyway's own history.
-- UUID values use Hibernate-compatible BINARY(16) without byte reordering.
-- All foreign keys are added after tables so that cyclic references can be validated.

CREATE TABLE `article_binding_metadata` (
  `catalog_binding_id` binary(16) NOT NULL,
  `display_name` varchar(255) DEFAULT NULL,
  `thumbnail_url` varchar(2048) DEFAULT NULL,
  `detail_url` varchar(2048) DEFAULT NULL,
  `price_amount` decimal(19,2) DEFAULT NULL,
  `price_currency` varchar(16) DEFAULT NULL,
  `observed_at` datetime(6) NOT NULL,
  PRIMARY KEY (`catalog_binding_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `article_resolution` (
  `resolution_id` binary(16) NOT NULL,
  `brand_code` varchar(32) NOT NULL,
  `article_text` varchar(255) NOT NULL,
  `catalog_entry_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`resolution_id`),
  UNIQUE KEY `uk_article_resolution_brand_article` (`brand_code`,`article_text`),
  KEY `fk_article_resolution_catalog_entry_final` (`catalog_entry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `catalog_binding` (
  `catalog_binding_id` binary(16) NOT NULL,
  `catalog_entry_id` binary(16) NOT NULL,
  `type` varchar(16) NOT NULL,
  `brand_code` varchar(32) DEFAULT NULL,
  `binding` varchar(255) NOT NULL,
  `brand_code_key` varchar(64) GENERATED ALWAYS AS (case when `brand_code` is null then 'N' else concat('V',`brand_code`) end) STORED,
  PRIMARY KEY (`catalog_binding_id`),
  UNIQUE KEY `uk_catalog_binding_id_type` (`catalog_binding_id`,`type`),
  UNIQUE KEY `uk_catalog_binding_owner_binding` (`catalog_entry_id`,`binding`),
  UNIQUE KEY `uk_catalog_binding_authority` (`type`,`brand_code_key`,`binding`),
  KEY `fk_catalog_binding_entry` (`catalog_entry_id`,`type`,`brand_code_key`),
  CONSTRAINT `ck_catalog_binding_type` CHECK (`type` in ('ARTICLE','SIZE')),
  CONSTRAINT `ck_catalog_binding_brand` CHECK (`type` = 'ARTICLE' and `brand_code` is not null or `type` = 'SIZE' and `brand_code` is null)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `catalog_entry` (
  `catalog_entry_id` binary(16) NOT NULL,
  `type` varchar(16) NOT NULL,
  `brand_code` varchar(32) DEFAULT NULL,
  `brand_code_key` varchar(64) GENERATED ALWAYS AS (case when `brand_code` is null then 'N' else concat('V',`brand_code`) end) STORED,
  PRIMARY KEY (`catalog_entry_id`),
  UNIQUE KEY `uk_catalog_entry_id_type` (`catalog_entry_id`,`type`),
  UNIQUE KEY `uk_catalog_entry_owner_shape` (`catalog_entry_id`,`type`,`brand_code_key`),
  CONSTRAINT `ck_catalog_entry_type` CHECK (`type` in ('ARTICLE','SIZE')),
  CONSTRAINT `ck_catalog_entry_brand` CHECK (`type` = 'ARTICLE' and `brand_code` is not null or `type` = 'SIZE' and `brand_code` is null)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product_outbox` (
  `id` binary(16) NOT NULL,
  `flow_id` binary(16) NOT NULL,
  `type` varchar(128) NOT NULL,
  `resolution_id` binary(16) NOT NULL,
  `payload` longtext NOT NULL,
  `outbox_status` varchar(32) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `processed_at` datetime(6) DEFAULT NULL,
  `version` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `ix_product_outbox_type_status_created` (`type`,`outbox_status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `resolution` (
  `resolution_id` binary(16) NOT NULL,
  `type` varchar(16) NOT NULL,
  `status` varchar(32) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  PRIMARY KEY (`resolution_id`),
  UNIQUE KEY `uk_resolution_id_type` (`resolution_id`,`type`),
  KEY `ix_resolution_created_at_id` (`created_at` DESC,`resolution_id`),
  CONSTRAINT `ck_resolution_type` CHECK (`type` in ('ARTICLE','SIZE')),
  CONSTRAINT `ck_resolution_status` CHECK (`status` in ('PENDING','RESOLVED','UNRESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `resolution_binding` (
  `resolution_id` binary(16) NOT NULL,
  `catalog_binding_id` binary(16) NOT NULL,
  `catalog_entry_id` binary(16) NOT NULL,
  `type` varchar(16) NOT NULL,
  `binding` varchar(255) NOT NULL,
  `status` varchar(32) NOT NULL,
  PRIMARY KEY (`resolution_id`,`catalog_binding_id`),
  KEY `fk_resolution_binding_resolution` (`resolution_id`,`type`),
  KEY `fk_resolution_binding_catalog_binding` (`catalog_binding_id`,`type`),
  KEY `fk_resolution_binding_catalog_entry` (`catalog_entry_id`,`type`),
  CONSTRAINT `ck_resolution_binding_type` CHECK (`type` in ('ARTICLE','SIZE')),
  CONSTRAINT `ck_resolution_binding_status` CHECK (`status` in ('PENDING','RESOLVED','UNRESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `resolution_group` (
  `resolution_group_id` binary(16) NOT NULL,
  `type` varchar(16) NOT NULL,
  `brand_code` varchar(32) DEFAULT NULL,
  `status` varchar(32) NOT NULL,
  PRIMARY KEY (`resolution_group_id`),
  UNIQUE KEY `uk_resolution_group_id_type` (`resolution_group_id`,`type`),
  CONSTRAINT `ck_resolution_group_type` CHECK (`type` in ('ARTICLE','SIZE')),
  CONSTRAINT `ck_resolution_group_brand` CHECK (`type` = 'ARTICLE' and `brand_code` is not null or `type` = 'SIZE' and `brand_code` is null),
  CONSTRAINT `ck_resolution_group_status` CHECK (`status` in ('NORMAL','CONFLICT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `resolution_group_binding` (
  `resolution_group_id` binary(16) NOT NULL,
  `resolution_id` binary(16) NOT NULL,
  `catalog_binding_id` binary(16) NOT NULL,
  `catalog_entry_id` binary(16) NOT NULL,
  `type` varchar(16) NOT NULL,
  `binding` varchar(255) NOT NULL,
  `status` varchar(32) NOT NULL,
  PRIMARY KEY (`resolution_group_id`,`resolution_id`,`catalog_binding_id`),
  UNIQUE KEY `uk_resolution_group_binding_member` (`resolution_id`,`catalog_binding_id`),
  KEY `fk_resolution_group_binding_group` (`resolution_group_id`,`type`),
  KEY `fk_resolution_group_binding_resolution` (`resolution_id`,`type`),
  KEY `fk_resolution_group_binding_catalog_binding` (`catalog_binding_id`,`type`),
  KEY `fk_resolution_group_binding_catalog_entry` (`catalog_entry_id`,`type`),
  CONSTRAINT `ck_resolution_group_binding_type` CHECK (`type` in ('ARTICLE','SIZE')),
  CONSTRAINT `ck_resolution_group_binding_status` CHECK (`status` in ('PENDING','RESOLVED','UNRESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `size_resolution` (
  `resolution_id` binary(16) NOT NULL,
  `size_text` varchar(255) NOT NULL,
  PRIMARY KEY (`resolution_id`),
  UNIQUE KEY `uk_size_resolution_size_text` (`size_text`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `size_resolution_target` (
  `resolution_id` binary(16) NOT NULL,
  `catalog_entry_id` binary(16) NOT NULL,
  PRIMARY KEY (`resolution_id`,`catalog_entry_id`),
  KEY `fk_size_resolution_target_catalog_entry_final` (`catalog_entry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE `article_binding_metadata` ADD CONSTRAINT `fk_article_binding_metadata_catalog_binding_final` FOREIGN KEY (`catalog_binding_id`) REFERENCES `catalog_binding` (`catalog_binding_id`);
ALTER TABLE `article_resolution` ADD CONSTRAINT `fk_article_resolution_catalog_entry_final` FOREIGN KEY (`catalog_entry_id`) REFERENCES `catalog_entry` (`catalog_entry_id`);
ALTER TABLE `article_resolution` ADD CONSTRAINT `fk_article_resolution_resolution` FOREIGN KEY (`resolution_id`) REFERENCES `resolution` (`resolution_id`);
ALTER TABLE `catalog_binding` ADD CONSTRAINT `fk_catalog_binding_entry` FOREIGN KEY (`catalog_entry_id`, `type`, `brand_code_key`) REFERENCES `catalog_entry` (`catalog_entry_id`, `type`, `brand_code_key`);
ALTER TABLE `resolution_binding` ADD CONSTRAINT `fk_resolution_binding_catalog_binding` FOREIGN KEY (`catalog_binding_id`, `type`) REFERENCES `catalog_binding` (`catalog_binding_id`, `type`);
ALTER TABLE `resolution_binding` ADD CONSTRAINT `fk_resolution_binding_catalog_entry` FOREIGN KEY (`catalog_entry_id`, `type`) REFERENCES `catalog_entry` (`catalog_entry_id`, `type`);
ALTER TABLE `resolution_binding` ADD CONSTRAINT `fk_resolution_binding_resolution` FOREIGN KEY (`resolution_id`, `type`) REFERENCES `resolution` (`resolution_id`, `type`);
ALTER TABLE `resolution_group_binding` ADD CONSTRAINT `fk_resolution_group_binding_catalog_binding` FOREIGN KEY (`catalog_binding_id`, `type`) REFERENCES `catalog_binding` (`catalog_binding_id`, `type`);
ALTER TABLE `resolution_group_binding` ADD CONSTRAINT `fk_resolution_group_binding_catalog_entry` FOREIGN KEY (`catalog_entry_id`, `type`) REFERENCES `catalog_entry` (`catalog_entry_id`, `type`);
ALTER TABLE `resolution_group_binding` ADD CONSTRAINT `fk_resolution_group_binding_group` FOREIGN KEY (`resolution_group_id`, `type`) REFERENCES `resolution_group` (`resolution_group_id`, `type`) ON DELETE CASCADE;
ALTER TABLE `resolution_group_binding` ADD CONSTRAINT `fk_resolution_group_binding_resolution` FOREIGN KEY (`resolution_id`, `type`) REFERENCES `resolution` (`resolution_id`, `type`);
ALTER TABLE `size_resolution` ADD CONSTRAINT `fk_size_resolution_resolution` FOREIGN KEY (`resolution_id`) REFERENCES `resolution` (`resolution_id`);
ALTER TABLE `size_resolution_target` ADD CONSTRAINT `fk_size_resolution_target_catalog_entry_final` FOREIGN KEY (`catalog_entry_id`) REFERENCES `catalog_entry` (`catalog_entry_id`);
ALTER TABLE `size_resolution_target` ADD CONSTRAINT `fk_size_resolution_target_resolution` FOREIGN KEY (`resolution_id`) REFERENCES `size_resolution` (`resolution_id`);
