-- ============================================================
-- 认领审批 + 站内消息升级脚本
-- 适用：已有 lost_and_found 数据库；全新安装请直接执行 schema.sql + demo_data.sql
-- 执行：mysql -uroot -proot --default-character-set=utf8mb4 lost_and_found < upgrade-claim-notify.sql
-- ============================================================

CREATE TABLE IF NOT EXISTS claim_record (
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

CREATE TABLE IF NOT EXISTS notification (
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
