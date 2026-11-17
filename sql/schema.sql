DROP DATABASE IF EXISTS lost_and_found;
CREATE DATABASE lost_and_found
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
USE lost_and_found;

-- 用户表
CREATE TABLE sys_user (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  username    VARCHAR(50)  DEFAULT NULL COMMENT '登录账号',
  password    VARCHAR(255) DEFAULT NULL COMMENT 'PBKDF2 密码哈希',
  openid      VARCHAR(64)  DEFAULT NULL COMMENT '微信openid/演示标识',
  role        TINYINT      NOT NULL DEFAULT 0 COMMENT '0学生 1管理员',
  nickname    VARCHAR(50),
  avatar      VARCHAR(255),
  phone       VARCHAR(20),
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_username (username),
  UNIQUE KEY uk_openid (openid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 失物表
CREATE TABLE item_lost (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT        NOT NULL,
  title       VARCHAR(100)  NOT NULL,
  category    VARCHAR(20)   NOT NULL DEFAULT '其他',
  description VARCHAR(1000),
  location    VARCHAR(100),
  lost_time   DATETIME,
  image_url   VARCHAR(255),
  contact     VARCHAR(50),
  status      TINYINT       NOT NULL DEFAULT 0 COMMENT '0待找回 1已匹配 2已找回 3已关闭',
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_status_cat_time (status, category, lost_time),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 拾物表
CREATE TABLE item_found (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT        NOT NULL,
  title       VARCHAR(100)  NOT NULL,
  category    VARCHAR(20)   NOT NULL DEFAULT '其他',
  description VARCHAR(1000),
  location    VARCHAR(100),
  found_time  DATETIME,
  image_url   VARCHAR(255),
  contact     VARCHAR(50),
  status      TINYINT       NOT NULL DEFAULT 0 COMMENT '0待认领 1已匹配 2已归还 3已关闭',
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_status_cat_time (status, category, found_time),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 认领申请表
CREATE TABLE claim_record (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT,
  lost_id       BIGINT       NOT NULL COMMENT '失物ID',
  found_id      BIGINT       NOT NULL COMMENT '拾物ID',
  claimant_id   BIGINT       NOT NULL COMMENT '认领人（失主）',
  keeper_id     BIGINT       NOT NULL COMMENT '拾主',
  claim_desc    VARCHAR(500) COMMENT '认领说明',
  status        TINYINT      NOT NULL DEFAULT 0 COMMENT '0待审核 1已通过 2已驳回 3已核销',
  audit_remark  VARCHAR(255) COMMENT '审核意见',
  verify_code   VARCHAR(10)  COMMENT '线下核销码',
  audit_time    DATETIME,
  complete_time DATETIME,
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_claim_lost_found (lost_id, found_id),
  KEY idx_claimant (claimant_id, status),
  KEY idx_keeper (keeper_id, status),
  KEY idx_status_time (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 站内消息表
CREATE TABLE notification (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT       NOT NULL COMMENT '接收人',
  type        VARCHAR(20)  NOT NULL COMMENT 'match/claim/audit/system',
  title       VARCHAR(100) NOT NULL,
  content     VARCHAR(500),
  biz_type    VARCHAR(20)  COMMENT '业务类型',
  biz_id      BIGINT       COMMENT '业务主键',
  is_read     TINYINT      NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_user_read_time (user_id, is_read, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 匹配表
CREATE TABLE match_record (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  lost_id     BIGINT        NOT NULL,
  found_id    BIGINT        NOT NULL,
  ai_score    DECIMAL(4,2)  NOT NULL,
  ai_reason   VARCHAR(500),
  match_type  TINYINT       NOT NULL DEFAULT 1 COMMENT '1=AI 2=规则兜底',
  status      TINYINT       NOT NULL DEFAULT 0 COMMENT '0待确认 1已确认 2已驳回',
  cost_ms     INT,
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_lost_found (lost_id, found_id),
  KEY idx_found (found_id),
  KEY idx_create (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
