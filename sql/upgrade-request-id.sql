-- 给已有的库补上 request_id 和订单状态日志表；新建的库由 init.sql 直接建好，不用执行
SET NAMES utf8mb4;

ALTER TABLE t_order
    MODIFY order_no VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '订单号',
    ADD COLUMN request_id VARCHAR(64) COLLATE utf8mb4_0900_bin NULL COMMENT '请求号，防重复下单' AFTER order_no;

UPDATE t_order SET request_id = order_no;

ALTER TABLE t_order
    MODIFY request_id VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '请求号，防重复下单',
    ADD UNIQUE KEY uk_request_id (request_id);

CREATE TABLE t_order_log (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    order_no          VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '订单号',
    from_status       VARCHAR(16) NULL COMMENT '变更前状态，新建时为空',
    to_status         VARCHAR(16) NOT NULL COMMENT '变更后状态',
    operator_phone_no VARCHAR(32) NOT NULL COMMENT '操作人手机号',
    created_at        DATETIME(3) NOT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_order_no (order_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单状态日志表';
