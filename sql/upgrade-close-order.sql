-- 给已有的库补上关单原因、更新时间和会员索引；在 upgrade-request-id.sql 之后执行，新建的库不用执行
SET NAMES utf8mb4;

ALTER TABLE t_order
    ADD COLUMN close_reason VARCHAR(255) NULL COMMENT '关单原因' AFTER status,
    ADD COLUMN updated_at DATETIME(3) NULL COMMENT '更新时间' AFTER created_at,
    ADD KEY idx_member_id (member_id);

UPDATE t_order SET updated_at = created_at;

ALTER TABLE t_order
    MODIFY updated_at DATETIME(3) NOT NULL COMMENT '更新时间';
