CREATE TABLE IF NOT EXISTS `sys_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL COMMENT '登录用户名',
  `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
  `resend_api_key` VARCHAR(512) NOT NULL COMMENT 'AES 加密后的 Resend API Key',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

CREATE TABLE IF NOT EXISTS `sys_inbox` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `resend_inbox_id` VARCHAR(128) NOT NULL COMMENT 'Resend 收件箱 ID',
  `email_address` VARCHAR(191) NOT NULL,
  `name` VARCHAR(64) DEFAULT NULL,
  `from_name` VARCHAR(191) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inbox_user_resend` (`user_id`, `resend_inbox_id`),
  KEY `idx_inbox_user_email` (`user_id`, `email_address`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收件箱';

CREATE TABLE IF NOT EXISTS `sys_notify_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `channel` VARCHAR(16) NOT NULL COMMENT 'dingtalk',
  `webhook_url` VARCHAR(1024) NOT NULL COMMENT 'AES 加密后的机器人地址',
  `secret` VARCHAR(512) DEFAULT NULL COMMENT 'AES 加密后的钉钉加签密钥',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notify_user_channel` (`user_id`, `channel`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知渠道配置';

CREATE TABLE IF NOT EXISTS `sys_webhook_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `resend_webhook_id` VARCHAR(128) NOT NULL,
  `endpoint` VARCHAR(512) NOT NULL,
  `events` TEXT NOT NULL COMMENT 'JSON 数组字符串',
  `signing_secret` VARCHAR(512) NOT NULL COMMENT 'AES 加密后的 signing_secret',
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_webhook_user_resend` (`user_id`, `resend_webhook_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Resend Webhook 配置';
