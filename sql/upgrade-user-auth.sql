-- ============================================================
-- 用户账号密码支持（V2）
-- 适用：已有数据库升级；全新安装请直接用 schema.sql + demo_data.sql
-- 执行：mysql -uroot -proot lost_and_found < upgrade-user-auth.sql
-- ============================================================

ALTER TABLE sys_user
  ADD COLUMN username VARCHAR(50)  NULL COMMENT '登录账号'      AFTER id,
  ADD COLUMN password VARCHAR(255) NULL COMMENT 'PBKDF2 密码哈希' AFTER username,
  ADD UNIQUE KEY uk_username (username);

-- 演示账号，密码统一为 123456
UPDATE sys_user
SET username = 'zhangsan',
    password = 'pbkdf2$120000$UZwPQhBSytLJCoGlcAv8EQ==$CyipwrrS9uGtQ6W6oAOu3f5Vh/30v7gu76fFLaz5Opc='
WHERE openid = 'demo_001';

UPDATE sys_user
SET username = 'lisi',
    password = 'pbkdf2$120000$N+Z2L6C9+vBtoswFZXkV0A==$JxQsQPWam/x/yiNUuhIlnWX5vVjYLxeUN0pH6475PRg='
WHERE openid = 'demo_002';

UPDATE sys_user
SET username = 'wangwu',
    password = 'pbkdf2$120000$Tny76awIqhLDI7TYNQSHiA==$X6hBionCm8QPfS+qVAstB/FnLhm96+JeGqDU+CelYHU='
WHERE openid = 'demo_003';

UPDATE sys_user
SET username = 'admin',
    password = 'pbkdf2$120000$QOpYxbfnh1rdAP2favdpEw==$bQWvC+Ol4U8sZjchCYMzG4xKqjbgu383Briq5LfS3lU='
WHERE openid = 'demo_004';
